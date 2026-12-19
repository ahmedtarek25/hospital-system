package com.mycompany.hospitalsystem.backend.Accountant;
public class DiscountDecorator implements Priced {
    private Priced priced;
    private double discountPercent;

    public DiscountDecorator(Priced priced, double discountPercent) {
        if (priced == null || !Double.isFinite(discountPercent)
                || discountPercent < 0 || discountPercent > 100) {
            throw new IllegalArgumentException("Invalid discount");
        }
        this.priced = priced;
        this.discountPercent = discountPercent;
    }

    @Override
    public double price() {
        return priced.price() * (1 - discountPercent / 100.0);
    }
}