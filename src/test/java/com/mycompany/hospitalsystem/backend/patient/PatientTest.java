package com.mycompany.hospitalsystem.backend.patient;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class PatientTest {

    @Test
    void generatesDifferentIdentifiersForNewPatients() {
        Patient first = patient("First Patient", LocalDate.now());
        Patient second = patient("Second Patient", LocalDate.now());

        assertNotEquals(first.getPatientId(), second.getPatientId());
    }

    @Test
    void rejectsBlankNamesAndFutureDatesOfBirth() {
        assertThrows(IllegalArgumentException.class,
                () -> patient(" ", LocalDate.of(1990, 1, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> patient("Future Patient", LocalDate.now().plusDays(1)));
    }

    private static Patient patient(String name, LocalDate dateOfBirth) {
        return new Patient(name, "555-0100", "1 Hospital Way",
                dateOfBirth, "555-0101");
    }
}
