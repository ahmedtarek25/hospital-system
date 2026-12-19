package com.mycompany.hospitalsystem.backend.pharmacy;
import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;

public class PharmacyService {
    private static final String FILE_NAME = "pharmacy-data/pharmacy.dat";

    private LinkedHashMap<String, Medication> medications;
    private LinkedHashMap<String, Prescription> prescriptions;
    private Repository<SaveData> repository;

    public PharmacyService() {
        File file = new File(FILE_NAME);
        File folder = file.getParentFile();
        if (folder != null && !folder.exists() && !folder.mkdirs()) {
            throw new IllegalStateException("Could not create pharmacy data directory");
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

        Object savedData = repository.getData();
        if (savedData instanceof SaveData) {
            SaveData saved = (SaveData) savedData;
            medications.putAll(saved.medications);
            prescriptions.putAll(saved.prescriptions);
        } else if (savedData instanceof com.mycompany.hospitalsystem.pharmacy.PharmacyService.SaveData) {
            migrateLegacyData((com.mycompany.hospitalsystem.pharmacy.PharmacyService.SaveData)
                    savedData);
            save();
        } else if (savedData != null) {
            throw new RepositoryException("Unsupported pharmacy data format", null);
        }
    }

    private void migrateLegacyData(
            com.mycompany.hospitalsystem.pharmacy.PharmacyService.SaveData saved) {
        for (Map.Entry<String, com.mycompany.hospitalsystem.pharmacy.Medication> entry
                : saved.getMedications().entrySet()) {
            com.mycompany.hospitalsystem.pharmacy.Medication oldMedication = entry.getValue();
            medications.put(entry.getKey(), new Medication(oldMedication.getId(),
                    oldMedication.getName(), oldMedication.getStock(),
                    oldMedication.getReorderLevel(), oldMedication.getUnitPrice()));
        }

        for (com.mycompany.hospitalsystem.pharmacy.Prescription oldPrescription
                : saved.getPrescriptions().values()) {
            Prescription prescription = new Prescription(oldPrescription.getId(),
                    oldPrescription.getPatientId(), oldPrescription.getDoctorId());
            for (com.mycompany.hospitalsystem.pharmacy.PrescriptionItem oldItem
                    : oldPrescription.getItems()) {
                com.mycompany.hospitalsystem.pharmacy.Medication oldMedication =
                        oldItem.getMedication();
                Medication medication = medications.get(oldMedication.getId());
                if (medication == null) {
                    throw new RepositoryException("Prescription refers to missing medication "
                            + oldMedication.getId(), null);
                }
                PrescriptionItem item = new PrescriptionItem(medication, oldItem.getDosage(),
                        oldItem.getFrequency(), oldItem.getDurationDays(),
                        oldItem.getInstructions(), oldItem.getQuantity());
                item.restoreDispensedQuantity(oldItem.getDispensedQuantity());
                prescription.addItem(item);
            }
            prescription.updateStatus();
            if (oldPrescription.getStatus() != null) {
                prescription.restoreStatus(PrescriptionStatus.valueOf(
                        oldPrescription.getStatus().name()));
            }
            prescriptions.put(prescription.getId(), prescription);
        }
    }

    public synchronized void addMedication(Medication medication) {
        if (medication == null || medications.containsKey(medication.getId())) {
            throw new IllegalArgumentException("Medication is empty or ID already exists");
        }
        medications.put(medication.getId(), medication);
        try {
            save();
        } catch (RuntimeException e) {
            medications.remove(medication.getId());
            throw e;
        }
    }

    public synchronized void addStock(String medicationId, int quantity) {
        Medication medication = medications.get(medicationId);
        if (medication == null) {
            throw new IllegalArgumentException("Medication not found");
        }
        int previousStock = medication.getStock();
        medication.addStock(quantity);
        try {
            save();
        } catch (RuntimeException e) {
            medication.restoreStock(previousStock);
            throw e;
        }
    }

    public synchronized void addPrescription(Prescription prescription) {
        if (prescription == null || prescriptions.containsKey(prescription.getId())) {
            throw new IllegalArgumentException("Prescription is empty or ID already exists");
        }
        if (prescription.getItems().isEmpty()) {
            throw new IllegalArgumentException("Add at least one medication");
        }

        for (PrescriptionItem item : prescription.getItems()) {
            if (item == null) {
                throw new IllegalArgumentException("Prescription item cannot be empty");
            }
            Medication savedMedication = medications.get(item.getMedication().getId());
            if (savedMedication == null) {
                throw new IllegalArgumentException("Medication is not in pharmacy inventory");
            }
            item.useInventoryMedication(savedMedication);
        }

        prescriptions.put(prescription.getId(), prescription);
        try {
            save();
        } catch (RuntimeException e) {
            prescriptions.remove(prescription.getId());
            throw e;
        }
    }

    public synchronized void removePrescription(String prescriptionId) {
        Prescription prescription = prescriptions.get(prescriptionId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found");
        }
        if (prescription.getStatus() != PrescriptionStatus.PENDING) {
            throw new IllegalStateException("Only pending prescriptions can be removed");
        }

        prescriptions.remove(prescriptionId);
        try {
            save();
        } catch (RuntimeException e) {
            prescriptions.put(prescriptionId, prescription);
            throw e;
        }
    }

    public synchronized DispenseResult dispense(String prescriptionId) {
        Prescription prescription = prescriptions.get(prescriptionId);

        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found");
        }
        if (prescription.getStatus() == PrescriptionStatus.REJECTED) {
            throw new IllegalStateException("This prescription was rejected");
        }
        if (prescription.getStatus() != PrescriptionStatus.PENDING
                && prescription.getStatus() != PrescriptionStatus.PARTIALLY_DISPENSED) {
            throw new IllegalStateException("This prescription has already been dispensed");
        }

        ArrayList<String> details = new ArrayList<>();
        Map<Medication, Integer> previousStocks = new LinkedHashMap<>();
        Map<PrescriptionItem, Integer> previousDispensed = new LinkedHashMap<>();
        for (PrescriptionItem item : prescription.getItems()) {
            previousStocks.put(item.getMedication(), item.getMedication().getStock());
            previousDispensed.put(item, item.getDispensedQuantity());
        }

        try {
            for (PrescriptionItem item : prescription.getItems()) {
                int amount = item.dispenseAvailable();
                int remaining = item.getRemainingQuantity();
                if (amount == 0) {
                    details.add(item.getMedication().getName() + ": no stock available");
                } else {
                    details.add(item.getMedication().getName() + ": dispensed " + amount
                            + ", still needs " + remaining);
                }
            }
            prescription.updateStatus();
            save();
        } catch (RuntimeException e) {
            for (Map.Entry<Medication, Integer> entry : previousStocks.entrySet()) {
                entry.getKey().restoreStock(entry.getValue());
            }
            for (Map.Entry<PrescriptionItem, Integer> entry : previousDispensed.entrySet()) {
                entry.getKey().restoreDispensedQuantity(entry.getValue());
            }
            prescription.updateStatus();
            throw e;
        }

        return new DispenseResult(prescription.getId(), prescription.getStatus(), details);
    }

    public synchronized void rejectPrescription(String prescriptionId) {
        Prescription prescription = prescriptions.get(prescriptionId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found");
        }
        if (prescription.getStatus() != PrescriptionStatus.PENDING
                && prescription.getStatus() != PrescriptionStatus.PARTIALLY_DISPENSED) {
            throw new IllegalStateException("Only pending prescriptions can be rejected");
        }
        PrescriptionStatus previousStatus = prescription.getStatus();
        prescription.reject();
        try {
            save();
        } catch (RuntimeException e) {
            prescription.restoreStatus(previousStatus);
            throw e;
        }
    }

    public synchronized List<Medication> getMedications() {
        return new ArrayList<>(medications.values());
    }

    public synchronized List<Prescription> getPrescriptions() {
        return new ArrayList<>(prescriptions.values());
    }

    public synchronized Prescription getPrescriptionById(String prescriptionId) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            throw new IllegalArgumentException("Prescription ID is required");
        }
        return prescriptions.get(prescriptionId);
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
