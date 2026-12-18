import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BillingService {
    private List<Invoice> invoices;
    private int nextInvoiceNumber;

    public BillingService() {
        invoices = new ArrayList<>();
        nextInvoiceNumber = 1;
    }

    public synchronized Invoice createInvoice(Consultation consultation) {
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation is required");
        }

        String number = String.format("INV-%04d", nextInvoiceNumber++);
        Invoice invoice = new Invoice(number, consultation.getPatient());
        invoice.addItem(new InvoiceItem("Consultation fee", 1,
                consultation.getConsultationFee()));
        invoices.add(invoice);
        return invoice;
    }

    public synchronized void recordPayment(Invoice invoice, double amount, Method method) {
        if (invoice == null || !invoices.contains(invoice)) {
            throw new IllegalArgumentException("Invoice was not created by this billing service");
        }
        invoice.pay(new Payment(amount, method));
    }

    public synchronized List<Invoice> getInvoices() {
        return Collections.unmodifiableList(new ArrayList<>(invoices));
    }
}