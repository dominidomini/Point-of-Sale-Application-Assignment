package com.pos.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {
    private int paymentId;
    private int saleId;
    private String method;        // CASH, MPESA, CARD
    private BigDecimal amountPaid;
    private BigDecimal changeGiven = BigDecimal.ZERO;
    private String referenceNo;
    private LocalDateTime paidAt;

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int v) { this.paymentId = v; }
    public int getSaleId() { return saleId; }
    public void setSaleId(int v) { this.saleId = v; }
    public String getMethod() { return method; }
    public void setMethod(String v) { this.method = v; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public void setAmountPaid(BigDecimal v) { this.amountPaid = v; }
    public BigDecimal getChangeGiven() { return changeGiven; }
    public void setChangeGiven(BigDecimal v) { this.changeGiven = v; }
    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String v) { this.referenceNo = v; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime v) { this.paidAt = v; }

    @Override
    public String toString() {
        return method + " paid=" + amountPaid + " change=" + changeGiven +
               (referenceNo == null ? "" : " ref=" + referenceNo);
    }
}
