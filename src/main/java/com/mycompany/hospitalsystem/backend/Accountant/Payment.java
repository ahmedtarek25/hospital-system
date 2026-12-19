package com.mycompany.hospitalsystem.backend.Accountant;
import java.io.Serializable;
import java.time.LocalDate;

public class Payment implements Serializable {
    private static final long serialVersionUID = 1L;
    private double amount;
    private LocalDate date;
    private Method method;

    public Payment(double amount, Method method) {
        if (amount <= 0 || method == null) {
            throw new IllegalArgumentException("Payment amount and method must be valid");
        }
        this.amount = amount;
        this.method = method;
        this.date = LocalDate.now();
    }

    public double getAmount() {
        return amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public Method getMethod() {
        return method;
    }
}