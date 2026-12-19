package com.mycompany.hospitalsystem.backend.pharmacy;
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
        if (medication == null || dosage == null || dosage.trim().isEmpty()
                || frequency == null || frequency.trim().isEmpty()
                || durationDays <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Invalid prescription item");
        }

        this.medication = medication;
        this.dosage = dosage.trim();
        this.frequency = frequency.trim();
        this.durationDays = durationDays;
        this.instructions = instructions == null ? "" : instructions.trim();
        this.quantity = quantity;
        this.dispensedQuantity = 0;
    }

    public Medication getMedication() { return medication; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public int getDurationDays() { return durationDays; }
    public String getInstructions() { return instructions; }
    public int getQuantity() { return quantity; }
    public synchronized int getDispensedQuantity() { return dispensedQuantity; }
    public synchronized int getRemainingQuantity() { return quantity - dispensedQuantity; }

    void useInventoryMedication(Medication medication) {
        if (medication == null || !this.medication.getId().equals(medication.getId())) {
            throw new IllegalArgumentException("Prescription medication does not match inventory");
        }
        this.medication = medication;
    }

    synchronized void restoreDispensedQuantity(int quantity) {
        if (quantity < 0 || quantity > this.quantity) {
            throw new IllegalArgumentException("Invalid dispensed quantity");
        }
        dispensedQuantity = quantity;
    }

    public synchronized int dispenseAvailable() {
        int remaining = quantity - dispensedQuantity;
        int amount = Math.min(remaining, medication.getStock());

        if (amount > 0 && medication.reserve(amount)) {
            dispensedQuantity += amount;
            return amount;
        }
        return 0;
    }
}
