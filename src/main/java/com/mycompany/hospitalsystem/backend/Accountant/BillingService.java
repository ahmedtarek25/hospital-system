package com.mycompany.hospitalsystem.backend.Accountant;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;
import com.mycompany.hospitalsystem.backend.pharmacy.PrescriptionItem;

public class BillingService {
    private static final String FILE_NAME = "billing-data/invoices.dat";

    private List<Invoice> invoices;
    private int nextInvoiceNumber;
    private final Repository<ArrayList<Invoice>> repository;

    public BillingService() {
        this(createRepository());
    }

    public BillingService(Repository<ArrayList<Invoice>> repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository can't be null");
        }
        this.repository = repository;
        ArrayList<Invoice> savedInvoices = repository.getData();
        invoices = savedInvoices == null ? new ArrayList<>() : new ArrayList<>(savedInvoices);
        nextInvoiceNumber = findNextInvoiceNumber(invoices);
    }

    private static Repository<ArrayList<Invoice>> createRepository() {
        File file = new File(FILE_NAME);
        File folder = file.getParentFile();
        if (folder != null && !folder.exists() && !folder.mkdirs()) {
            throw new RuntimeException("Could not create billing data directory");
        }
        return new Repository<>(FILE_NAME);
    }

    private static int findNextInvoiceNumber(List<Invoice> invoices) {
        int nextNumber = 1;
        for (Invoice invoice : invoices) {
            String invoiceNo = invoice.getInvoiceNo();
            if (invoiceNo != null && invoiceNo.startsWith("INV-")) {
                try {
                    nextNumber = Math.max(nextNumber,
                            Integer.parseInt(invoiceNo.substring(4)) + 1);
                } catch (NumberFormatException e) {
                    throw new IllegalStateException("Invalid stored invoice number: " + invoiceNo, e);
                }
            }
        }
        return nextNumber;
    }

    public synchronized Invoice createInvoice(Consultation consultation) {
        return createInvoice(consultation,
                consultation == null ? null : consultation.getPrescription(),
                Collections.emptyList(), 0);
    }

    public synchronized Invoice createInvoice(Consultation consultation, Prescription prescription,
            List<InvoiceItem> additionalItems, double discountPercent) {
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation is required");
        }
        if (additionalItems == null) {
            throw new IllegalArgumentException("Additional invoice items cannot be null");
        }
        for (Invoice existing : invoices) {
            if (consultation.getConsultationId().equals(existing.getConsultationId())) {
                throw new IllegalStateException("This consultation already has an invoice");
            }
        }
        if (prescription != null
                && (!consultation.getPatient().getPatientId().equals(
                        prescription.getPatientId())
                || !consultation.getDoctor().getId().equals(prescription.getDoctorId()))) {
            throw new IllegalArgumentException(
                    "Prescription does not belong to this consultation");
        }

        String number = String.format("INV-%04d", nextInvoiceNumber);
        Invoice invoice = new Invoice(number, consultation.getPatient(),
                consultation.getConsultationId());
        invoice.addItem(new InvoiceItem("Consultation fee", 1,
                consultation.getConsultationFee()));
        if (prescription != null) {
            for (PrescriptionItem item : prescription.getItems()) {
                if (item.getDispensedQuantity() > 0) {
                    invoice.addItem(new InvoiceItem("Medication: "
                            + item.getMedication().getName(), item.getDispensedQuantity(),
                            item.getMedication().getUnitPrice()));
                }
            }
        }
        for (InvoiceItem item : additionalItems) {
            invoice.addItem(item);
        }
        invoice.setDiscountPercent(discountPercent);
        ArrayList<Invoice> updatedInvoices = new ArrayList<>(invoices);
        updatedInvoices.add(invoice);
        repository.writeData(updatedInvoices);
        invoices.add(invoice);
        nextInvoiceNumber++;
        return invoice;
    }

    public synchronized void recordPayment(Invoice invoice, double amount, Method method) {
        if (invoice == null || !invoices.contains(invoice)) {
            throw new IllegalArgumentException("Invoice was not created by this billing service");
        }
        double previousPaidAmount = invoice.getPaidAmount();
        InvoiceStatus previousStatus = invoice.getStatus();
        List<Payment> previousPayments = invoice.getPayments();
        invoice.pay(new Payment(amount, method));
        try {
            repository.writeData(new ArrayList<>(invoices));
        } catch (RuntimeException e) {
            invoice.restorePaymentState(previousPaidAmount, previousStatus, previousPayments);
            throw e;
        }
    }

    public synchronized List<Invoice> getInvoices() {
        return Collections.unmodifiableList(new ArrayList<>(invoices));
    }

    public synchronized List<Invoice> getInvoicesForPatient(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID is required");
        }

        ArrayList<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            if (invoice.getPatient().getPatientId().equalsIgnoreCase(patientId)) {
                result.add(invoice);
            }
        }
        return Collections.unmodifiableList(result);
    }
}