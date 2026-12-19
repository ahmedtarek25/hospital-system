package com.mycompany.hospitalsystem.backend.appointment;

public class CheckedInState implements AppointmentState{

  @Override
  public void checkIn(Appointment appointment){
    throw new IllegalStateException("Patient is already checked in");
  }

  @Override
  public void start(Appointment appointment){
    appointment.setState(new InProgressState());
  }

  @Override
  public void complete(Appointment appointment){
    throw new IllegalStateException("Consultation hasn't started yet");
  }

  @Override
  public void cancel(Appointment appointment){
    throw new IllegalStateException("Checked-in appointment cannot be cancelled");
  }

  @Override
  public void markNoShow(Appointment appointment){
    throw new IllegalStateException("Patient has already arrived");
  }
  
}
