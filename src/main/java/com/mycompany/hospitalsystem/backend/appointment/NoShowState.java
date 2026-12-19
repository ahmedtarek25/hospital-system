package com.mycompany.hospitalsystem.backend.appointment;

public class NoShowState implements AppointmentState {

  @Override
  public void checkIn(Appointment appointment){
    throw new IllegalStateException("Appointment is already marked as no-show");
  }
  
  @Override
  public void start(Appointment appointment){
    throw new IllegalStateException("Cannot start a no-show appointment");
  }
  
  @Override
  public void complete(Appointment appointment){
    throw new IllegalStateException("Cannot complete a no-show appointment");
  }
  
  @Override
  public void cancel(Appointment appointment){
    throw new IllegalStateException("Appointment is already marked as no-show");
  }
  
  @Override
  public void markNoShow(Appointment appointment){
    throw new IllegalStateException("Appointment is already marked as no-show");
  
}
}
