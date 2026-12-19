package com.mycompany.hospitalsystem.backend.hospitalFacade;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;

import com.mycompany.hospitalsystem.backend.Accountant.BillingService;
import com.mycompany.hospitalsystem.backend.Accountant.Invoice;
import com.mycompany.hospitalsystem.backend.Accountant.InvoiceItem;
import com.mycompany.hospitalsystem.backend.Accountant.Method;
import com.mycompany.hospitalsystem.backend.appointment.Appointment;
import com.mycompany.hospitalsystem.backend.appointment.AppointmentService;
import com.mycompany.hospitalsystem.backend.appointment.InProgressState;
import com.mycompany.hospitalsystem.backend.consultation.Consultation;
import com.mycompany.hospitalsystem.backend.consultation.ConsultationService;
import com.mycompany.hospitalsystem.backend.consultation.VitalSigns;
import com.mycompany.hospitalsystem.backend.doctor.Department;
import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.patient.Patient;
import com.mycompany.hospitalsystem.backend.patient.PatientSearchField;
import com.mycompany.hospitalsystem.backend.pharmacy.PharmacyService;
import com.mycompany.hospitalsystem.backend.pharmacy.Prescription;
import com.mycompany.hospitalsystem.backend.queue.Priority;
import com.mycompany.hospitalsystem.backend.queue.QueueEntry;
import com.mycompany.hospitalsystem.backend.queue.QueueManager;
import com.mycompany.hospitalsystem.backend.queue.QueueObserver;
import com.mycompany.hospitalsystem.backend.queue.QueuePolicy;
import com.mycompany.hospitalsystem.backend.queue.QueueStatus;
import com.mycompany.hospitalsystem.backend.userManagement.User;
import com.mycompany.hospitalsystem.backend.userManagement.UserFactory;

public class HospitalFacade {

  private final Repository<ArrayList<User>> userRepository;
  private final Repository<ArrayList<Patient>> patientRepository;
  private final Repository<ArrayList<Department>> departmentRepository;

  private final AppointmentService appointmentService;
  private final ConsultationService consultationService;
  private final BillingService billingService;
  private final QueueManager queueManager;
  private PharmacyService pharmacyService;

  private ArrayList<User> users;
  private ArrayList<Patient> patients;
  private ArrayList<Department> departments;

  public HospitalFacade(Repository<ArrayList<User>> userRepository ,
                        Repository<ArrayList<Patient>> patientRepository,
                        Repository<ArrayList<Department>> departmentRepository,
                        AppointmentService appointmentService){

    this(userRepository, patientRepository, departmentRepository, appointmentService,
            new BillingService(), null);
  }

  public HospitalFacade(Repository<ArrayList<User>> userRepository,
                        Repository<ArrayList<Patient>> patientRepository,
                        Repository<ArrayList<Department>> departmentRepository,
                        AppointmentService appointmentService,
                        BillingService billingService) {
    this(userRepository, patientRepository, departmentRepository, appointmentService,
            billingService, null);
  }

  public HospitalFacade(Repository<ArrayList<User>> userRepository,
                        Repository<ArrayList<Patient>> patientRepository,
                        Repository<ArrayList<Department>> departmentRepository,
                        AppointmentService appointmentService,
                        BillingService billingService,
                        QueueManager queueManager) {
    if (userRepository == null || patientRepository == null
            || departmentRepository == null || appointmentService == null
            || billingService == null) {
            throw new IllegalArgumentException(
                "Hospital services and repositories can't be null"
            );
        }

    this.userRepository = userRepository;
    this.patientRepository = patientRepository;
    this.departmentRepository = departmentRepository;
    this.appointmentService = appointmentService;
    this.billingService = billingService;
    this.queueManager = queueManager;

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
    consultationService = new ConsultationService(patientRepository);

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
    if (findDepartmentByName(name) != null) {
      throw new IllegalArgumentException("Department already exists");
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
  for (Patient existing : patients) {
    if (existing.getName().equalsIgnoreCase(patient.getName())
            && existing.getPhone().equalsIgnoreCase(patient.getPhone())
            && existing.getDateOfBirth().equals(patient.getDateOfBirth())) {
      throw new IllegalArgumentException("A patient with these details already exists");
    }
  }
  patients.add(patient);
  try {
      patientRepository.writeData(patients);
      } catch (RuntimeException e) {
        patients.remove(patient);
        throw e;
      }

        return patient;
  }

  public synchronized Patient findPatientById(String patientId) {

    if (patientId == null || patientId.isBlank())
        throw new IllegalArgumentException("Patient ID is required");

    for (Patient patient : patients) {
        if (patient.getPatientId().equalsIgnoreCase(patientId))
            return patient;
        }
        return null;
    }

  public synchronized List<Patient> getPatients() {
    return new ArrayList<>(patients);
  }

  public List<Patient> searchPatients(String keyword) {
    return searchPatients(keyword, PatientSearchField.ALL);
  }

  public synchronized List<Patient> searchPatients(String keyword, PatientSearchField field) {

    if(keyword == null || keyword.isBlank())
      throw new IllegalArgumentException("Search keyword is required");
    if (field == null)
      throw new IllegalArgumentException("Search field is required");

    List<Patient> results = new ArrayList<>();
    String search = keyword.trim().toLowerCase(Locale.ROOT);

    for(Patient patient : patients) {
      if (matchesPatientSearch(patient, search, field)) {
        results.add(patient);
      }
    }

    return results;
  }

  private boolean matchesPatientSearch(Patient patient, String search,
                                       PatientSearchField field) {
    switch (field) {
      case PATIENT_ID:
        return patient.getPatientId().toLowerCase(Locale.ROOT).contains(search);
      case NAME:
        return patient.getName().toLowerCase(Locale.ROOT).contains(search);
      case PHONE:
        return patient.getPhone().toLowerCase(Locale.ROOT).contains(search);
      case ADDRESS:
        return patient.getAddress().toLowerCase(Locale.ROOT).contains(search);
      case DATE_OF_BIRTH:
        return patient.getDateOfBirth().toString().contains(search);
      case EMERGENCY_CONTACT:
        return patient.getEmergencyContact().toLowerCase(Locale.ROOT).contains(search);
      case ALL:
        return matchesPatientSearch(patient, search, PatientSearchField.PATIENT_ID)
                || matchesPatientSearch(patient, search, PatientSearchField.NAME)
                || matchesPatientSearch(patient, search, PatientSearchField.PHONE)
                || matchesPatientSearch(patient, search, PatientSearchField.ADDRESS)
                || matchesPatientSearch(patient, search, PatientSearchField.DATE_OF_BIRTH)
                || matchesPatientSearch(patient, search, PatientSearchField.EMERGENCY_CONTACT);
      default:
        throw new IllegalStateException("Unsupported patient search field: " + field);
    }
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

  public synchronized List<Doctor> getDoctors() {
    List<Doctor> doctors = new ArrayList<>();
    for (User user : users) {
      if (user instanceof Doctor) {
        doctors.add((Doctor) user);
      }
    }
    return doctors;
  }

  public synchronized Doctor getDoctorById(String doctorId) {
    return findDoctorById(doctorId);
  }

  public synchronized Doctor registerDoctor(String username, String password, String fullName,
          String specialty, double consultationFee, String departmentName) {
    Department department = findDepartmentByName(departmentName);
    if (department == null) {
      throw new IllegalArgumentException("Select a registered department");
    }

    Doctor doctor = UserFactory.createDoctor(username, password, fullName, specialty,
            consultationFee, department);
    registerUser(doctor);
    return doctor;
  }

  public synchronized void updateDoctor(String doctorId, String fullName, String specialty,
          double consultationFee, String departmentName) {
    Doctor doctor = findDoctorById(doctorId);
    if (doctor == null) {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }
    if (fullName == null || fullName.isBlank() || specialty == null || specialty.isBlank()
            || !Double.isFinite(consultationFee) || consultationFee < 0) {
      throw new IllegalArgumentException("Invalid doctor information");
    }
    Department department = findDepartmentByName(departmentName);
    if (department == null) {
      throw new IllegalArgumentException("Select a registered department");
    }

    String oldFullName = doctor.getFullName();
    String oldSpecialty = doctor.getSpecialty();
    double oldFee = doctor.getConsultationFee();
    Department oldDepartment = doctor.getDepartment();
    doctor.setFullName(fullName);
    doctor.setSpecialty(specialty);
    doctor.setConsultationFee(consultationFee);
    doctor.setDepartment(department);
    try {
      userRepository.writeData(users);
    } catch (RuntimeException e) {
      doctor.setFullName(oldFullName);
      doctor.setSpecialty(oldSpecialty);
      doctor.setConsultationFee(oldFee);
      doctor.setDepartment(oldDepartment);
      throw e;
    }
  }

  public synchronized void setDoctorActive(String doctorId, boolean active) {
    Doctor doctor = findDoctorById(doctorId);
    if (doctor == null) {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }
    boolean wasActive = doctor.isActive();
    if (wasActive == active) {
      return;
    }

    if (active) {
      doctor.activate();
    } else {
      doctor.deactivate();
    }
    try {
      userRepository.writeData(users);
    } catch (RuntimeException e) {
      if (wasActive) {
        doctor.activate();
      } else {
        doctor.deactivate();
      }
      throw e;
    }
  }

  public synchronized void addDoctorSchedule(String doctorId, Schedule schedule) {
    Doctor doctor = findDoctorById(doctorId);
    if (doctor == null) {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }
    doctor.addSchedule(schedule);
    try {
      userRepository.writeData(users);
    } catch (RuntimeException e) {
      doctor.removeSchedule(schedule);
      throw e;
    }
  }

  public synchronized void removeDoctorSchedule(String doctorId, Schedule schedule) {
    Doctor doctor = findDoctorById(doctorId);
    if (doctor == null) {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }
    doctor.removeSchedule(schedule);
    try {
      userRepository.writeData(users);
    } catch (RuntimeException e) {
      doctor.addSchedule(schedule);
      throw e;
    }
  }

  public List<Appointment> getDoctorAppointments(String doctorId) {
    return appointmentService.getAppointmentsForDoctor(doctorId);
  }

  public List<Appointment> getAppointments() {
    return appointmentService.getAppointments();
  }

  public synchronized List<User> getUsers() {
    return new ArrayList<>(users);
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
    if (patient == null) {
      throw new IllegalArgumentException("Patient doesn't exist");
    }
    updatePatient(patientId, name, phone, address, patient.getDateOfBirth(), emergencyContact);
  }

  public synchronized void updatePatient(String patientId, String name, String phone,
          String address, LocalDate dateOfBirth, String emergencyContact) {
    Patient patient = findPatientById(patientId);

    if (patient == null)
      throw new IllegalArgumentException("Patient doesn't exist");

    if (name == null || name.isBlank() ||
        phone == null || phone.isBlank() ||
        address == null || address.isBlank() ||
        dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now()) ||
        emergencyContact == null || emergencyContact.isBlank()) {

      throw new IllegalArgumentException("Patient information is invalid");
        }
    for (Patient existing : patients) {
      if (!existing.getPatientId().equalsIgnoreCase(patientId)
              && existing.getName().equalsIgnoreCase(name.trim())
              && existing.getPhone().equalsIgnoreCase(phone.trim())
              && existing.getDateOfBirth().equals(dateOfBirth)) {
        throw new IllegalArgumentException("A patient with these details already exists");
      }
    }

    String oldName = patient.getName();
    String oldPhone = patient.getPhone();
    String oldAddress = patient.getAddress();
    String oldEmergencyContact = patient.getEmergencyContact();
    LocalDate oldDateOfBirth = patient.getDateOfBirth();

    patient.setName(name);
    patient.setPhone(phone);
    patient.setAddress(address);
    patient.setDateOfBirth(dateOfBirth);
    patient.setEmergencyContact(emergencyContact);

    try {
        patientRepository.writeData(patients);
      } catch (RuntimeException e) {

      patient.setName(oldName);
      patient.setPhone(oldPhone);
      patient.setAddress(oldAddress);
      patient.setDateOfBirth(oldDateOfBirth);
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
    if (queueManager == null) {
      appointmentService.checkIn(appointment);
      return;
    }
    queueManager.checkIn(appointment, Priority.NORMAL);
  }

  public QueueEntry checkInAppointment(Appointment appointment, Priority priority) {
    if (queueManager == null) {
      throw new IllegalStateException("Queue management is not configured");
    }
    return queueManager.checkIn(appointment, priority);
  }

  public void startAppointment(Appointment appointment) {
    if (queueManager != null) {
      QueueEntry entry = queueManager.getEntryForAppointment(
              appointment == null ? null : appointment.getAppointmentId());
      if (entry == null || entry.getStatus() != QueueStatus.CALLED) {
        throw new IllegalStateException("The doctor must call this patient before starting");
      }
    }
    appointmentService.start(appointment);
  }

  public void completeAppointment(Appointment appointment) {
    QueueEntry entry = queueManager == null || appointment == null ? null
            : queueManager.getEntryForAppointment(appointment.getAppointmentId());
    if (entry != null && entry.getStatus() != QueueStatus.CALLED) {
      throw new IllegalStateException("Only a called patient can complete the appointment");
    }
    appointmentService.complete(appointment);
    if (queueManager != null && entry != null) {
      queueManager.markServed(appointment);
    }
  }

  public void markAppointmentNoShow(Appointment appointment) {
    appointmentService.markNoShow(appointment);
  }

  public List<LocalDateTime> availableSlots(Doctor doctor,LocalDate date) {
        return appointmentService.availableSlots(doctor, date);
  }

  public List<Appointment> getPatientAppointments(String patientId) {
    return appointmentService.getAppointmentsForPatient(patientId);
  }

  public Appointment getAppointmentById(String appointmentId) {
    return appointmentService.getAppointmentById(appointmentId);
  }

  public List<QueueEntry> getQueueEntries() {
    return requireQueueManager().getEntries();
  }

  public QueueEntry getQueueEntryForAppointment(String appointmentId) {
    return requireQueueManager().getEntryForAppointment(appointmentId);
  }

  public QueueEntry callNextPatient(Doctor doctor) {
    return requireQueueManager().callNext(doctor);
  }

  public void markQueueNoResponse(Appointment appointment) {
    requireQueueManager().markNoResponse(appointment);
  }

  public void addQueueObserver(QueueObserver observer) {
    requireQueueManager().addObserver(observer);
  }

  public QueuePolicy getQueuePolicy() {
    return requireQueueManager().getPolicy();
  }

  public void changeQueuePolicy(QueuePolicy policy) {
    requireQueueManager().changePolicy(policy);
  }

  private QueueManager requireQueueManager() {
    if (queueManager == null) {
      throw new IllegalStateException("Queue management is not configured");
    }
    return queueManager;
  }

  public List<Invoice> getPatientInvoices(String patientId) {
    return billingService.getInvoicesForPatient(patientId);
  }

  public synchronized List<Invoice> getInvoices() {
    return billingService.getInvoices();
  }

  public synchronized Invoice createInvoice(Consultation consultation,
          Prescription prescription, List<InvoiceItem> additionalItems,
          double discountPercent) {
    return billingService.createInvoice(consultation, prescription, additionalItems,
            discountPercent);
  }

  public synchronized void recordPayment(Invoice invoice, double amount, Method method) {
    billingService.recordPayment(invoice, amount, method);
  }

  public synchronized PharmacyService getPharmacyService() {
    if (pharmacyService == null) {
      pharmacyService = new PharmacyService();
    }
    return pharmacyService;
  }

  public synchronized Consultation startConsultation(String patientId, String doctorId,
          String symptoms, VitalSigns vitalSigns) {
    Patient patient = findPatientById(patientId);
    if (patient == null) {
      throw new IllegalArgumentException("Patient doesn't exist");
    }

    Doctor doctor = findDoctorById(doctorId);
    if (doctor == null) {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }

    return consultationService.createConsultation(patient, doctor, symptoms, vitalSigns);
  }

  public synchronized Consultation startConsultationForAppointment(String appointmentId,
          String symptoms, VitalSigns vitalSigns) {
    Appointment appointment = appointmentService.getAppointmentById(appointmentId);
    if (appointment == null) {
      throw new IllegalArgumentException("Appointment doesn't exist");
    }
    if (!(appointment.getState() instanceof InProgressState)) {
      throw new IllegalStateException("Start the appointment before creating a consultation");
    }
    return startConsultation(appointment.getPatient().getPatientId(),
            appointment.getDoctor().getId(), symptoms, vitalSigns);
  }

  public synchronized List<Consultation> getPatientConsultations(String patientId) {
    return consultationService.getPatientConsultations(patientId);
  }

  public synchronized List<Consultation> getConsultations() {
    ArrayList<Consultation> consultations = new ArrayList<>();
    for (Patient patient : patients) {
      consultations.addAll(
              consultationService.getPatientConsultations(patient.getPatientId()));
    }
    return consultations;
  }

  public synchronized void saveConsultation(Consultation consultation) {
    consultationService.saveConsultation(consultation);
  }

  public synchronized void completeConsultation(Consultation consultation) {
    consultationService.completeConsultation(consultation);
  }

  private Department findDepartmentByName(String departmentName) {
    if (departmentName == null || departmentName.isBlank()) {
      return null;
    }
    for (Department department : departments) {
      if (department.getName().equalsIgnoreCase(departmentName.trim())) {
        return department;
      }
    }
    return null;
  }

  public synchronized Doctor findDoctorById(String doctorId) {
    if (doctorId == null || doctorId.isBlank()) {
      throw new IllegalArgumentException("Doctor ID is required");
    }
    for (User user : users) {
      if (user instanceof Doctor && user.getId().equalsIgnoreCase(doctorId)) {
        return (Doctor) user;
      }
    }
    return null;
  }

  
}
