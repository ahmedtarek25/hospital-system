package com.mycompany.hospitalsystem.backend.appointment;

public class BookedState implements AppointmentState {

  @Override
  public void checkIn(Appointment appointment){
    appointment.setState(new CheckedInState());
  }

  @Override
  public void start(Appointment appointment){
    throw new IllegalStateException("Patient must check in first");
  }

  @Override
  public void complete(Appointment appointment){
    throw new IllegalStateException("Consultation hasn't started");
  }

  @Override
  public void cancel(Appointment appointment){
    appointment.setState(new CancelledState());
  }

  @Override
  public void markNoShow(Appointment appointment){
    appointment.setState(new NoShowState());
  }
  
}
