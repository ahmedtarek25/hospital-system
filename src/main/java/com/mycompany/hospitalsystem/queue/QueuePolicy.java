package com.mycompany.hospitalsystem.queue;
import java.util.List;

import com.mycompany.hospitalsystem.doctor.Doctor;

public interface QueuePolicy {

    QueueEntry selectNext(List<QueueEntry> entries, Doctor doctor);
}