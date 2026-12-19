package com.mycompany.hospitalsystem.backend.pharmacy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.mycompany.hospitalsystem.backend.fileManagement.Repository;

class PharmacyServiceTest {

    @TempDir
    Path tempDir;

    private PharmacyService service;
    private Medication medication;

    @BeforeEach
    void setUp() {
        service = new PharmacyService(new Repository<PharmacyService.SaveData>(
                tempDir.resolve("pharmacy.dat").toString()));
        medication = new Medication("MED-1", "Example medication", 2, 1, 4.50);
        service.addMedication(medication);
    }

    @Test
    void partiallyDispensesAvailableStockAndCompletesAfterRestocking() {
        Prescription prescription = prescription("RX-1", 5);
        service.addPrescription(prescription);

        DispenseResult partial = service.dispense("RX-1");

        assertEquals(PrescriptionStatus.PARTIALLY_DISPENSED, partial.getStatus());
        assertEquals(2, prescription.getItems().get(0).getDispensedQuantity());
        assertEquals(0, medication.getStock());

        service.addStock(medication.getId(), 3);
        DispenseResult complete = service.dispense("RX-1");

        assertEquals(PrescriptionStatus.DISPENSED, complete.getStatus());
        assertEquals(5, prescription.getItems().get(0).getDispensedQuantity());
        assertEquals(0, medication.getStock());
    }

    @Test
    void rejectsInvalidPrescriptionQuantities() {
        assertThrows(IllegalArgumentException.class,
                () -> new PrescriptionItem(medication, "1 tablet", "daily",
                        5, "", 0));
    }

    @Test
    void concurrentDispensingCannotFulfillTheSameStockTwice() throws Exception {
        Medication stockedMedication = new Medication("MED-2", "Concurrent medication",
                5, 1, 2.00);
        service.addMedication(stockedMedication);
        Prescription prescription = new Prescription("RX-2", "P-1", "D-1");
        prescription.addItem(new PrescriptionItem(stockedMedication,
                "1 tablet", "daily", 5, "", 5));
        service.addPrescription(prescription);

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() -> attemptDispense(start));
            Future<Boolean> second = executor.submit(() -> attemptDispense(start));

            start.countDown();

            int successfulDispenses = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulDispenses);
            assertEquals(0, stockedMedication.getStock());
            assertEquals(5, prescription.getItems().get(0).getDispensedQuantity());
        } finally {
            executor.shutdownNow();
        }
    }

    private Prescription prescription(String id, int quantity) {
        Prescription prescription = new Prescription(id, "P-1", "D-1");
        prescription.addItem(new PrescriptionItem(medication,
                "1 tablet", "daily", 5, "Take with water", quantity));
        return prescription;
    }

    private boolean attemptDispense(CountDownLatch start) throws Exception {
        start.await();
        try {
            service.dispense("RX-2");
            return true;
        } catch (IllegalStateException alreadyDispensed) {
            return false;
        }
    }
}
