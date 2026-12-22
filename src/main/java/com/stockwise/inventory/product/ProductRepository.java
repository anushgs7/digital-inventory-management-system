package com.stockwise.inventory.product;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for {@link Product}. */
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByBarcode(String barcode);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    List<Product> findByActiveTrueOrderByName();

    /** Matches part of the name, barcode or category, ignoring case. */
    @Query("""
            select p from Product p
            where lower(p.name) like lower(concat('%', :text, '%'))
               or lower(p.barcode) like lower(concat('%', :text, '%'))
               or lower(coalesce(p.category, '')) like lower(concat('%', :text, '%'))
            order by p.name
            """)
    List<Product> search(@Param("text") String text);

    /**
     * Loads a product and locks its row until the transaction ends.
     *
     * <p>Every stock change takes this lock first, so two cashiers selling the last
     * item are handled one after the other instead of both succeeding.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);
}
