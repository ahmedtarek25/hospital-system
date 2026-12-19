package com.mycompany.hospitalsystem.backend.Accountant;
public class TaxDecorator implements Priced {
    private Priced priced;
    private double taxPercent;

    public TaxDecorator(Priced priced, double taxPercent) {
        if (priced == null || !Double.isFinite(taxPercent) || taxPercent < 0) {
            throw new IllegalArgumentException("Invalid tax");
        }
        this.priced = priced;
        this.taxPercent = taxPercent;
    }

    @Override
    public double price() {
        return priced.price() * (1 + taxPercent / 100.0);
    }
}