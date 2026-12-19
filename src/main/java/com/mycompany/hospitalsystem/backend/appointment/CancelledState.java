package com.mycompany.hospitalsystem.backend.appointment;

public class CancelledState implements AppointmentState{

  @Override
  public void checkIn(Appointment appointment){
    throw new IllegalStateException("Appointment is cancelled");
  }

  @Override
  public void start(Appointment appointment){
    throw new IllegalStateException("Cannot start a cancelled appointment");
  }

  @Override
  public void complete(Appointment appointment){
    throw new IllegalStateException("Cannot complete a cancelled appointment");
  }

  @Override
  public void cancel(Appointment appointment){
    throw new IllegalStateException("Appointment is already cancelled");

  }

  @Override
  public void markNoShow(Appointment appointment){
    throw new IllegalStateException("Appointment is already cancelled");
  }
  
}
