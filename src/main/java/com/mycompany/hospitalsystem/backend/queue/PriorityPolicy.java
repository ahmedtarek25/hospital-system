package com.mycompany.hospitalsystem.backend.queue;
import java.util.List;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;

public class PriorityPolicy implements QueuePolicy {

    @Override
    public QueueEntry selectNext(List<QueueEntry> entries, Doctor doctor) {

        if (entries == null)
            throw new IllegalArgumentException("Queue can't be null");

        // First, look for a waiting priority patient
        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING &&
                entry.getPriority() == Priority.PRIORITY
                && entry.getAppointment().getDoctor().getId().equals(doctor.getId())) {

                return entry;
            }
        }

        // If no priority patient exists, look for a normal patient
        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING &&
                entry.getPriority() == Priority.NORMAL
                && entry.getAppointment().getDoctor().getId().equals(doctor.getId())) {

                return entry;
            }
        }

        return null;
    }
}