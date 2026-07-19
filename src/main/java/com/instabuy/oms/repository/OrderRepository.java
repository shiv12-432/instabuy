package com.instabuy.oms.repository;

import com.instabuy.oms.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {
    List<OrderEntity> findByCustomerNameIgnoreCase(String customerName);
    List<OrderEntity> findBySellerId(Long sellerId);
}
