package com.mycompany.hospitalsystem.backend.appointment;

public class InProgressState implements AppointmentState{

  @Override
  public void checkIn(Appointment appointment){
    throw new IllegalStateException("Patient is already checked in");
  }

  @Override
  public void start(Appointment appointment){
     throw new IllegalStateException("Consultation is already in progress");
  }

  @Override
  public void complete(Appointment appointment){
    appointment.setState(new CompletedState());
  }

  @Override
  public void cancel(Appointment appointment){
    throw new IllegalStateException("Cannot cancel an appointment while consultation is in progress");
  }

  @Override
  public void markNoShow(Appointment appointment){
    throw new IllegalStateException("Patient has already arrived");
  }
  
}
