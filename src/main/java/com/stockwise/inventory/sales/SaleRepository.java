package com.stockwise.inventory.sales;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database access for {@link Sale}. */
public interface SaleRepository extends JpaRepository<Sale, Long> {

    @Query("select s from Sale s left join fetch s.items where s.id = :id")
    Optional<Sale> findWithItems(@Param("id") Long id);

    List<Sale> findTop50ByOrderByIdDesc();

    List<Sale> findTop50ByCashierOrderByIdDesc(String cashier);

    long countByCreatedAtGreaterThanEqual(LocalDateTime from);

    @Query("select coalesce(sum(s.total), 0) from Sale s where s.createdAt >= :from")
    BigDecimal totalSince(@Param("from") LocalDateTime from);
}
