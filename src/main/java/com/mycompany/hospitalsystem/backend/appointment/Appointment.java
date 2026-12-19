package com.mycompany.hospitalsystem.backend.appointment;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.patient.Patient;


public class Appointment implements Serializable{

  private String appointmentId;
  private LocalDateTime slot;
  private AppointmentState state;
  private Patient patient;
  private Doctor doctor;

  public Appointment(Doctor doctor,Patient patient, LocalDateTime slot) {
    if(patient == null){
      throw new IllegalArgumentException("Patient cannot be null");
    }

    if(doctor == null){
      throw new IllegalArgumentException("Doctor cannot be null");
    }

    if(slot == null){
      throw new IllegalArgumentException("Appointment slot cannot be null");
    }
    this.appointmentId = "A-" + UUID.randomUUID();
    state = new BookedState();
    this.patient = patient;
    this.doctor = doctor;
    this.slot = slot;
  }

  public String getAppointmentId() {
    return appointmentId;
  }

  public LocalDateTime getSlot() {
    return slot;
  }

  public AppointmentState getState() {
    return state;
  }

  public Patient getPatient() {
    return patient;
  }

  public Doctor getDoctor() {
    return doctor;
  }

  void setState(AppointmentState state){
    if(state == null)
      throw new IllegalArgumentException("State cannot be null");
    this.state=state;
  }

  public void checkIn() {
    state.checkIn(this);
  }

  public void start() {
    state.start(this);
  }

  public void complete() {
    state.complete(this);
  }

  public void cancel() {
    state.cancel(this);
  }

  public void markNoShow() {
    state.markNoShow(this);
  }

  void updateSlot(LocalDateTime slot) {
    if (slot == null)
      throw new IllegalArgumentException("Appointment time can't be null");
    this.slot = slot;
    }


  
}
