package com.mycompany.hospitalsystem.backend.Accountant;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.patient.Patient;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;
    private String invoiceNo;
    private InvoiceStatus status;
    private double paidAmount;
    private Patient patient;
    private List<InvoiceItem> items;
    private List<Payment> payments;
    private double discountPercent;
    private double taxPercent;

    public Invoice(String invoiceNo, Patient patient) {
        if (invoiceNo == null || invoiceNo.trim().isEmpty() || patient == null) {
            throw new IllegalArgumentException("Invoice number and patient are required");
        }
        this.invoiceNo = invoiceNo;
        this.patient = patient;
        this.status = InvoiceStatus.UNPAID;
        this.paidAmount = 0;
        this.items = new ArrayList<>();
        this.payments = new ArrayList<>();
    }

    public synchronized void addItem(InvoiceItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Invoice item cannot be null");
        }
        if (paidAmount > 0) {
            throw new IllegalStateException("Cannot change invoice items after payment");
        }
        items.add(item);
    }

    public synchronized double subtotal() {
        double sum = 0;
        for (InvoiceItem item : items) {
            sum += item.amount();
        }
        return sum;
    }

    public synchronized double total() {
        Priced price = new BasePrice(subtotal());
        if (discountPercent > 0) {
            price = new DiscountDecorator(price, discountPercent);
        }
        if (taxPercent > 0) {
            price = new TaxDecorator(price, taxPercent);
        }
        return Math.round(price.price() * 100.0) / 100.0;
    }

    public synchronized double remaining() {
        return Math.max(0, total() - paidAmount);
    }

    public synchronized void pay(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null");
        }
        if (payment.getAmount() > remaining() + 0.001) {
            throw new IllegalArgumentException("Payment is greater than remaining balance");
        }
        paidAmount += payment.getAmount();
        payments.add(payment);

        if (remaining() <= 0.001) {
            paidAmount = total();
            status = InvoiceStatus.PAID;
        } else {
            status = InvoiceStatus.PARTIALLY_PAID;
        }
    }

    public synchronized void setDiscountPercent(double discountPercent) {
        if (discountPercent < 0 || discountPercent > 100 || paidAmount > 0) {
            throw new IllegalArgumentException("Invalid discount or invoice already paid");
        }
        this.discountPercent = discountPercent;
    }

    public synchronized void setTaxPercent(double taxPercent) {
        if (taxPercent < 0 || paidAmount > 0) {
            throw new IllegalArgumentException("Invalid tax or invoice already paid");
        }
        this.taxPercent = taxPercent;
    }

    public String getInvoiceNo() { return invoiceNo; }
    public Patient getPatient() { return patient; }
    public synchronized InvoiceStatus getStatus() { return status; }
    public synchronized double getPaidAmount() { return paidAmount; }
    public synchronized double getDiscountPercent() { return discountPercent; }
    public synchronized double getTaxPercent() { return taxPercent; }

    public synchronized List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    public synchronized List<Payment> getPayments() {
        return Collections.unmodifiableList(new ArrayList<>(payments));
    }
}