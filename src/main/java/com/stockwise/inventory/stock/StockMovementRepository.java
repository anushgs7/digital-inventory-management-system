package com.stockwise.inventory.stock;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** Database access for {@link StockMovement}. */
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByProductIdOrderById(Long productId);
}
