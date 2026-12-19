package com.mycompany.hospitalsystem.backend.Accountant;
import java.io.Serializable;

public class InvoiceItem implements Serializable {
    private static final long serialVersionUID = 1L;
    private String description;
    private int qty;
    private double unitPrice;

    public InvoiceItem(String description, int qty, double unitPrice) {
        if (description == null || description.trim().isEmpty()
                || qty <= 0 || !Double.isFinite(unitPrice) || unitPrice < 0
                || !Double.isFinite(qty * unitPrice)) {
            throw new IllegalArgumentException("Invalid invoice item");
        }
        this.description = description;
        this.qty = qty;
        this.unitPrice = unitPrice;
    }

    public String getDescription() {
        return description;
    }

    public int getQty() {
        return qty;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public double amount() {
        return qty * unitPrice;
    }
}