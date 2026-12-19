package com.mycompany.hospitalsystem.backend.consultation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.patient.Patient;

public class ConsultationService {

    private final Repository<ArrayList<Patient>> patientRepository;
    private final ArrayList<Patient> patients;

    public ConsultationService(Repository<ArrayList<Patient>> patientRepository) {
        if (patientRepository == null) {
            throw new IllegalArgumentException("Patient repository can't be null");
        }

        this.patientRepository = patientRepository;
        ArrayList<Patient> savedPatients = patientRepository.getData();
        if (savedPatients == null) {
            savedPatients = new ArrayList<>();
            patientRepository.writeData(savedPatients);
        }
        patients = savedPatients;
    }

    public synchronized Consultation createConsultation(Patient patient, Doctor doctor,
            String symptoms, VitalSigns vitalSigns) {
        if (patient == null || doctor == null) {
            throw new IllegalArgumentException("Patient and doctor are required");
        }
        if (!doctor.isActive()) {
            throw new IllegalStateException("Doctor is inactive");
        }

        Patient registeredPatient = findPatient(patient.getPatientId());
        if (registeredPatient == null) {
            throw new IllegalArgumentException("Patient is not registered");
        }
        if (!registeredPatient.isActive()) {
            throw new IllegalStateException("Patient is inactive");
        }

        Consultation consultation = new Consultation(symptoms, vitalSigns, doctor,
                registeredPatient, doctor.getConsultationFee());
        registeredPatient.getMedicalRecord().addConsultation(consultation);
        try {
            patientRepository.writeData(patients);
        } catch (RuntimeException e) {
            registeredPatient.getMedicalRecord().removeConsultation(consultation);
            throw e;
        }
        return consultation;
    }

    public synchronized List<Consultation> getPatientConsultations(String patientId) {
        Patient patient = requirePatient(patientId);
        return Collections.unmodifiableList(
                new ArrayList<>(patient.getMedicalRecord().getVisits()));
    }

    public synchronized void saveConsultation(Consultation consultation) {
        requireRecordedConsultation(consultation);
        patientRepository.writeData(patients);
    }

    public synchronized void completeConsultation(Consultation consultation) {
        requireRecordedConsultation(consultation);
        consultation.complete();
        patientRepository.writeData(patients);
    }

    private Patient requirePatient(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID is required");
        }
        Patient patient = findPatient(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient is not registered");
        }
        return patient;
    }

    private Patient findPatient(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            return null;
        }
        for (Patient patient : patients) {
            if (patient.getPatientId().equalsIgnoreCase(patientId)) {
                return patient;
            }
        }
        return null;
    }

    private void requireRecordedConsultation(Consultation consultation) {
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation is required");
        }

        Patient patient = findPatient(consultation.getPatient().getPatientId());
        if (patient == null) {
            throw new IllegalArgumentException("Consultation patient is not registered");
        }
        for (Consultation recorded : patient.getMedicalRecord().getVisits()) {
            if (recorded == consultation) {
                return;
            }
        }
        throw new IllegalArgumentException("Consultation is not in the patient's medical record");
    }
}
