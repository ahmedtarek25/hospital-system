package com.mycompany.hospitalsystem.pharmacy;

import java.io.Serializable;

public class PrescriptionItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private Medication medication;
    private String dosage;
    private String frequency;
    private int durationDays;
    private String instructions;
    private int quantity;
    private int dispensedQuantity;

    public PrescriptionItem(Medication medication, String dosage, String frequency,
            int durationDays, String instructions, int quantity) {
        this.medication = medication;
        this.dosage = dosage;
        this.frequency = frequency;
        this.durationDays = durationDays;
        this.instructions = instructions;
        this.quantity = quantity;
    }

    public Medication getMedication() { return medication; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public int getQuantity() { return quantity; }
    public int getDispensedQuantity() { return dispensedQuantity; }
}
