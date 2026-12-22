package com.stockwise.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import com.stockwise.inventory.product.Product;
import com.stockwise.inventory.sales.BillingService;
import com.stockwise.inventory.sales.CartLine;
import com.stockwise.inventory.sales.Receipt;
import com.stockwise.inventory.stock.BatchView;
import com.stockwise.inventory.stock.MovementType;
import com.stockwise.inventory.stock.StockMovement;
import com.stockwise.inventory.stock.StockMovementRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The rules that protect stock and money: FEFO, expiry and all-or-nothing checkout. */
class BillingTest extends IntegrationTest {

    @Autowired
    private BillingService billingService;

    @Autowired
    private StockMovementRepository movements;

    @Test
    void sellsTheSoonestExpiringBatchFirstAndSpillsIntoTheNext() {
        Product product = newProduct("10.00");
        // Received in the "wrong" order on purpose.
        receive(product, 5, 90);
        receive(product, 3, 10);

        Long saleId = billingService.checkout(List.of(new CartLine(product.getId(), 4)), "cashier");

        assertThat(batchesOf(product)).singleElement().satisfies(batch -> {
            assertThat(batch.expiryDate()).isEqualTo(today().plusDays(90));
            assertThat(batch.quantity()).isEqualTo(4);
        });
        Receipt receipt = billingService.receipt(saleId, "cashier", false);
        assertThat(receipt.lines()).singleElement()
                .satisfies(line -> assertThat(line.quantity()).isEqualTo(4));
        assertThat(receipt.total()).isEqualByComparingTo(new BigDecimal("40.00"));
    }

    @Test
    void neverSellsExpiredStock() {
        Product product = newProduct("10.00");
        stockService.addOpeningStock(product.getId(), 5, today().minusDays(1), BigDecimal.ONE, "owner");
        receive(product, 2, 0);     // expires today, so it can still be sold

        assertThat(stockService.sellableQuantity(product.getId())).isEqualTo(2);
        assertThatThrownBy(() -> billingService.checkout(List.of(new CartLine(product.getId(), 3)), "cashier"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2 available");
    }

    @Test
    void aFailedCheckoutChangesNothing() {
        Product plenty = newProduct("10.00");
        Product scarce = newProduct("10.00");
        receive(plenty, 10, 30);
        receive(scarce, 1, 30);
        int billsBefore = billingService.recent("owner", true).size();

        assertThatThrownBy(() -> billingService.checkout(
                List.of(new CartLine(plenty.getId(), 2), new CartLine(scarce.getId(), 2)), "cashier"))
                .isInstanceOf(BusinessException.class);

        assertThat(stockService.sellableQuantity(plenty.getId())).isEqualTo(10);
        assertThat(billingService.recent("owner", true)).hasSize(billsBefore);
    }

    @Test
    void twoCashiersCannotBothSellTheLastItem() throws Exception {
        Product product = newProduct("10.00");
        receive(product, 1, 30);
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> results = List.of("first", "second").stream()
                    .map(cashier -> pool.submit(() -> {
                        start.await();
                        try {
                            billingService.checkout(List.of(new CartLine(product.getId(), 1)), cashier);
                            return true;
                        } catch (BusinessException notEnoughStock) {
                            return false;
                        }
                    }))
                    .toList();
            start.countDown();

            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(stockService.sellableQuantity(product.getId())).isZero();
    }

    @Test
    void everyChangeIsRecordedAndTheHistoryAddsUp() {
        Product product = newProduct("10.00");
        receive(product, 10, 30);
        billingService.checkout(List.of(new CartLine(product.getId(), 3)), "cashier");
        stockService.adjust(batchesOf(product).getFirst().id(), 2, MovementType.ADJUST_DAMAGE, "Leaked", "manager");

        List<StockMovement> history = movements.findByProductIdOrderById(product.getId());
        assertThat(history).extracting(StockMovement::getType)
                .containsExactly(MovementType.RECEIVE, MovementType.SALE, MovementType.ADJUST_DAMAGE);
        assertThat(history.stream().mapToInt(StockMovement::getQtyDelta).sum())
                .isEqualTo((int) stockService.sellableQuantity(product.getId()))
                .isEqualTo(5);
    }

    @Test
    void aPriceChangeDoesNotRewriteOldBills() {
        Product product = newProduct("10.00");
        receive(product, 5, 30);
        Long saleId = billingService.checkout(List.of(new CartLine(product.getId(), 1)), "cashier");

        var form = com.stockwise.inventory.product.ProductForm.from(product);
        form.setSellingPrice(new BigDecimal("99.00"));
        productService.update(product.getId(), form);

        assertThat(billingService.receipt(saleId, "cashier", false).total())
                .isEqualByComparingTo(new BigDecimal("10.00"));
    }

    @Test
    void cashiersCanOnlyOpenTheirOwnBills() {
        Product product = newProduct("10.00");
        receive(product, 5, 30);
        Long saleId = billingService.checkout(List.of(new CartLine(product.getId(), 1)), "first");

        assertThatThrownBy(() -> billingService.receipt(saleId, "second", false))
                .isInstanceOf(NotFoundException.class);
        assertThat(billingService.receipt(saleId, "owner", true)).isNotNull();
    }

    @Test
    void expiredGoodsCannotBeReceived() {
        Product product = newProduct("10.00");

        assertThatThrownBy(() -> receive(product, 1, -1)).isInstanceOf(BusinessException.class);
    }

    private void receive(Product product, int quantity, int daysToExpiry) {
        stockService.receive(product.getId(), quantity, today().plusDays(daysToExpiry), BigDecimal.ONE, "manager");
    }

    private List<BatchView> batchesOf(Product product) {
        return stockService.batchesInStock().stream()
                .filter(batch -> batch.productId().equals(product.getId()))
                .toList();
    }
}
