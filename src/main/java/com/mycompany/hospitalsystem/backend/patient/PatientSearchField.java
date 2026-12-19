package com.mycompany.hospitalsystem.backend.patient;

public enum PatientSearchField {
    ALL("All fields"),
    PATIENT_ID("Patient ID"),
    NAME("Name"),
    PHONE("Phone"),
    ADDRESS("Address"),
    DATE_OF_BIRTH("Date of birth"),
    EMERGENCY_CONTACT("Emergency contact");

    private final String label;

    PatientSearchField(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
