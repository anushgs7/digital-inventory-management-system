package com.stockwise.inventory.stock;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.product.ProductRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <strong>The only class that changes stock.</strong>
 *
 * <p>Every change follows the same three steps inside one transaction:
 * <ol>
 *   <li>lock the product, so concurrent changes queue up,</li>
 *   <li>change the batch quantity,</li>
 *   <li>write a {@link StockMovement} saying who did it and why.</li>
 * </ol>
 * Keeping this in one place means the quantities and the history always agree.
 */
@Service
@Transactional
public class StockService {

    /** Units taken from one batch during a sale. */
    public record Allocation(StockBatch batch, int quantity) {
    }

    private final StockBatchRepository batches;
    private final StockMovementRepository movements;
    private final ProductRepository products;
    private final Clock clock;

    public StockService(StockBatchRepository batches, StockMovementRepository movements,
                        ProductRepository products, Clock clock) {
        this.batches = batches;
        this.movements = movements;
        this.products = products;
        this.clock = clock;
    }

    /**
     * Records a delivery as a new batch.
     *
     * @param expiryDate {@code null} for goods that do not expire
     * @throws BusinessException if the goods have already expired or the product is inactive
     */
    public StockBatch receive(Long productId, int quantity, LocalDate expiryDate, BigDecimal costPrice,
                              String username) {
        if (expiryDate != null && expiryDate.isBefore(today())) {
            throw new BusinessException("These goods have already expired, so they cannot be received.");
        }
        return addBatch(productId, quantity, expiryDate, costPrice, username, null);
    }

    /**
     * Records stock that was already on the shelf when the system was set up. Unlike
     * {@link #receive}, this accepts expired goods, so that they show up for write-off.
     */
    public StockBatch addOpeningStock(Long productId, int quantity, LocalDate expiryDate, BigDecimal costPrice,
                                      String username) {
        return addBatch(productId, quantity, expiryDate, costPrice, username, "Opening stock");
    }

    /**
     * Removes units for a sale, taking the batch that expires first (FEFO) and moving
     * on to the next one if it is not enough. Expired batches are never touched.
     *
     * @param reference the bill number, stored with the movement
     * @return which batches the units came from
     * @throws BusinessException if there is not enough sellable stock; nothing is changed
     */
    public List<Allocation> removeForSale(Long productId, int quantity, String username, String reference) {
        requirePositive(quantity);
        Product product = lock(productId);
        if (!product.isActive()) {
            throw new BusinessException(product.getName() + " is no longer sold.");
        }
        List<StockBatch> sellable = batches.findSellable(productId, today());
        int available = sellable.stream().mapToInt(StockBatch::getQtyRemaining).sum();
        if (available < quantity) {
            throw new BusinessException(
                    "Not enough stock of " + product.getName() + ": " + available + " available.");
        }

        List<Allocation> allocations = new ArrayList<>();
        int stillNeeded = quantity;
        for (StockBatch batch : sellable) {
            if (stillNeeded == 0) {
                break;
            }
            int taken = Math.min(stillNeeded, batch.getQtyRemaining());
            batch.take(taken);
            record(batch, MovementType.SALE, -taken, reference, username);
            allocations.add(new Allocation(batch, taken));
            stillNeeded -= taken;
        }
        return allocations;
    }

    /**
     * Removes units from one batch because of damage, expiry or a counting mistake.
     *
     * @param note the reason, which is required
     */
    public void adjust(Long batchId, int quantity, MovementType type, String note, String username) {
        requirePositive(quantity);
        if (!type.isAdjustment()) {
            throw new BusinessException("Choose a reason for the adjustment.");
        }
        if (note == null || note.isBlank()) {
            throw new BusinessException("Write a short note explaining the adjustment.");
        }
        Long productId = batches.findProductId(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found"));
        lock(productId);
        // Loaded after the lock, so the quantity is current.
        StockBatch batch = batches.findById(batchId).orElseThrow(() -> new NotFoundException("Batch not found"));
        if (quantity > batch.getQtyRemaining()) {
            throw new BusinessException("This batch only has " + batch.getQtyRemaining() + " left.");
        }
        batch.take(quantity);
        record(batch, type, -quantity, note.trim(), username);
    }

    /** Batches that still hold stock, soonest expiry first. */
    @Transactional(readOnly = true)
    public List<BatchView> batchesInStock() {
        LocalDate today = today();
        return batches.findInStock().stream().map(batch -> BatchView.of(batch, today)).toList();
    }

    @Transactional(readOnly = true)
    public BatchView batch(Long batchId) {
        StockBatch batch = batches.findWithProduct(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found"));
        return BatchView.of(batch, today());
    }

    /** Units of one product that can be sold today. */
    @Transactional(readOnly = true)
    public long sellableQuantity(Long productId) {
        return batches.sellableQuantity(productId, today());
    }

    /** Units that can be sold today, by product id. Products with no stock are absent. */
    @Transactional(readOnly = true)
    public Map<Long, Long> sellableQuantities() {
        return batches.sellableQuantities(today()).stream()
                .collect(Collectors.toMap(ProductQuantity::productId, ProductQuantity::quantity));
    }

    private StockBatch addBatch(Long productId, int quantity, LocalDate expiryDate, BigDecimal costPrice,
                                String username, String note) {
        requirePositive(quantity);
        Product product = lock(productId);
        if (!product.isActive()) {
            throw new BusinessException("Activate " + product.getName() + " before receiving stock.");
        }
        StockBatch batch = batches.save(new StockBatch(product, expiryDate, quantity, costPrice, now()));
        record(batch, MovementType.RECEIVE, quantity, note, username);
        return batch;
    }

    private Product lock(Long productId) {
        return products.findByIdForUpdate(productId)
                .orElseThrow(() -> new NotFoundException("Product not found"));
    }

    private void record(StockBatch batch, MovementType type, int delta, String note, String username) {
        movements.save(new StockMovement(batch, type, delta, note, username, now()));
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("The quantity must be at least 1.");
        }
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }
}
