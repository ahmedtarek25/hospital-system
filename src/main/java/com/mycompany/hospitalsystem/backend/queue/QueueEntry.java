package com.mycompany.hospitalsystem.backend.queue;

import java.io.Serializable;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;

public class QueueEntry implements Serializable {

  private static final long serialVersionUID = 1L;
  private static int id = 1;
  private final String token;
  private final Priority priority;
  private QueueStatus status;
  private final Appointment appointment;
  
  public QueueEntry(Priority priority, Appointment appointment) {
    if (priority == null)
        throw new IllegalArgumentException("Priority can't be null");

    if (appointment == null)
        throw new IllegalArgumentException("Appointment can't be null");

    this.token = "Q" + id++;
    this.priority = priority;
    this.appointment = appointment;
    this.status = QueueStatus.WAITING;
  }

public String getToken() {
    return token;
}

public Priority getPriority() {
    return priority;
}

public QueueStatus getStatus() {
    return status;
}

public Appointment getAppointment() {
    return appointment;
}

void updateStatus(QueueStatus status) {

    if (status == null)
        throw new IllegalArgumentException("Status can't be null");

    this.status = status;
}

  static synchronized void setNextId(int nextId) {
    if (nextId > id) {
      id = nextId;
    }
  }

}
