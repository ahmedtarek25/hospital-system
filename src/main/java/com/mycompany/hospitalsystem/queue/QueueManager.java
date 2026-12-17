package com.mycompany.hospitalsystem.queue;
import java.util.ArrayList;

import com.mycompany.hospitalsystem.appointment.Appointment;
import com.mycompany.hospitalsystem.doctor.Doctor;

public class QueueManager {
    private ArrayList<QueueEntry> entries;
    private QueuePolicy policy;
    private ArrayList<QueueObserver> observers;

    public QueueManager(QueuePolicy policy) {
        entries = new ArrayList<>();
        this.policy = policy;
        observers = new ArrayList<>();
    }

    public QueueEntry checkIn(Appointment appointment, Priority priority) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null");
        }
        QueueEntry entry = new QueueEntry(priority,appointment);
        appointment.checkIn();
        entries.add(entry);
        

        notifyObservers();

        return entry;
    }

    public QueueEntry callNext(Doctor doctor) {

        QueueEntry entry = policy.selectNext(entries, doctor);

        if (entry != null) {
            entry.updateStatus(QueueStatus.CALLED);
        }

        notifyObservers();

        return entry;
        
    }

    public void addObserver(QueueObserver observer) {
        
        if (observer == null) {
            throw new IllegalArgumentException("Observer cannot be null");
        }

        observers.add(observer);
    }

    private void notifyObservers() {
        for (QueueObserver observer : observers) {
            observer.onQueueChanged();
        }
    }


}
