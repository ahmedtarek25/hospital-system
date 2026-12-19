package com.mycompany.hospitalsystem.backend.queue;
import java.util.List;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;

public class FifoPolicy implements QueuePolicy {

    @Override
    public QueueEntry selectNext(List<QueueEntry> entries, Doctor doctor) {

        if (entries == null)
            throw new IllegalArgumentException("Queue can't be null");

        for (QueueEntry entry : entries) {

            if (entry.getStatus() == QueueStatus.WAITING
                    && entry.getAppointment().getDoctor().getId().equals(doctor.getId()))
                return entry;
        }

        return null;
    }
}
