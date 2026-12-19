package com.mycompany.hospitalsystem.backend.patient;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.consultation.Consultation;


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

    if (consultation.getPatient() == null
              || !patient.getPatientId().equals(consultation.getPatient().getPatientId()))
        throw new IllegalArgumentException("Consultation belongs to a different patient");

    for (Consultation visit : visits) {
        if (visit.getConsultationId().equals(consultation.getConsultationId()))
        throw new IllegalArgumentException("Consultation already exists");
    }

    visits.add(consultation);
}

  public boolean removeConsultation(Consultation consultation) {
    if (consultation == null)
        throw new IllegalArgumentException("Consultation can't be null");

    return visits.remove(consultation);
  }
  

  
}
