package com.mycompany.hospitalsystem.backend.userManagement;

import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;

public class UserFactory {

    private UserFactory() {

    }

    public static User createUser(String role, String username, String password, String fullName) {
        switch (role.toLowerCase()) {
            case "admin":
                return new Admin(username, password, fullName);
            case "receptionist":
                return new Receptionist(username, password, fullName);
            case "pharmacist":
                return new Pharmacist(username, password, fullName);
            case "accountant":
                return new Accountant(username, password, fullName);
            case "doctor":
                throw new IllegalArgumentException("Too few arguments for Doctor.");
            default:
                throw new IllegalArgumentException("Invalid role: " + role);
        }
    }

    public static User createUser(String role, String username, String password, String fullName, String specialty, double consultationFee, Department department) {

        if (!role.equalsIgnoreCase("doctor")) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }

        return createDoctor(username, password, fullName, specialty, consultationFee, department);
    }

    public static Doctor createDoctor(String username, String password, String fullName,
            String specialty, double consultationFee, Department department) {
        return new Doctor(username, password, fullName, specialty, consultationFee, department);
    }
    
}
