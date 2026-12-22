package com.stockwise.inventory.stock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Database access for {@link StockBatch}.
 *
 * <p>"Sellable" means there is stock left and it has not passed its expiry date. Goods
 * can still be sold on the expiry date itself.
 */
public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {

    /** Sellable batches of a product in the order they should be sold (FEFO). */
    @Query("""
            select b from StockBatch b
            where b.product.id = :productId and b.qtyRemaining > 0
              and (b.expiryDate is null or b.expiryDate >= :today)
            order by b.expiryDate asc nulls last, b.receivedAt asc, b.id asc
            """)
    List<StockBatch> findSellable(@Param("productId") Long productId, @Param("today") LocalDate today);

    /** Every batch that still has stock, including expired ones, soonest expiry first. */
    @Query("""
            select b from StockBatch b join fetch b.product p
            where b.qtyRemaining > 0
            order by b.expiryDate asc nulls last, p.name asc, b.id asc
            """)
    List<StockBatch> findInStock();

    @Query("select b from StockBatch b join fetch b.product where b.id = :id")
    Optional<StockBatch> findWithProduct(@Param("id") Long id);

    /** Looks up the product without loading the batch, so the product can be locked first. */
    @Query("select b.product.id from StockBatch b where b.id = :id")
    Optional<Long> findProductId(@Param("id") Long batchId);

    @Query("""
            select coalesce(sum(b.qtyRemaining), 0) from StockBatch b
            where b.product.id = :productId
              and (b.expiryDate is null or b.expiryDate >= :today)
            """)
    long sellableQuantity(@Param("productId") Long productId, @Param("today") LocalDate today);

    @Query("""
            select new com.stockwise.inventory.stock.ProductQuantity(b.product.id, sum(b.qtyRemaining))
            from StockBatch b
            where b.expiryDate is null or b.expiryDate >= :today
            group by b.product.id
            """)
    List<ProductQuantity> sellableQuantities(@Param("today") LocalDate today);
}
