package com.stockwise.inventory.dashboard;

import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.product.ProductRepository;
import com.stockwise.inventory.sales.SaleRepository;
import com.stockwise.inventory.stock.BatchView;
import com.stockwise.inventory.stock.ExpiryStatus;
import com.stockwise.inventory.stock.StockService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Calculates the figures on the dashboard.
 *
 * <p>Quantities and money are returned separately, so that the page for a user who
 * may not see money never receives it at all.
 *
 * <p>Expired goods cannot be sold, so they are left out of the unit and value totals
 * and reported on their own.
 *
 * <p>The figures are summed in Java, which is simple and fast enough for one shop.
 */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    /** An active product at or below its reorder level. */
    public record LowStock(Long productId, String name, String barcode, long quantity, int reorderLevel) {
    }

    /**
     * Quantity figures, safe for the inventory manager.
     *
     * @param expiringSoon batches expiring within 30 days, including those within 7
     */
    public record StockSummary(long productCount, long units, long expiredUnits, long expiringThisWeek,
                               List<BatchView> expiringSoon, List<BatchView> expired, List<LowStock> lowStock) {
    }

    /** Money figures, for the owner only. */
    public record MoneySummary(BigDecimal stockCost, BigDecimal stockRetail, BigDecimal expiredCost,
                               BigDecimal salesToday, long billsToday) {
    }

    private final StockService stockService;
    private final ProductRepository products;
    private final SaleRepository sales;
    private final Clock clock;

    public DashboardService(StockService stockService, ProductRepository products, SaleRepository sales,
                            Clock clock) {
        this.stockService = stockService;
        this.products = products;
        this.sales = sales;
        this.clock = clock;
    }

    public StockSummary stockSummary() {
        List<BatchView> batches = stockService.batchesInStock();
        List<BatchView> expired = batches.stream()
                .filter(batch -> batch.status() == ExpiryStatus.EXPIRED)
                .toList();
        List<BatchView> expiringSoon = batches.stream()
                .filter(batch -> batch.status() == ExpiryStatus.THIS_WEEK
                        || batch.status() == ExpiryStatus.THIS_MONTH)
                .toList();

        Map<Long, Long> sellable = stockService.sellableQuantities();
        List<Product> active = products.findByActiveTrueOrderByName();
        List<LowStock> lowStock = active.stream()
                .map(p -> new LowStock(p.getId(), p.getName(), p.getBarcode(),
                        sellable.getOrDefault(p.getId(), 0L), p.getReorderLevel()))
                .filter(item -> item.quantity() <= item.reorderLevel())
                .sorted(Comparator.comparingLong(LowStock::quantity))
                .toList();

        return new StockSummary(
                active.size(),
                sellable.values().stream().mapToLong(Long::longValue).sum(),
                expired.stream().mapToLong(BatchView::quantity).sum(),
                expiringSoon.stream().filter(batch -> batch.status() == ExpiryStatus.THIS_WEEK).count(),
                expiringSoon,
                expired,
                lowStock);
    }

    public MoneySummary moneySummary() {
        BigDecimal cost = BigDecimal.ZERO;
        BigDecimal retail = BigDecimal.ZERO;
        BigDecimal expiredCost = BigDecimal.ZERO;
        Map<Long, BigDecimal> sellingPrices = products.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(Product::getId, Product::getSellingPrice));

        for (BatchView batch : stockService.batchesInStock()) {
            BigDecimal quantity = BigDecimal.valueOf(batch.quantity());
            BigDecimal batchCost = batch.costPrice().multiply(quantity);
            if (batch.status() == ExpiryStatus.EXPIRED) {
                expiredCost = expiredCost.add(batchCost);
            } else {
                cost = cost.add(batchCost);
                retail = retail.add(sellingPrices.get(batch.productId()).multiply(quantity));
            }
        }

        LocalDateTime startOfDay = LocalDate.now(clock).atStartOfDay();
        return new MoneySummary(cost, retail, expiredCost,
                sales.totalSince(startOfDay), sales.countByCreatedAtGreaterThanEqual(startOfDay));
    }
}
