package com.mycompany.hospitalsystem.backend.consultation;

import java.io.Serializable;
import java.util.UUID;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;

public class Consultation implements Serializable{

  private String consultationId;
  private String symptoms;
  private VitalSigns vitalSigns;
  private String diagnosis;
  private String notes;
  private Prescription prescription;
  private Doctor doctor;
  private boolean completed;
  private Patient patient;
  private double consultationFee;

  public Consultation(String symptoms, VitalSigns vitalSigns, Doctor doctor, Patient patient, double consultationFee) {

    if(symptoms == null || symptoms.isBlank()){
      throw new IllegalArgumentException("Symptoms cannot be empty");
    }
    if(vitalSigns == null){
      throw new IllegalArgumentException("Vital signs cannot be null");
    }
    if(doctor == null){
      throw new IllegalArgumentException("Doctor cannot be null");
    }
    if(patient == null){
      throw new IllegalArgumentException("Patient cannot be null");
    }
    if(consultationFee == 0){
      throw new IllegalArgumentException("Fee cannot be null");
    }

    this.consultationId = "C-" + UUID.randomUUID();
    this.symptoms = symptoms.trim();
    this.vitalSigns = vitalSigns;
    this.doctor = doctor;
    this.consultationFee = consultationFee;
    this.patient = patient;
    this.diagnosis = "";
    this.notes = "";
    this.prescription = null;
    completed = false;
    
  }
   
  public void setDiagnosis(String diagnosis){
    if(diagnosis == null || diagnosis.isBlank()){
      throw new IllegalArgumentException("Diagnosis cannot be empty");
    }
    this.diagnosis = diagnosis.trim();
  }

  public void setNotes(String notes){
    if(notes == null){
      throw new IllegalArgumentException("Notes cannot be null");
    }
    this.notes = notes.trim();
  }

  public void setPrescription(Prescription prescription){
    this.prescription = prescription;
  }

  public String getConsultationId() {
    return consultationId;
  }

  public double getConsultationFee() {
    return consultationFee;
  }

  public Patient getPatient() {
    return patient;
  }

  public String getSymptoms() {
    return symptoms;
  }

  public VitalSigns getVitalSigns() {
    return vitalSigns;
  }

  public String getDiagnosis() {
    return diagnosis;
  }

  public String getNotes() {
    return notes;
  }

  public Prescription getPrescription() {
    return prescription;
  }

  public Doctor getDoctor() {
    return doctor;
  }

  public boolean isCompleted(){
    return completed;
  }

  public void complete() {

    if (completed)
        throw new IllegalStateException("Consultation is already completed");

    if (diagnosis.isBlank())
        throw new IllegalStateException("Add a diagnosis before completing");

    completed = true;
}

  
 


  
}
