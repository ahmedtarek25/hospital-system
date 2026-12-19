package com.mycompany.hospitalsystem.backend.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.AppointmentService;
import com.mycompany.hospitalsystem.backend.appointment.CheckedInState;
import com.mycompany.hospitalsystem.backend.appointment.NoShowState;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.patient.Patient;

class QueueManagerTest {

    @TempDir
    Path tempDir;

    private AppointmentService appointmentService;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentService(new Repository<>(
                tempDir.resolve("appointments.dat").toString()));
        doctor = new Doctor("doctor1", "password", "Dr One", "Cardiology", 100,
                new Department("Cardiology"));
        doctor.addSchedule(new Schedule(DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(11, 0), 30));
    }

    @Test
    void priorityPolicyCallsPriorityPatientsFirstAndNoResponseMarksNoShow() {
        QueueManager queue = queueWithPolicy(new PriorityPolicy());
        Appointment normalAppointment = book("Normal Patient", 9, 0);
        Appointment priorityAppointment = book("Priority Patient", 9, 30);
        QueueEntry normalEntry = queue.checkIn(normalAppointment, Priority.NORMAL);
        QueueEntry priorityEntry = queue.checkIn(priorityAppointment, Priority.PRIORITY);

        assertTrue(normalAppointment.getState() instanceof CheckedInState);
        assertSame(priorityEntry, queue.callNext(doctor));
        assertEquals(QueueStatus.CALLED, priorityEntry.getStatus());

        queue.markNoResponse(priorityAppointment);

        assertEquals(QueueStatus.NO_RESPONSE, priorityEntry.getStatus());
        assertTrue(priorityAppointment.getState() instanceof NoShowState);
        assertEquals(QueueStatus.WAITING, normalEntry.getStatus());
    }

    @Test
    void fifoPolicyPreservesCheckInOrderRegardlessOfPriority() {
        QueueManager queue = queueWithPolicy(new FifoPolicy());
        Appointment firstAppointment = book("First Patient", 9, 0);
        Appointment secondAppointment = book("Second Patient", 9, 30);
        QueueEntry firstEntry = queue.checkIn(firstAppointment, Priority.NORMAL);
        queue.checkIn(secondAppointment, Priority.PRIORITY);

        assertSame(firstEntry, queue.callNext(doctor));
    }

    @Test
    void preventsCheckingInTheSameAppointmentTwice() {
        QueueManager queue = queueWithPolicy(new PriorityPolicy());
        Appointment appointment = book("Patient", 9, 0);
        queue.checkIn(appointment, Priority.NORMAL);

        assertThrows(IllegalStateException.class,
                () -> queue.checkIn(appointment, Priority.PRIORITY));
        assertEquals(1, queue.getEntries().size());
    }

    private QueueManager queueWithPolicy(QueuePolicy policy) {
        return new QueueManager(policy, new Repository<ArrayList<QueueEntry>>(
                tempDir.resolve("queue-" + policy.getClass().getSimpleName() + ".dat")
                        .toString()), appointmentService);
    }

    private Appointment book(String name, int hour, int minute) {
        return appointmentService.book(patient(name), doctor,
                nextMondayAt(hour, minute));
    }

    private static LocalDateTime nextMondayAt(int hour, int minute) {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atTime(hour, minute);
    }

    private static Patient patient(String name) {
        return new Patient(name, "555-0100", "1 Hospital Way",
                LocalDate.of(1990, 1, 1), "555-0101");
    }
}
