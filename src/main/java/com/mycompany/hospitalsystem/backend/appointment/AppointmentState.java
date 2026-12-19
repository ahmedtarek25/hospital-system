package com.mycompany.hospitalsystem.backend.appointment;

import java.io.Serializable;

public interface AppointmentState extends Serializable {

  void checkIn(Appointment appointment);
  void start(Appointment appointment);
  void complete(Appointment appointment);
  void cancel(Appointment appointment);
  void markNoShow(Appointment appointment);
  
}
