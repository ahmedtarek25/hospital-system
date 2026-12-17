package com.mycompany.hospitalsystem.consultation;

import com.mycompany.hospitalsystem.doctor.Doctor;
import com.mycompany.hospitalsystem.pharmacy.Prescription;

import java.io.Serializable;
import java.util.UUID;

public class Consultation implements Serializable{

  private String consultationId;
  private String symptoms;
  private VitalSigns vitalSigns;
  private String diagnosis;
  private String notes;
  private Prescription prescription;
  private Doctor doctor;
  private boolean completed;

  public Consultation(String symptoms, VitalSigns vitalSigns, Doctor doctor) {

    if(symptoms == null || symptoms.isBlank()){
      throw new IllegalArgumentException("Symptoms cannot be empty");
    }
    if(vitalSigns == null){
      throw new IllegalArgumentException("Vital signs cannot be null");
    }
    if(doctor == null){
      throw new IllegalArgumentException("Doctor cannot be null");
    }

    this.consultationId = "C-" + UUID.randomUUID();
    this.symptoms = symptoms.trim();
    this.vitalSigns = vitalSigns;
    this.doctor = doctor;
    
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
