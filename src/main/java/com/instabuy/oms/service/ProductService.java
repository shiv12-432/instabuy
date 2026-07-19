package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import com.instabuy.oms.entity.Product;
import com.instabuy.oms.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Provides CRUD and stock management operations for products,
 * with seller-ownership checks on mutating operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    /** Returns all products in the catalog. */
    public List<Product> getAllProducts() {
        log.debug("Fetching all products");
        return productRepository.findAll();
    }

    /** Returns all products owned by the specified seller. */
    public List<Product> getProductsBySeller(Long sellerId) {
        log.debug("Fetching products for seller: {}", sellerId);
        return productRepository.findBySellerId(sellerId);
    }

    /** Returns a product by ID or throws if not found. */
    public Product getProductById(Long id) {
        log.debug("Fetching product by id: {}", id);
        return productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.PRODUCT_NOT_FOUND + id));
    }

    /** Persists a new product after normalising its discount percentage. */
    @Transactional
    public Product createProduct(Product product) {
        log.info("Creating product: {}", product.getSku());
        product.setDiscountPercent(normalizeDiscount(product.getDiscountPercent()));
        return productRepository.save(product);
    }

    /** Assigns seller ownership then delegates to createProduct. */
    @Transactional
    public Product createSellerProduct(Product product, Long sellerId) {
        product.setSellerId(sellerId);
        return createProduct(product);
    }

    /** Updates all mutable fields of an existing product. */
    @Transactional
    public Product updateProduct(Long productId, Product updatedProduct) {
        Product product = getProductById(productId);
        product.setSku(updatedProduct.getSku());
        product.setName(updatedProduct.getName());
        product.setDescription(updatedProduct.getDescription());
        product.setImageUrl(updatedProduct.getImageUrl());
        product.setPrice(updatedProduct.getPrice());
        product.setDiscountPercent(normalizeDiscount(updatedProduct.getDiscountPercent()));
        product.setStock(updatedProduct.getStock());
        product.setCategory(updatedProduct.getCategory());
        log.info("Product updated: {}", product.getSku());
        return productRepository.save(product);
    }

    /** Updates a product only if it belongs to the given seller. */
    @Transactional
    public Product updateSellerProduct(Long productId, Product updatedProduct, Long sellerId) {
        Product product = getSellerOwnedProduct(productId, sellerId);
        product.setSku(updatedProduct.getSku());
        product.setName(updatedProduct.getName());
        product.setDescription(updatedProduct.getDescription());
        product.setImageUrl(updatedProduct.getImageUrl());
        product.setPrice(updatedProduct.getPrice());
        product.setDiscountPercent(normalizeDiscount(updatedProduct.getDiscountPercent()));
        product.setStock(updatedProduct.getStock());
        product.setCategory(updatedProduct.getCategory());
        log.info("Seller product updated: {}", product.getSku());
        return productRepository.save(product);
    }

    /** Deletes a product only if it belongs to the given seller. */
    @Transactional
    public void deleteSellerProduct(Long productId, Long sellerId) {
        productRepository.delete(getSellerOwnedProduct(productId, sellerId));
    }

    /** Decrements stock using a pessimistic lock; throws if stock is insufficient. */
    @Transactional
    public void reduceStock(Long productId, int quantity) {
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new IllegalArgumentException(AppConstants.PRODUCT_NOT_FOUND + productId));
        if (product.getStock() < quantity)
            throw new IllegalStateException(AppConstants.INSUFFICIENT_STOCK + product.getSku());
        product.setStock(product.getStock() - quantity);
        productRepository.save(product);
        log.info("Stock reduced for product {}: -{}", product.getSku(), quantity);
    }

    /** Increments stock (used on order cancellation). */
    @Transactional
    public void restoreStock(Long productId, int quantity) {
        Product product = getProductById(productId);
        product.setStock(product.getStock() + quantity);
        productRepository.save(product);
        log.info("Stock restored for product {}: +{}", product.getSku(), quantity);
    }

    /** Sets an absolute stock value for a product. */
    @Transactional
    public Product updateStock(Long productId, int stock) {
        Product product = getProductById(productId);
        product.setStock(stock);
        log.info("Stock updated for product {}: {}", product.getSku(), stock);
        return productRepository.save(product);
    }

    /** Sets an absolute stock value for a seller-owned product. */
    @Transactional
    public Product updateSellerStock(Long productId, int stock, Long sellerId) {
        Product product = getSellerOwnedProduct(productId, sellerId);
        product.setStock(stock);
        log.info("Seller stock updated for product {}: {}", product.getSku(), stock);
        return productRepository.save(product);
    }

    /** Returns the product after verifying it belongs to the seller; throws otherwise. */
    private Product getSellerOwnedProduct(Long productId, Long sellerId) {
        Product product = getProductById(productId);
        if (!sellerId.equals(product.getSellerId())) {
            throw new IllegalArgumentException(AppConstants.PRODUCT_NOT_BELONGS_TO_SELLER);
        }
        return product;
    }

    /** Clamps a discount percentage to the range [0, 95], defaulting null to 0. */
    private int normalizeDiscount(Integer discountPercent) {
        if (discountPercent == null) return 0;
        return Math.max(0, Math.min(AppConstants.MAX_DISCOUNT_PERCENT, discountPercent));
    }

}
