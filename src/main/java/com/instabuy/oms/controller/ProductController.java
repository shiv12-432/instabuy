package com.instabuy.oms.controller;

import com.instabuy.oms.entity.Product;
import com.instabuy.oms.security.AuthPrincipal;
import com.instabuy.oms.security.AuthTokenService;
import com.instabuy.oms.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for product catalog management.
 * Sellers manage their own products; unauthenticated callers receive the full catalog.
 */
@Slf4j
@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final AuthTokenService authService;

    public ProductController(ProductService productService, AuthTokenService authService) {
        this.productService = productService;
        this.authService = authService;
    }

    /** Returns all products, or only the seller's products when called by a seller. */
    @GetMapping
    public List<Product> listProducts(@RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("GET /api/products");
        if (authorization != null && !authorization.isBlank()) {
            AuthPrincipal principal = authService.requirePrincipal(authorization);
            if (principal.isSeller()) return productService.getProductsBySeller(principal.id());
        }
        return productService.getAllProducts();
    }

    /** Returns a single product by ID. */
    @GetMapping("/{id}")
    public Product getProduct(@PathVariable Long id) {
        log.debug("GET /api/products/{}", id);
        return productService.getProductById(id);
    }

    /** Creates a new product owned by the authenticated seller. */
    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("POST /api/products - sku: {}", product.getSku());
        AuthPrincipal seller = authService.requireSeller(authorization);
        return ResponseEntity.ok(productService.createSellerProduct(product, seller.id()));
    }

    /** Updates an existing product owned by the authenticated seller. */
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long id, @RequestBody Product product, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/products/{}", id);
        AuthPrincipal seller = authService.requireSeller(authorization);
        return ResponseEntity.ok(productService.updateSellerProduct(id, product, seller.id()));
    }

    /** Sets an absolute stock count for a seller-owned product. */
    @PutMapping("/{id}/stock")
    public Product updateStock(@PathVariable Long id, @RequestParam int stock, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("PUT /api/products/{}/stock - stock: {}", id, stock);
        AuthPrincipal seller = authService.requireSeller(authorization);
        return productService.updateSellerStock(id, stock, seller.id());
    }

    /** Deletes a seller-owned product. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String authorization) {
        log.debug("DELETE /api/products/{}", id);
        AuthPrincipal seller = authService.requireSeller(authorization);
        productService.deleteSellerProduct(id, seller.id());
        return ResponseEntity.noContent().build();
    }

    /** Decrements product stock by the given quantity (used during order creation). */
    @PostMapping("/{id}/reduce")
    public ResponseEntity<Void> reduceStock(@PathVariable Long id, @RequestParam int quantity) {
        log.debug("POST /api/products/{}/reduce - qty: {}", id, quantity);
        productService.reduceStock(id, quantity);
        return ResponseEntity.ok().build();
    }

    /** Increments product stock by the given quantity (used during order cancellation). */
    @PostMapping("/{id}/restore")
    public ResponseEntity<Void> restoreStock(@PathVariable Long id, @RequestParam int quantity) {
        log.debug("POST /api/products/{}/restore - qty: {}", id, quantity);
        productService.restoreStock(id, quantity);
        return ResponseEntity.ok().build();
    }
}
