package com.mycompany.hospitalsystem.backend.Accountant;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.patient.Patient;

public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;
    private String invoiceNo;
    private String consultationId;
    private InvoiceStatus status;
    private double paidAmount;
    private Patient patient;
    private List<InvoiceItem> items;
    private List<Payment> payments;
    private double discountPercent;
    private double taxPercent;

    public Invoice(String invoiceNo, Patient patient) {
        this(invoiceNo, patient, null);
    }

    public Invoice(String invoiceNo, Patient patient, String consultationId) {
        if (invoiceNo == null || invoiceNo.trim().isEmpty() || patient == null) {
            throw new IllegalArgumentException("Invoice number and patient are required");
        }
        this.invoiceNo = invoiceNo;
        this.consultationId = consultationId;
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
        if (!Double.isFinite(item.amount())) {
            throw new IllegalArgumentException("Invoice item amount exceeds the supported limit");
        }
        items.add(item);
    }

    public synchronized double subtotal() {
        double sum = 0;
        for (InvoiceItem item : items) {
            sum += item.amount();
            if (!Double.isFinite(sum)) {
                throw new IllegalStateException("Invoice subtotal exceeds the supported limit");
            }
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
        double total = price.price();
        if (!Double.isFinite(total) || total < 0
                || total > Long.MAX_VALUE / 100.0) {
            throw new IllegalStateException("Invoice total exceeds the supported limit");
        }
        return Math.round(total * 100.0) / 100.0;
    }

    public synchronized double remaining() {
        return Math.round(Math.max(0, total() - paidAmount) * 100.0) / 100.0;
    }

    public synchronized void pay(Payment payment) {
        if (payment == null) {
            throw new IllegalArgumentException("Payment cannot be null");
        }
        if (payment.getAmount() > remaining()) {
            throw new IllegalArgumentException("Payment is greater than remaining balance");
        }
        paidAmount = Math.round((paidAmount + payment.getAmount()) * 100.0) / 100.0;
        payments.add(payment);

        if (remaining() == 0) {
            paidAmount = total();
            status = InvoiceStatus.PAID;
        } else {
            status = InvoiceStatus.PARTIALLY_PAID;
        }
    }

    public synchronized void setDiscountPercent(double discountPercent) {
        if (!Double.isFinite(discountPercent) || discountPercent < 0
                || discountPercent > 100 || paidAmount > 0) {
            throw new IllegalArgumentException("Invalid discount or invoice already paid");
        }
        this.discountPercent = discountPercent;
    }

    public synchronized void setTaxPercent(double taxPercent) {
        if (!Double.isFinite(taxPercent) || taxPercent < 0 || paidAmount > 0) {
            throw new IllegalArgumentException("Invalid tax or invoice already paid");
        }
        this.taxPercent = taxPercent;
    }

    public String getInvoiceNo() { return invoiceNo; }
    public String getConsultationId() { return consultationId; }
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

    synchronized void restorePaymentState(double paidAmount, InvoiceStatus status,
            List<Payment> payments) {
        this.paidAmount = paidAmount;
        this.status = status;
        this.payments = new ArrayList<>(payments);
    }
}