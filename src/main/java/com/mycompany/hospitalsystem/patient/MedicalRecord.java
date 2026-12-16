package com.mycompany.hospitalsystem.patient;

import com.mycompany.hospitalsystem.consultation.Consultation;

import java.io.Serializable;
import java.util.*;


public class MedicalRecord implements Serializable {

  private final Patient patient;
  private final ArrayList<Consultation> visits;

  public MedicalRecord(Patient patient){

    if(patient == null)
      throw new IllegalArgumentException("Patient can't be null");

    this.patient = patient;
    this.visits = new ArrayList<>();
  }

  public Patient getPatient() {
    return patient;
  }

  public List<Consultation> getVisits() {
    return Collections.unmodifiableList(visits);
  }

  public void addConsultation(Consultation consultation) {

    if (consultation == null)
        throw new IllegalArgumentException("Consultation can't be null");

    if (visits.contains(consultation))
        throw new IllegalArgumentException("Consultation already exists");

    visits.add(consultation);
}
  

  
}
