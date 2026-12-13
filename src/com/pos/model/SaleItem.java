package com.pos.model;

import java.math.BigDecimal;

public class SaleItem {
    private int saleItemId;
    private int saleId;
    private int productId;
    private String productName;   // filled when reading (JOIN) or at checkout
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;

    public int getSaleItemId() { return saleItemId; }
    public void setSaleItemId(int v) { this.saleItemId = v; }
    public int getSaleId() { return saleId; }
    public void setSaleId(int v) { this.saleId = v; }
    public int getProductId() { return productId; }
    public void setProductId(int v) { this.productId = v; }
    public String getProductName() { return productName; }
    public void setProductName(String v) { this.productName = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { this.quantity = v; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal v) { this.unitPrice = v; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal v) { this.lineTotal = v; }

    @Override
    public String toString() {
        return productName + " x" + quantity + " @ " + unitPrice + " = " + lineTotal;
    }
}
