package com.mycompany.hospitalsystem.backend.Accountant;
public class BasePrice implements Priced {
    private double amount;

    public BasePrice(double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        this.amount = amount;
    }

    @Override
    public double price() {
        return amount;
    }
}