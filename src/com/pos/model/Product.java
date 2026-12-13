package com.pos.model;

import java.math.BigDecimal;

public class Product {
    private int productId;
    private String sku;
    private String name;
    private String description;
    private BigDecimal unitPrice;
    private int stockQty;
    private boolean active = true;

    public Product() { }

    public Product(String sku, String name, String description,
                   BigDecimal unitPrice, int stockQty) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.unitPrice = unitPrice;
        this.stockQty = stockQty;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public int getStockQty() { return stockQty; }
    public void setStockQty(int stockQty) { this.stockQty = stockQty; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return productId + " | " + sku + " | " + name + " | " + unitPrice + " | stock=" + stockQty;
    }
}