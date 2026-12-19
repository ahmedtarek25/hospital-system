package com.mycompany.hospitalsystem.pharmacy;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

// Kept under its former package so serialized pharmacy files can be migrated.
public final class PharmacyService {

    private PharmacyService() {
    }

    public static final class SaveData implements Serializable {
        private static final long serialVersionUID = 1L;
        private Map<String, Medication> medications;
        private Map<String, Prescription> prescriptions;

        public SaveData(Map<String, Medication> medications,
                Map<String, Prescription> prescriptions) {
            this.medications = new LinkedHashMap<>(medications);
            this.prescriptions = new LinkedHashMap<>(prescriptions);
        }

        public Map<String, Medication> getMedications() {
            return medications;
        }

        public Map<String, Prescription> getPrescriptions() {
            return prescriptions;
        }
    }
}
