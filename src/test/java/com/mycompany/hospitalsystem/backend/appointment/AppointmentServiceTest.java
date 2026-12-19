package com.mycompany.hospitalsystem.backend.appointment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.fileManagement.RepositoryException;
import com.mycompany.hospitalsystem.backend.patient.Patient;

class AppointmentServiceTest {

    @TempDir
    Path tempDir;

    private AppointmentService service;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(new Repository<>(
                tempDir.resolve("appointments.dat").toString()));
        doctor = new Doctor("doctor1", "password", "Dr One", "Cardiology", 100,
                new Department("Cardiology"));
        doctor.addSchedule(new Schedule(DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(11, 0), 30));
    }

    @Test
    void booksAppointmentAtTheEndOfWorkingHours() {
        Appointment appointment = service.book(patient("Patient One"), doctor,
                nextMondayAt(LocalTime.of(10, 30)));

        assertNotNull(appointment.getAppointmentId());
        assertEquals(1, service.getAppointments().size());
        assertEquals(LocalTime.of(10, 30), appointment.getSlot().toLocalTime());
    }

    @Test
    void rejectsMisalignedAndOutOfHoursSlots() {
        assertThrows(IllegalArgumentException.class,
                () -> service.book(patient("Misaligned"), doctor,
                        nextMondayAt(LocalTime.of(9, 15))));
        assertThrows(IllegalArgumentException.class,
                () -> service.book(patient("Outside Hours"), doctor,
                        nextMondayAt(LocalTime.of(8, 30))));
        assertEquals(0, service.getAppointments().size());
    }

    @Test
    void rejectsAnOverlappingBooking() {
        LocalDateTime slot = nextMondayAt(LocalTime.of(9, 0));
        service.book(patient("First Patient"), doctor, slot);

        assertThrows(IllegalStateException.class,
                () -> service.book(patient("Second Patient"), doctor, slot));
        assertEquals(1, service.getAppointments().size());
    }

    @Test
    void allowsOnlyOneOfTwoConcurrentBookingsForTheSameSlot() throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> first = executor.submit(() ->
                    attemptBooking(start, patient("Concurrent One")));
            Future<Boolean> second = executor.submit(() ->
                    attemptBooking(start, patient("Concurrent Two")));

            start.countDown();

            int successfulBookings = (first.get(10, TimeUnit.SECONDS) ? 1 : 0)
                    + (second.get(10, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, successfulBookings);
            assertEquals(1, service.getAppointments().size());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void restoresInMemoryStateWhenAppointmentPersistenceFails() throws IOException {
        Path repositoryDirectory = tempDir.resolve("appointment-store");
        Files.createDirectory(repositoryDirectory);
        Path repositoryFile = repositoryDirectory.resolve("appointments.dat");
        AppointmentService failingService = new AppointmentService(
                new Repository<>(repositoryFile.toString()));

        Files.delete(repositoryFile);
        Files.delete(repositoryDirectory);

        assertThrows(RepositoryException.class,
                () -> failingService.book(patient("Persistence Patient"), doctor,
                        nextMondayAt(LocalTime.of(9, 0))));
        assertEquals(0, failingService.getAppointments().size());
    }

    private boolean attemptBooking(CountDownLatch start, Patient patient) throws Exception {
        start.await();
        try {
            service.book(patient, doctor, nextMondayAt(LocalTime.of(9, 0)));
            return true;
        } catch (IllegalStateException expectedConflict) {
            return false;
        }
    }

    private static LocalDateTime nextMondayAt(LocalTime time) {
        return LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(time);
    }

    private static Patient patient(String name) {
        return new Patient(name, "555-0100", "1 Hospital Way",
                LocalDate.of(1990, 1, 1), "555-0101");
    }
}
