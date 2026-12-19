package com.mycompany.hospitalsystem.backend.pharmacy;

import java.io.Serializable;

public class Medication implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private int stock;
    private int reorderLevel;
    private double unitPrice;

    public Medication(String id, String name, int stock, int reorderLevel, double unitPrice) {
        if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty()
                || stock < 0 || reorderLevel < 0 || !Double.isFinite(unitPrice)
                || unitPrice < 0) {
            throw new IllegalArgumentException("Invalid medication information");
        }

        this.id = id.trim();
        this.name = name.trim();
        this.stock = stock;
        this.reorderLevel = reorderLevel;
        this.unitPrice = unitPrice;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public synchronized int getStock() { return stock; }
    public int getReorderLevel() { return reorderLevel; }
    public double getUnitPrice() { return unitPrice; }

    public synchronized boolean reserve(int quantity) {
        if (quantity <= 0 || quantity > stock) {
            return false;
        }
        stock -= quantity;
        return true;
    }

    public synchronized void addStock(int quantity) {
        if (quantity <= 0 || quantity > Integer.MAX_VALUE - stock) {
            throw new IllegalArgumentException("Stock quantity is invalid or exceeds the supported limit");
        }
        stock += quantity;
    }

    synchronized void restoreStock(int stock) {
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }
        this.stock = stock;
    }

    public synchronized boolean isLowStock() {
        return stock <= reorderLevel;
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
