package com.project.kream.Repository;

import java.util.List;
import com.project.kream.Model.Entity.Cart;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartRepository extends JpaRepository<Cart, Long> {
    Long countByProductIdAndSizeTypeAndCustomerId(Long productId, String size, Long customerId);

    List<Cart> findAllByProductIdAndSizeTypeAndCustomerId(Long productId, String sizeType, Long customerId);

}
