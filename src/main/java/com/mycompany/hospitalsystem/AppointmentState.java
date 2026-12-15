package com.mycompany.hospitalsystem;

public interface AppointmentState {

  void checkIn(Appointment appointment);
  void start(Appointment appointment);
  void complete(Appointment appointment);
  void cancel(Appointment appointment);
  void markNoShow(Appointment appointment);
  
}
