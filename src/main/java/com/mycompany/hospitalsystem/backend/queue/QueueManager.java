package com.mycompany.hospitalsystem.backend.queue;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.AppointmentService;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;

public class QueueManager {
    private static final String FILE_NAME = "hospital-data/queues.dat";

    private ArrayList<QueueEntry> entries;
    private QueuePolicy policy;
    private ArrayList<QueueObserver> observers;
    private Repository<ArrayList<QueueEntry>> repository;
    private AppointmentService appointmentService;

    public QueueManager(QueuePolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("Queue policy cannot be null");
        }
        File file = new File(FILE_NAME);
        File folder = file.getParentFile();
        if (folder != null && !folder.exists() && !folder.mkdirs()) {
            throw new RuntimeException("Could not create queue data directory");
        }
        this.repository = new Repository<>(FILE_NAME);
        initialize(policy);
    }

    public QueueManager(QueuePolicy policy, Repository<ArrayList<QueueEntry>> repository) {
        this(policy, repository, null);
    }

    public QueueManager(QueuePolicy policy, Repository<ArrayList<QueueEntry>> repository,
            AppointmentService appointmentService) {
        if (policy == null) {
            throw new IllegalArgumentException("Queue policy cannot be null");
        }
        if (repository == null) {
            throw new IllegalArgumentException("Repository cannot be null");
        }
        this.policy = policy;
        this.repository = repository;
        this.appointmentService = appointmentService;
        initialize(policy);
    }

    private void initialize(QueuePolicy policy) {
        observers = new ArrayList<>();
        this.policy = policy;
        entries = repository.getData();
        if (entries == null) {
            entries = new ArrayList<>();
            repository.writeData(entries);
        }
        int nextQueueId = 1;
        for (QueueEntry entry : entries) {
            String token = entry.getToken();
            if (token != null && token.startsWith("Q")) {
                try {
                    nextQueueId = Math.max(nextQueueId,
                            Integer.parseInt(token.substring(1)) + 1);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        QueueEntry.setNextId(nextQueueId);
    }

    public synchronized QueueEntry checkIn(Appointment appointment, Priority priority) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null");
        }
        for (QueueEntry existing : entries) {
            if (existing.getAppointment().getAppointmentId()
                    .equals(appointment.getAppointmentId())) {
                throw new IllegalStateException("Appointment is already checked in");
            }
        }
        QueueEntry entry = new QueueEntry(priority,appointment);
        entries.add(entry);
        try {
            repository.writeData(entries);
            if (appointmentService == null) {
                appointment.checkIn();
            } else {
                appointmentService.checkIn(appointment);
            }
        } catch (RuntimeException e) {
            entries.remove(entry);
            try {
                repository.writeData(entries);
            } catch (RuntimeException rollbackException) {
                e.addSuppressed(rollbackException);
            }
            throw e;
        }
        notifyObservers();
        return entry;
    }

    public synchronized void markNoResponse(Appointment appointment) {
        QueueEntry entry = findEntry(appointment);
        if (entry == null || entry.getStatus() != QueueStatus.CALLED) {
            throw new IllegalStateException("Only a called patient can be marked no-response");
        }

        Appointment registeredAppointment = findRegisteredAppointment(entry);
        QueueStatus oldStatus = entry.getStatus();
        entry.updateStatus(QueueStatus.NO_RESPONSE);
        try {
            repository.writeData(entries);
            if (appointmentService == null) {
                registeredAppointment.markNoShow();
            } else {
                appointmentService.markNoShow(registeredAppointment);
            }
        } catch (RuntimeException e) {
            entry.updateStatus(oldStatus);
            try {
                repository.writeData(entries);
            } catch (RuntimeException rollbackException) {
                e.addSuppressed(rollbackException);
            }
            throw e;
        }
        notifyObservers();
    }

    public synchronized void markServed(Appointment appointment) {
        QueueEntry entry = findEntry(appointment);
        if (entry == null) {
            return;
        }
        if (entry.getStatus() != QueueStatus.CALLED) {
            throw new IllegalStateException("Only a called patient can be marked served");
        }

        QueueStatus oldStatus = entry.getStatus();
        entry.updateStatus(QueueStatus.SERVED);
        try {
            repository.writeData(entries);
        } catch (RuntimeException e) {
            entry.updateStatus(oldStatus);
            throw e;
        }
        notifyObservers();
    }

    public synchronized QueueEntry getEntryForAppointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return null;
        }
        for (QueueEntry entry : entries) {
            if (entry.getAppointment().getAppointmentId().equals(appointmentId)) {
                return entry;
            }
        }
        return null;
    }

    private QueueEntry findEntry(Appointment appointment) {
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment cannot be null");
        }
        return getEntryForAppointment(appointment.getAppointmentId());
    }

    private Appointment findRegisteredAppointment(QueueEntry entry) {
        if (appointmentService == null) {
            return entry.getAppointment();
        }
        for (Appointment registered : appointmentService.getAppointments()) {
            if (registered.getAppointmentId().equals(
                    entry.getAppointment().getAppointmentId())) {
                return registered;
            }
        }
        throw new IllegalStateException("The queue appointment is no longer registered");
    }

    public synchronized QueueEntry callNext(Doctor doctor) {
        if (doctor == null) {
            throw new IllegalArgumentException("Doctor cannot be null");
        }
        if (!doctor.isActive()) {
            throw new IllegalStateException("Inactive doctors cannot call the queue");
        }
        QueueEntry entry = policy.selectNext(entries, doctor);

        if (entry != null) {
            QueueStatus oldStatus = entry.getStatus();
            entry.updateStatus(QueueStatus.CALLED);
            try {
                repository.writeData(entries);
            } catch (RuntimeException e) {
                entry.updateStatus(oldStatus);
                throw e;
            }
        }

        notifyObservers();
        return entry;
    }

    public synchronized void addObserver(QueueObserver observer) {
        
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

    public synchronized void changePolicy(QueuePolicy newPolicy) {
        if (newPolicy == null) {
            throw new IllegalArgumentException("New policy cannot be null");
        }
        this.policy = newPolicy;
        notifyObservers();
    }

    public synchronized QueuePolicy getPolicy() {
        return policy;
    }

    public synchronized List<QueueEntry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }
}
