package com.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    private int saleId;
    private int attendantId;
    private LocalDateTime saleDate;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private List<SaleItem> items = new ArrayList<>();
    private Payment payment;

    public int getSaleId() { return saleId; }
    public void setSaleId(int v) { this.saleId = v; }
    public int getAttendantId() { return attendantId; }
    public void setAttendantId(int v) { this.attendantId = v; }
    public LocalDateTime getSaleDate() { return saleDate; }
    public void setSaleDate(LocalDateTime v) { this.saleDate = v; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal v) { this.totalAmount = v; }
    public List<SaleItem> getItems() { return items; }
    public void setItems(List<SaleItem> v) { this.items = v; }
    public Payment getPayment() { return payment; }
    public void setPayment(Payment v) { this.payment = v; }

    @Override
    public String toString() {
        return "Sale #" + saleId + " | " + saleDate + " | total=" + totalAmount;
    }
}
