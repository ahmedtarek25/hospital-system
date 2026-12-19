package com.mycompany.hospitalsystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import com.mycompany.hospitalsystem.backend.Accountant.BillingService;
import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.AppointmentService;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.hospitalFacade.HospitalFacade;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.queue.PriorityPolicy;
import com.mycompany.hospitalsystem.backend.queue.QueueEntry;
import com.mycompany.hospitalsystem.backend.queue.QueueManager;
import com.mycompany.hospitalsystem.backend.userManagement.Admin;
import com.mycompany.hospitalsystem.backend.userManagement.User;
import com.mycompany.hospitalsystem.backend.userManagement.UserFactory;

public final class HospitalBootstrap {

    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_PASSWORD = "admin123";
    private static final String[] DEFAULT_DEPARTMENTS = {
        "Cardiology",
        "Pediatrics",
        "Dermatology",
        "Neurology",
        "Orthopedics",
        "General Medicine",
        "Dentistry"
    };

    private HospitalBootstrap() {
    }

    public static HospitalFacade initialize(Path dataDirectory) {
        if (dataDirectory == null) {
            throw new IllegalArgumentException("Data directory is required");
        }

        try {
            Files.createDirectories(dataDirectory);
        } catch (IOException e) {
            throw new IllegalStateException("Could not create hospital data directory", e);
        }

        Repository<ArrayList<User>> userRepository =
                new Repository<>(dataDirectory.resolve("users.dat").toString());
        Repository<ArrayList<Patient>> patientRepository =
                new Repository<>(dataDirectory.resolve("patients.dat").toString());
        Repository<ArrayList<Department>> departmentRepository =
                new Repository<>(dataDirectory.resolve("departments.dat").toString());
        AppointmentService appointmentService = new AppointmentService(
                new Repository<ArrayList<Appointment>>(
                        dataDirectory.resolve("appointments.dat").toString()));
        QueueManager queueManager = new QueueManager(new PriorityPolicy(),
                new Repository<ArrayList<QueueEntry>>(
                        dataDirectory.resolve("queues.dat").toString()),
                appointmentService);

        HospitalFacade hospitalFacade = new HospitalFacade(userRepository, patientRepository,
                departmentRepository, appointmentService, new BillingService(), queueManager);
        ensureDefaultDepartments(hospitalFacade);
        ensureDefaultAdmin(userRepository, hospitalFacade);
        return hospitalFacade;
    }

    private static void ensureDefaultDepartments(HospitalFacade hospitalFacade) {
        for (String defaultName : DEFAULT_DEPARTMENTS) {
            boolean exists = false;
            for (Department department : hospitalFacade.getDepartments()) {
                if (department.getName().equalsIgnoreCase(defaultName)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                hospitalFacade.registerDepartment(defaultName);
            }
        }
    }

    private static void ensureDefaultAdmin(Repository<ArrayList<User>> userRepository,
            HospitalFacade hospitalFacade) {
        for (User user : userRepository.getData()) {
            if (user.getUsername().equalsIgnoreCase(DEFAULT_ADMIN_USERNAME)) {
                if (user instanceof Admin) {
                    return;
                }
                throw new IllegalStateException(
                        "The default admin username is already used by another account");
            }
        }

        hospitalFacade.registerUser(UserFactory.createUser("admin", DEFAULT_ADMIN_USERNAME,
                DEFAULT_ADMIN_PASSWORD, "System Administrator"));
    }
}
