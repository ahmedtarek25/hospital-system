package com.mycompany.hospitalsystem.backend.queue;
import java.util.List;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;

public interface QueuePolicy {

    QueueEntry selectNext(List<QueueEntry> entries, Doctor doctor);
}