package com.instabuy.oms.service;

import com.instabuy.oms.dto.OrderRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
public class StockConcurrencyTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductService productService;

    @Test
    void onlyOneOrderSucceedsWhenStockIsOne() throws InterruptedException {
        // Product ID 1 must exist with stock = 1 in your DB before running
        Long productId = 1L;
        productService.updateStock(productId, 1); // reset stock to 1

        int threads = 5;
        CountDownLatch latch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        for (int i = 0; i < threads; i++) {
            String customer = "User" + i;
            executor.submit(() -> {
                try {
                    latch.await(); // all threads start at the same time
                    OrderRequest req = new OrderRequest();
                    req.setProductId(productId);
                    req.setQuantity(1);
                    req.setCustomerName(customer);
                    orderService.createOrder(req);
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failCount.incrementAndGet();
                }
            });
        }

        latch.countDown(); // release all threads simultaneously
        executor.shutdown();
        executor.awaitTermination(10, java.util.concurrent.TimeUnit.SECONDS);

        System.out.println("Success: " + successCount.get() + ", Failed: " + failCount.get());

        assertEquals(1, successCount.get(), "Only 1 order should succeed when stock is 1");
        assertEquals(4, failCount.get(), "Remaining 4 should fail with insufficient stock");
    }
}
