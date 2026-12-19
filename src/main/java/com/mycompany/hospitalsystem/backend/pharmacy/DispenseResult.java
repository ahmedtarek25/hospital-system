package com.mycompany.hospitalsystem.backend.pharmacy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DispenseResult {
    private String prescriptionId;
    private PrescriptionStatus status;
    private ArrayList<String> details;

    public DispenseResult(String prescriptionId, PrescriptionStatus status, ArrayList<String> details) {
        this.prescriptionId = prescriptionId;
        this.status = status;
        this.details = details;
    }

    public String getPrescriptionId() { return prescriptionId; }
    public PrescriptionStatus getStatus() { return status; }
    public List<String> getDetails() {
        return Collections.unmodifiableList(details);
    }
}
