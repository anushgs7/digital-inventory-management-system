package com.stockwise.inventory.sales;

import com.stockwise.inventory.common.BusinessException;
import com.stockwise.inventory.common.NotFoundException;
import com.stockwise.inventory.stock.StockService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Checkout and bill lookup. */
@Service
@Transactional
public class BillingService {

    private final SaleRepository sales;
    private final StockService stockService;
    private final Clock clock;

    public BillingService(SaleRepository sales, StockService stockService, Clock clock) {
        this.sales = sales;
        this.stockService = stockService;
        this.clock = clock;
    }

    /**
     * Turns a cart into a bill.
     *
     * <p>Everything happens in one transaction: if any line cannot be filled, no bill
     * is saved and no stock moves.
     *
     * @return the id of the new bill
     * @throws BusinessException if the cart is empty or stock is short
     */
    public Long checkout(List<CartLine> cart, String cashier) {
        if (cart == null || cart.isEmpty()) {
            throw new BusinessException("The cart is empty.");
        }
        // Merging duplicates, sorted by product id: every checkout then locks products
        // in the same order, so two of them cannot deadlock each other.
        Map<Long, Integer> quantities = new TreeMap<>();
        cart.forEach(line -> quantities.merge(line.productId(), line.quantity(), Integer::sum));

        // Saved first so that stock movements can quote the bill number.
        Sale sale = sales.save(new Sale(cashier, LocalDateTime.now(clock)));
        quantities.forEach((productId, quantity) ->
                stockService.removeForSale(productId, quantity, cashier, sale.getBillNo())
                        .forEach(part -> sale.addItem(new SaleItem(sale, part.batch(), part.quantity()))));
        return sale.getId();
    }

    /**
     * Loads a bill for printing.
     *
     * @param seeAll {@code true} for the owner; otherwise only the user's own bills
     * @throws NotFoundException if there is no such bill or the user may not see it
     */
    @Transactional(readOnly = true)
    public Receipt receipt(Long saleId, String username, boolean seeAll) {
        Sale sale = sales.findWithItems(saleId)
                .filter(found -> seeAll || found.getCashier().equals(username))
                .orElseThrow(() -> new NotFoundException("Bill not found"));

        // A product taken from two batches appears once on the receipt.
        Map<String, Receipt.Line> lines = new LinkedHashMap<>();
        for (SaleItem item : sale.getItems()) {
            String key = item.getProduct().getId() + "@" + item.getUnitPrice();
            lines.merge(key,
                    new Receipt.Line(item.getProductName(), item.getQty(), item.getUnitPrice(), item.getLineTotal()),
                    BillingService::combine);
        }
        return new Receipt(sale.getBillNo(), sale.getCreatedAt(), sale.getCashier(),
                List.copyOf(lines.values()), sale.getTotal());
    }

    /** The latest 50 bills: all of them for the owner, otherwise the user's own. */
    @Transactional(readOnly = true)
    public List<Sale> recent(String username, boolean seeAll) {
        return seeAll ? sales.findTop50ByOrderByIdDesc() : sales.findTop50ByCashierOrderByIdDesc(username);
    }

    private static Receipt.Line combine(Receipt.Line first, Receipt.Line second) {
        BigDecimal total = first.lineTotal().add(second.lineTotal());
        return new Receipt.Line(first.name(), first.quantity() + second.quantity(), first.unitPrice(), total);
    }
}
