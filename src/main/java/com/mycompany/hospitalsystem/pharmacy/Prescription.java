package com.mycompany.hospitalsystem.pharmacy;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Prescription implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String patientId;
    private String doctorId;
    private ArrayList<PrescriptionItem> items;
    private PrescriptionStatus status;

    public Prescription(String id, String patientId, String doctorId) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.items = new ArrayList<>();
        this.status = PrescriptionStatus.PENDING;
    }

    public void addItem(PrescriptionItem item) {
        items.add(item);
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public List<PrescriptionItem> getItems() { return items; }
    public PrescriptionStatus getStatus() { return status; }
}
