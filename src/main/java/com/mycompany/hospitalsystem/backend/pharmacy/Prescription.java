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

        int total = 0;
        int dispensed = 0;

        for (PrescriptionItem item : items) {
            total += item.getQuantity();
            dispensed += item.getDispensedQuantity();
        }

        if (dispensed == 0) {
            status = PrescriptionStatus.PENDING;
        } else if (dispensed == total) {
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
}
