package com.mycompany.hospitalsystem.backend.pharmacy;
import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mycompany.hospitalsystem.backend.fileManagement.Repository;

public class PharmacyService {
    private static final String FILE_NAME = "pharmacy-data/pharmacy.dat";

    private LinkedHashMap<String, Medication> medications;
    private LinkedHashMap<String, Prescription> prescriptions;
    private Repository<SaveData> repository;

    public PharmacyService() {
        File file = new File(FILE_NAME);
        File folder = file.getParentFile();
        if (folder != null && !folder.exists() && !folder.mkdirs()) {
            throw new RuntimeException("Could not create pharmacy data directory");
        }
        this.repository = new Repository<>(FILE_NAME);
        initialize();
    }

    public PharmacyService(Repository<SaveData> repository) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository can't be null");
        }
        this.repository = repository;
        initialize();
    }

    private void initialize() {
        medications = new LinkedHashMap<>();
        prescriptions = new LinkedHashMap<>();

        SaveData saved = repository.getData();
        if (saved != null) {
            medications.putAll(saved.medications);
            prescriptions.putAll(saved.prescriptions);
        }
    }

    public synchronized void addMedication(Medication medication) {
        if (medication == null || medications.containsKey(medication.getId())) {
            throw new IllegalArgumentException("Medication is empty or ID already exists");
        }
        medications.put(medication.getId(), medication);
        save();
    }

    public synchronized void addStock(String medicationId, int quantity) {
        Medication medication = medications.get(medicationId);
        if (medication == null) {
            throw new IllegalArgumentException("Medication not found");
        }
        medication.addStock(quantity);
        save();
    }

    public synchronized void addPrescription(Prescription prescription) {
        if (prescription == null || prescriptions.containsKey(prescription.getId())) {
            throw new IllegalArgumentException("Prescription is empty or ID already exists");
        }
        if (prescription.getItems().isEmpty()) {
            throw new IllegalArgumentException("Add at least one medication");
        }

        for (PrescriptionItem item : prescription.getItems()) {
            Medication savedMedication = medications.get(item.getMedication().getId());
            if (savedMedication == null) {
                throw new IllegalArgumentException("Medication is not in pharmacy inventory");
            }
        }

        prescriptions.put(prescription.getId(), prescription);
        save();
    }

    public synchronized DispenseResult dispense(String prescriptionId) {
        Prescription prescription = prescriptions.get(prescriptionId);

        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found");
        }
        if (prescription.getStatus() == PrescriptionStatus.REJECTED) {
            throw new IllegalStateException("This prescription was rejected");
        }

        ArrayList<String> details = new ArrayList<>();

        for (PrescriptionItem item : prescription.getItems()) {
            int before = item.getDispensedQuantity();
            int amount = item.dispenseAvailable();
            int remaining = item.getRemainingQuantity();

            if (amount > 0) {
                details.add(item.getMedication().getName() + ": dispensed " + amount);
            } else {
                details.add(item.getMedication().getName() + ": no stock available");
            }

            if (remaining > 0 && amount > 0) {
                details.add(item.getMedication().getName() + ": still needs " + remaining);
            }
        }

        prescription.updateStatus();
        save();

        return new DispenseResult(prescription.getId(), prescription.getStatus(), details);
    }

    public synchronized void rejectPrescription(String prescriptionId) {
        Prescription prescription = prescriptions.get(prescriptionId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found");
        }
        prescription.reject();
        save();
    }

    public synchronized List<Medication> getMedications() {
        return new ArrayList<>(medications.values());
    }

    public synchronized List<Prescription> getPrescriptions() {
        return new ArrayList<>(prescriptions.values());
    }

    public synchronized List<Prescription> getPendingPrescriptions() {
        ArrayList<Prescription> result = new ArrayList<>();
        for (Prescription prescription : prescriptions.values()) {
            if (prescription.getStatus() == PrescriptionStatus.PENDING
                    || prescription.getStatus() == PrescriptionStatus.PARTIALLY_DISPENSED) {
                result.add(prescription);
            }
        }
        return result;
    }

    private void save() {
        repository.writeData(getSaveData());
    }

    synchronized SaveData getSaveData() {
        return new SaveData(medications, prescriptions);
    }

    static class SaveData implements Serializable {
        private static final long serialVersionUID = 1L;
        private Map<String, Medication> medications;
        private Map<String, Prescription> prescriptions;

        SaveData(Map<String, Medication> medications, Map<String, Prescription> prescriptions) {
            this.medications = new LinkedHashMap<>(medications);
            this.prescriptions = new LinkedHashMap<>(prescriptions);
        }
    }
}
