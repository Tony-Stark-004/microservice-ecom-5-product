package com.ecommerce.product.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;

@Schema(description = "Request payload for creating or updating a product")
@Data
public class ProductRequest {

    @Schema(description = "Product name", example = "Wireless Noise-Cancelling Headphones")
    private String name;

    @Schema(description = "Detailed product description", example = "Over-ear headphones with 30h battery life and ANC")
    private String description;

    @Schema(description = "Selling price in INR", example = "4999.00")
    private BigDecimal price;

    @Schema(description = "Units available in stock", example = "50")
    private Integer stockQuantity;

    @Schema(description = "Product category", example = "Electronics")
    private String category;

    @Schema(description = "URL to the product image", example = "https://cdn.ecom.local/products/headphones.jpg")
    private String imageUrl;
}
