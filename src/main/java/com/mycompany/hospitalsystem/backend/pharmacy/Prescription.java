package com.mycompany.hospitalsystem.backend.pharmacy;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Prescription implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String patientId;
    private String doctorId;
    private ArrayList<PrescriptionItem> items;
    private PrescriptionStatus status;

    public Prescription(String id, String patientId, String doctorId) {
        if (id == null || id.trim().isEmpty()
                || patientId == null || patientId.trim().isEmpty()
                || doctorId == null || doctorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Prescription information is required");
        }

        this.id = id.trim();
        this.patientId = patientId.trim();
        this.doctorId = doctorId.trim();
        this.items = new ArrayList<>();
        this.status = PrescriptionStatus.PENDING;
    }

    public synchronized void addItem(PrescriptionItem item) {
        if (status != PrescriptionStatus.PENDING) {
            throw new IllegalStateException("Only pending prescriptions can be changed");
        }
        if (item == null) {
            throw new IllegalArgumentException("Prescription item cannot be empty");
        }
        items.add(item);
    }

    public synchronized boolean removeItem(int index) {
        if (status != PrescriptionStatus.PENDING || index < 0 || index >= items.size()) {
            return false;
        }
        items.remove(index);
        return true;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }

    public synchronized List<PrescriptionItem> getItems() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    public synchronized PrescriptionStatus getStatus() { return status; }

    public synchronized void updateStatus() {
        if (status == PrescriptionStatus.REJECTED) {
            return;
        }

        if (items.isEmpty()) {
            status = PrescriptionStatus.PENDING;
            return;
        }

        boolean anyDispensed = false;
        boolean fullyDispensed = true;

        for (PrescriptionItem item : items) {
            int itemDispensed = item.getDispensedQuantity();
            anyDispensed |= itemDispensed > 0;
            fullyDispensed &= itemDispensed == item.getQuantity();
        }

        if (!anyDispensed) {
            status = PrescriptionStatus.PENDING;
        } else if (fullyDispensed) {
            status = PrescriptionStatus.DISPENSED;
        } else {
            status = PrescriptionStatus.PARTIALLY_DISPENSED;
        }
    }

    public synchronized void reject() {
        if (status == PrescriptionStatus.DISPENSED) {
            throw new IllegalStateException("A dispensed prescription cannot be rejected");
        }
        status = PrescriptionStatus.REJECTED;
    }

    synchronized void restoreStatus(PrescriptionStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Invalid restorable prescription status");
        }
        this.status = status;
    }
}
