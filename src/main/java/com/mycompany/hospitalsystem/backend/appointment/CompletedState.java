package com.mycompany.hospitalsystem.backend.appointment;

public class CompletedState implements AppointmentState{

  @Override
  public void checkIn(Appointment appointment){
    throw new IllegalStateException("Appointment is already completed");
  }

  @Override
  public void start(Appointment appointment){
     throw new IllegalStateException("Appointment is already completed");
  }

  @Override
  public void complete(Appointment appointment){
     throw new IllegalStateException("Appointment is already completed");
  }

  @Override
  public void cancel(Appointment appointment){
     throw new IllegalStateException("Cannot cancel a completed appointment");

  }

  @Override
  public void markNoShow(Appointment appointment){
    throw new IllegalStateException("Appointment is already completed");
  }
  
}
