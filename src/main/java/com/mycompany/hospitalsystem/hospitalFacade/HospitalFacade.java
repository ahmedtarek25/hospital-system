package com.mycompany.hospitalsystem.hospitalFacade;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import com.mycompany.hospitalsystem.appointment.Appointment;
import com.mycompany.hospitalsystem.appointment.AppointmentService;
import com.mycompany.hospitalsystem.doctor.Department;
import com.mycompany.hospitalsystem.doctor.Doctor;
import com.mycompany.hospitalsystem.fileManagement.Repository;
import com.mycompany.hospitalsystem.patient.Patient;
import com.mycompany.hospitalsystem.userManagement.User;

public class HospitalFacade {

  private final Repository<ArrayList<User>> userRepository;
  private final Repository<ArrayList<Patient>> patientRepository;
  private final Repository<ArrayList<Department>> departmentRepository;

  private final AppointmentService appointmentService;

  private ArrayList<User> users;
  private ArrayList<Patient> patients;
  private ArrayList<Department> departments;

  public HospitalFacade(Repository<ArrayList<User>> userRepository ,
                        Repository<ArrayList<Patient>> patientRepository,
                        Repository<ArrayList<Department>> departmentRepository,
                        AppointmentService appointmentService){

    if (userRepository == null || patientRepository == null
            || departmentRepository == null || appointmentService == null) {
            throw new IllegalArgumentException(
                "Hospital services and repositories can't be null"
            );
        }

    this.userRepository = userRepository;
    this.patientRepository = patientRepository;
    this.departmentRepository = departmentRepository;
    this.appointmentService = appointmentService;

    users = userRepository.getData();
    if (users == null) {
      users = new ArrayList<>();
      userRepository.writeData(users);
    }

    patients = patientRepository.getData();
    if (patients == null) {
      patients = new ArrayList<>();
      patientRepository.writeData(patients);
    }

    departments = departmentRepository.getData();
    if (departments == null) {
      departments = new ArrayList<>();
      departmentRepository.writeData(departments);
    }
  }

  public User login(String username,String password) {

    if(username == null || username.isBlank() || 
       password == null || password.isBlank() ) {
        throw new IllegalArgumentException("Username and password are required");
       }

    for(User user : users) {
      if(user.getUsername().equals(username) &&
         user.getPassword().equals(password)) 
         return user;
    }

    throw new IllegalArgumentException("Invalid username or password");
  }

  public synchronized User registerUser(User user) {
    if (user == null) {
        throw new IllegalArgumentException("User can't be null");
    }

    if (user.getUsername() == null || user.getUsername().isBlank()
            || user.getPassword() == null || user.getPassword().isBlank()
            || user.getFullName() == null || user.getFullName().isBlank()
            || user.getId() == null || user.getId().isBlank()) {
        throw new IllegalArgumentException("Invalid user information");
    }

    for (User existing : users) {
        if (existing.getUsername().equalsIgnoreCase(user.getUsername())) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (Objects.equals(existing.getId(), user.getId())) {
            throw new IllegalArgumentException("User ID already exists");
        }
    }

    users.add(user);

    try {
        userRepository.writeData(users);
    } catch (RuntimeException e) {
        users.remove(user);
        throw e;
    }

    return user;
}

  public synchronized void deleteUser(User user) {
    if (user == null) {
        throw new IllegalArgumentException("User can't be null");
    }

    if (!users.remove(user)) {
        throw new IllegalArgumentException("User not found");
    }

    try {
        userRepository.writeData(users);
    } catch (RuntimeException e) {
        users.add(user);
        throw e;
    }
  }

  public synchronized Department registerDepartment(String name) {
    if (name == null || name.isBlank()) {
        throw new IllegalArgumentException("Department name can't be empty");
    }

    Department department = new Department(name);
    departments.add(department);
    try {
        departmentRepository.writeData(departments);
    } catch (RuntimeException e) {
        departments.remove(department);
        throw e;
    }

    return department;
  } 

  public synchronized Patient registerPatient(String name,String phone,String address,
                                              LocalDate dateOfBirth,String emergencyContact) {
  
  Patient patient = new Patient(name, phone, address, dateOfBirth, emergencyContact);
  patients.add(patient);
  try {
      patientRepository.writeData(patients);
      } catch (RuntimeException e) {
        patients.remove(patient);
        throw e;
      }

        return patient;
  }

  public Patient findPatientById(String patientId) {

    if (patientId == null || patientId.isBlank())
        throw new IllegalArgumentException("Patient ID is required");

    for (Patient patient : patients) {
        if (patient.getPatientId().equalsIgnoreCase(patientId))
            return patient;
        }
        return null;
    }

  public List<Patient> searchPatients(String keyword) {

    if(keyword == null || keyword.isBlank())
      throw new IllegalArgumentException("Search keyword is required");

    List<Patient> results = new ArrayList<>();
    String search = keyword.trim().toLowerCase();

    for(Patient patient : patients) {
      if (patient.getPatientId().toLowerCase().contains(search) ||
          patient.getName().toLowerCase().contains(search) ||
          patient.getPhone().contains(search)) {
                results.add(patient);
            }
    }

    return results;
  }

  public synchronized void changePatient(String patientId, Consumer<Patient> change) {
    Patient patient = findPatientById(patientId);
    if (patient == null) {
      throw new IllegalArgumentException("Patient doesn't exist");
    }
    if (change == null) {
      throw new IllegalArgumentException("Change can't be null");
    }
    change.accept(patient);
    patientRepository.writeData(patients);
  }

  public synchronized void changeDoctor(String doctorId, Consumer<Doctor> change) {
    if (doctorId == null || change == null) {
      throw new IllegalArgumentException("Doctor ID and change are required");
    }
    for (User user : users) {
      if (user instanceof Doctor && user.getId().equals(doctorId)) {
        change.accept((Doctor) user);
        userRepository.writeData(users);
        return;
      }
    }
    throw new IllegalArgumentException("Doctor doesn't exist");
  }

  public synchronized List<Department> getDepartments() {
    return new ArrayList<>(departments);
  }

  public synchronized void changeDepartment(Department department,
          Consumer<Department> change) {
    if (department == null || change == null || !departments.contains(department)) {
      throw new IllegalArgumentException("Registered department and change are required");
    }
    change.accept(department);
    departmentRepository.writeData(departments);
    userRepository.writeData(users);
  }

  public synchronized void updatePatient(String patientId,String name,
                                          String phone,String address,String emergencyContact) {

    Patient patient = findPatientById(patientId);

    if (patient == null)
      throw new IllegalArgumentException("Patient doesn't exist");

    if (name == null || name.isBlank() ||
        phone == null || phone.isBlank() ||
        address == null || address.isBlank() ||
        emergencyContact == null || emergencyContact.isBlank()) {

      throw new IllegalArgumentException("Patient information can't be empty");
        }
    String oldName = patient.getName();
    String oldPhone = patient.getPhone();
    String oldAddress = patient.getAddress();
    String oldEmergencyContact = patient.getEmergencyContact();

    patient.setName(name);
    patient.setPhone(phone);
    patient.setAddress(address);
    patient.setEmergencyContact(emergencyContact);

    try {
        patientRepository.writeData(patients);
      } catch (RuntimeException e) {

      patient.setName(oldName);
      patient.setPhone(oldPhone);
      patient.setAddress(oldAddress);
      patient.setEmergencyContact(oldEmergencyContact);
      throw e;
        }
    }

  public synchronized Appointment bookAppointment(
        Patient patient, Doctor doctor, LocalDateTime slot) {

    if (patient == null || doctor == null || slot == null)
        throw new IllegalArgumentException("Booking details can't be null");

    Patient registeredPatient = findPatientById(patient.getPatientId());

    if (registeredPatient == null) {

        patients.add(patient);

        try {
            patientRepository.writeData(patients);
        } catch (RuntimeException e) {
            patients.remove(patient);
            throw e;
        }

        registeredPatient = patient;
    }

    return appointmentService.book(registeredPatient, doctor, slot);
}

  public void rescheduleAppointment(Appointment appointment,LocalDateTime newSlot) {
        appointmentService.reschedule(appointment, newSlot);
  }

  public void cancelAppointment(Appointment appointment) {

    appointmentService.cancelAppointment(appointment);
  }

  public void checkInAppointment(Appointment appointment) {
    appointmentService.checkIn(appointment);
  }

  public void startAppointment(Appointment appointment) {
    appointmentService.start(appointment);
  }

  public void completeAppointment(Appointment appointment) {
    appointmentService.complete(appointment);
  }

  public void markAppointmentNoShow(Appointment appointment) {
    appointmentService.markNoShow(appointment);
  }

  public List<LocalDateTime> availableSlots(Doctor doctor,LocalDate date) {
        return appointmentService.availableSlots(doctor, date);
  }


  
}
