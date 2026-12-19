package com.mycompany.hospitalsystem.pharmacy;

import java.io.Serializable;

public class Medication implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String name;
    private int stock;
    private int reorderLevel;
    private double unitPrice;

    public Medication(String id, String name, int stock, int reorderLevel, double unitPrice) {
        this.id = id;
        this.name = name;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
        this.unitPrice = unitPrice;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getStock() { return stock; }
    public int getReorderLevel() { return reorderLevel; }
    public double getUnitPrice() { return unitPrice; }
}
