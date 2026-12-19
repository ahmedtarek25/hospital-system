package com.mycompany.hospitalsystem.backend.Accountant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.consultation.VitalSigns;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.patient.Patient;

class BillingServiceTest {

    @TempDir
    Path tempDir;

    private BillingService service;
    private Consultation consultation;

    @BeforeEach
    void setUp() {
        service = new BillingService(new Repository<ArrayList<Invoice>>(
                tempDir.resolve("invoices.dat").toString()));
        Patient patient = new Patient("Patient One", "555-0100", "1 Hospital Way",
                LocalDate.of(1990, 1, 1), "555-0101");
        Doctor doctor = new Doctor("doctor1", "password", "Dr One", "Cardiology", 100,
                new Department("Cardiology"));
        consultation = new Consultation("Routine checkup",
                new VitalSigns(36.8, 72, "120/80", 98, 70), doctor, patient, 100);
    }

    @Test
    void recordsPartialAndFullPaymentsAndUpdatesInvoiceStatus() {
        Invoice invoice = service.createInvoice(consultation);

        service.recordPayment(invoice, 40, Method.CASH);
        assertEquals(InvoiceStatus.PARTIALLY_PAID, invoice.getStatus());
        assertEquals(60, invoice.remaining(), 0.001);

        service.recordPayment(invoice, 60, Method.CARD);
        assertEquals(InvoiceStatus.PAID, invoice.getStatus());
        assertEquals(0, invoice.remaining(), 0.001);
        assertEquals(2, invoice.getPayments().size());
    }

    @Test
    void rejectsPaymentsAboveTheBalanceWithoutChangingInvoice() {
        Invoice invoice = service.createInvoice(consultation);

        assertThrows(IllegalArgumentException.class,
                () -> service.recordPayment(invoice, 100.01, Method.CASH));

        assertEquals(InvoiceStatus.UNPAID, invoice.getStatus());
        assertEquals(0, invoice.getPaidAmount(), 0.001);
        assertEquals(100, invoice.remaining(), 0.001);
    }

    @Test
    void concurrentPaymentsCannotOverpayAnInvoice() throws Exception {
        Invoice invoice = service.createInvoice(consultation);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> attemptPayment(start, invoice));
            Future<Boolean> second = executor.submit(() -> attemptPayment(start, invoice));

            start.countDown();

            int successfulPayments = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulPayments);
            assertEquals(60, invoice.getPaidAmount(), 0.001);
            assertEquals(40, invoice.remaining(), 0.001);
            assertEquals(1, invoice.getPayments().size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean attemptPayment(CountDownLatch start, Invoice invoice) throws Exception {
        start.await();
        try {
            service.recordPayment(invoice, 60, Method.CASH);
            return true;
        } catch (IllegalArgumentException overpayment) {
            return false;
        }
    }
}
