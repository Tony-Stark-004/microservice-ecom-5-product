package com.ecommerce.product.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;


@RequiredArgsConstructor
@Service
public class ProductService {

    private final ProductRepository productRepository;

    /* creating product */
    public ProductResponse createProduct(ProductRequest productRequest) {

        Product product = new Product();

        /* converting Product-Request to Product */
        productRequestToProduct(product, productRequest);
        Product savedProduct = productRepository.save(product);

        /* converting Product to ProductResponse */
        return productToProductResponse(savedProduct);
    }

    /* Update product */
    public ProductResponse updateProduct(Long id, ProductRequest productRequest) {
        Product product = productRepository.findById(id)
                .map(p -> this.productRequestToProduct(p, productRequest))
                .orElseThrow(() -> new NoSuchElementException("Product not found with id: " + id));
                
        Product updatedProduct = productRepository.save(product);
        return this.productToProductResponse(updatedProduct);
    }

    /* fetch product */
    public ProductResponse fetchActiveProductById(Long id) {
        Product product = productRepository.findByIdAndActiveTrue(id)
            .orElseThrow(() -> new NoSuchElementException("Product not found with id: " + id));
        return this.productToProductResponse(product);
    }

    /* fetch all products */
    public List<ProductResponse> fetchAllProducts() {
        List<ProductResponse> products = productRepository.findByActiveTrue().stream().map(this::productToProductResponse).collect(Collectors.toList());
        return products;
    }

    /* delete a product */
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new NoSuchElementException("Product not found with id: " + id);
        }
        productRepository.deleteById(id);
    }

    /* searching products */
    public List<ProductResponse> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword).stream().map(this::productToProductResponse).collect(Collectors.toList());
    }

    /* Helper converting ProductRequest to Product */
    private Product productRequestToProduct(Product product, ProductRequest productRequest) {

        product.setName(productRequest.getName());
        product.setDescription(productRequest.getDescription());
        product.setPrice(productRequest.getPrice());
        product.setStockQuantity(productRequest.getStockQuantity());
        product.setCategory(productRequest.getCategory());
        product.setImageUrl(productRequest.getImageUrl());

        return product;
    }

    /* Helper converting Product to ProductResponse */
    private ProductResponse productToProductResponse(Product product) {
        ProductResponse productResponse = new ProductResponse();

        productResponse.setName(product.getName());
        productResponse.setDescription(product.getDescription());
        productResponse.setPrice(product.getPrice());
        productResponse.setStockQuantity(product.getStockQuantity());
        productResponse.setCategory(product.getCategory());
        productResponse.setImageUrl(product.getImageUrl());
        productResponse.setActive(product.getActive());

        return productResponse;
    }

}
