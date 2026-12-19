# JAM Hospital Management System
## Project Report

**Prepared:** 19 December 2026  
**Project type:** Programming II final project  
**Implementation:** Java Swing desktop application



## 1. Project Overview

JAM Hospital Management System is a desktop application for coordinating common hospital workflows from one role-based interface. It brings patient and staff records, doctor schedules, appointments, check-in queues, consultations, prescriptions, pharmacy inventory, billing, and reports together in a single Java Swing program.

The application is designed as an academic, local-file-backed system. It persists Java objects to serialized `.dat` files and does not depend on a remote server or database. Its entry point is [HospitalSystem.java](src/main/java/com/mycompany/hospitalsystem/HospitalSystem.java), which initializes the application through [HospitalBootstrap.java](src/main/java/com/mycompany/hospitalsystem/HospitalBootstrap.java) and opens the login window.

## 2. Problem Description

Hospital workflows involve related information that can become difficult to coordinate when kept in separate records or handled manually. Staff need to find patient information, schedule appointments within doctors’ working hours, manage arrivals and queues, record consultation information, fulfill prescriptions without exceeding inventory, and maintain accurate invoices and payments.

This project addresses those needs with a shared application model and role-specific screens. The system links appointments to patients and doctors, consultations to patient medical records, prescriptions to inventory, and invoices to consultations and payments. The result is a single workflow for the project’s supported hospital operations.

This is a course project and prototype, not a certified clinical or production billing system. It does not provide patient self-service, external integrations, database server support, or medical-test ordering.

## 3. System Requirements

### 3.1 Software requirements

- JDK 27 or a compatible JDK capable of compiling and running Java 27 bytecode.
- Apache Maven for the documented build and test commands.
- A desktop operating system with Java Swing support. The project has been developed and validated in the Windows workspace; other operating systems have not been independently verified.
- NetBeans IDE is optional and can be used to open and run the Maven project.

The application has no third-party runtime library dependency. Automated tests use JUnit Jupiter 5.10.2.

### 3.2 Data and operational requirements

- The application must be able to create and write to its local working directory.
- Serialized application data is stored in `hospital-data/`, `pharmacy-data/`, and `billing-data/`.
- The default administrator credentials are `admin` / `admin123`. They are intended for initial access and must be changed before any use with sensitive data.
- The default departments are Cardiology, Pediatrics, Dermatology, Neurology, Orthopedics, General Medicine, and Dentistry.

## 4. Actors and Functionalities

| Actor | Available areas | Main responsibilities |
|---|---|---|
| **Administrator** | Overview, Patients, Appointments, Patient Queue, Consultations, Pharmacy, Billing, Reports, Doctors & Departments, Users | Access all system panels; manage users, doctors, and departments in addition to operational workflows. |
| **Receptionist** | Patients, Appointments, Patient Queue | Register and search patients, manage appointment bookings, and check patients into the queue. |
| **Doctor** | Appointments and Consultations | View the signed-in doctor’s appointments and work with the associated consultation and medical history. |
| **Pharmacist** | Pharmacy | View prescriptions, manage medication stock, and dispense, partially fulfill, or reject prescriptions. |
| **Accountant** | Billing and Reports | Create invoices, record payments, review balances, and access relevant reports. |
| **Patient** | No patient login or self-service panel | Represented as a record managed by hospital staff. Patient information is associated with appointments, consultations, prescriptions, and invoices. |

### 4.1 Supported workflows

- **Patient management:** Register patients with a generated ID, store contact and date-of-birth information, edit records, search by supported criteria, and view linked records.
- **Doctor and department management:** Add and edit doctors, assign departments and specialties, set consultation fees and working schedules, and add departments.
- **Appointment management:** Book by doctor or department, inspect available slots, reschedule or cancel eligible appointments, and view daily, weekly, or doctor-specific schedules. Booking checks the doctor’s schedule, future time, slot alignment, and conflicts.
- **Check-in and queue:** Check in an appointment, assign a token, select FIFO or priority ordering, call the next patient, and mark a called patient as no-response. The no-response workflow updates the appointment to `NO_SHOW`.
- **Consultations:** Review patient history and record symptoms, vital signs, diagnosis, notes, prescriptions, and completion state. Medical test requests are not supported.
- **Pharmacy:** Maintain medications and stock, view pending prescriptions, dispense available quantities, support partial fulfillment, and reject eligible prescriptions.
- **Billing:** Generate consultation invoices, include dispensed medication and additional services, apply discounts, record full or partial payments, and track invoice balances and status.
- **Overview and reports:** The administrator-only Overview displays operational metrics; role-appropriate reports cover appointments, consultations, invoices, payments, and inventory.

Appointment state transitions are implemented through the appointment state classes. The principal states are `BOOKED`, `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, and `NO_SHOW`. Queue entries have their own states, including waiting, called, served, and no-response. Invoice states are `UNPAID`, `PARTIALLY_PAID`, and `PAID`.

## 5. UML Diagrams

The team will insert the diagrams in this section:

1. **Use-case diagram** — actors and their permitted system use cases.
2. **Class diagram** — core domain classes, services, interfaces, and relationships.
3. **Sequence diagram: appointment booking and check-in** — validation, persistence, and queue interaction.
4. **Sequence diagram: consultation, prescription, and billing** — consultation completion, dispensing, and invoice/payment flow.
5. **Activity diagram** — a primary patient workflow from registration through consultation.
6. **State diagram** — appointment states and allowed transitions.



## 6. Architecture and Package Organization

The application follows a layered desktop structure:

1. **Presentation layer:** Swing frames and panels collect input, display records, and show validation or service errors.
2. **Application coordination layer:** `HospitalFacade` provides the GUI with a central interface to hospital operations and coordinates the backend services.
3. **Domain and service layer:** Models hold hospital data and invariants; services implement workflow rules such as booking, dispensing, billing, and consultation handling.
4. **Persistence layer:** `Repository<T>` serializes and loads application objects from files. `HospitalBootstrap` initializes repositories, the default administrator, and default departments.

Main package responsibilities:

| Package | Responsibility |
|---|---|
| `com.mycompany.hospitalsystem` | Application entry point and bootstrap. |
| `com.mycompany.hospitalsystem.gui` | Login, navigation, dashboards, reports, and role-facing workflow panels. |
| `backend.hospitalFacade` | Coordinates operations exposed to the user interface. |
| `backend.userManagement` | User roles and the user factory. |
| `backend.patient` | Patient, medical-record, and patient-search types. |
| `backend.doctor` | Doctor, department, and working-schedule types. |
| `backend.appointment` | Appointment model, scheduling service, and appointment states. |
| `backend.queue` | Queue entries, queue manager, observers, and FIFO/priority policies. |
| `backend.consultation` | Consultation records, vital signs, and patient-history service. |
| `backend.pharmacy` | Medication, prescription, dispensing results, and pharmacy service. |
| `backend.Accountant` | Invoices, payments, billing service, and price decorators. |
| `backend.fileManagement` | Generic serialized repository and persistence exception. |

The GUI primarily calls [HospitalFacade.java](src/main/java/com/mycompany/hospitalsystem/backend/hospitalFacade/HospitalFacade.java), while the application is initialized by [HospitalBootstrap.java](src/main/java/com/mycompany/hospitalsystem/HospitalBootstrap.java). Data files are relative to the application’s working directory and are excluded from Git.

## 7. Object-Oriented Programming Concepts

- **Encapsulation:** Domain objects such as `Patient`, `Doctor`, `Medication`, `Invoice`, and `PrescriptionItem` validate and manage their own data. Services expose workflow operations rather than asking panels to edit serialized files directly.
- **Abstraction:** Interfaces such as `AppointmentState`, `QueuePolicy`, `QueueObserver`, and `Priced` define contracts without binding callers to one implementation.
- **Inheritance:** `User` is an abstract base type extended by role-specific user types, including `Admin`, `Receptionist`, `Pharmacist`, `Accountant`, and `Doctor`.
- **Polymorphism:** Appointment state objects implement transition behavior; queue policies can be changed between FIFO and priority behavior through the `QueuePolicy` contract.
- **Composition:** Appointments refer to patients, doctors, and a state; medical records own consultation history; invoices own invoice items and payments; prescriptions contain prescription items that refer to medications.

## 8. Design Patterns: Implementation and Justification

The project uses more than the required five patterns. The implementations are visible in the linked source files.

| Pattern | Category | Implementation | Why it is used |
|---|---|---|---|
| **Factory** | Creational | [UserFactory.java](src/main/java/com/mycompany/hospitalsystem/backend/userManagement/UserFactory.java) creates role-specific users and doctors. | Centralizes role selection and object construction, including default-admin creation. |
| **Facade** | Structural | [HospitalFacade.java](src/main/java/com/mycompany/hospitalsystem/backend/hospitalFacade/HospitalFacade.java) exposes coordinated hospital operations to the GUI. | Reduces direct coupling between Swing panels and multiple backend services and repositories. |
| **Decorator** | Structural | `Priced`, `BasePrice`, `DiscountDecorator`, and `TaxDecorator` are used by [Invoice.java](src/main/java/com/mycompany/hospitalsystem/backend/Accountant/Invoice.java) to calculate invoice totals. | Adds optional pricing adjustments around a base price without creating a separate class for every combination. |
| **State** | Behavioral | `AppointmentState` and concrete appointment states implement status-specific transitions. | Keeps transition rules with the current appointment state and rejects invalid transitions. |
| **Strategy** | Behavioral | [QueuePolicy.java](src/main/java/com/mycompany/hospitalsystem/backend/queue/QueuePolicy.java), `FifoPolicy`, and `PriorityPolicy` are used by `QueueManager`. | Lets the queue choose its ordering behavior without changing queue-management operations. |
| **Observer** | Behavioral | [QueueObserver.java](src/main/java/com/mycompany/hospitalsystem/backend/queue/QueueObserver.java) is notified by `QueueManager` when queue data changes. | Allows queue-facing GUI views to refresh in response to queue updates. |



## 9. SOLID Principles

The following are examples of how the design reflects SOLID. They should be understood as implementation evidence, not proof that every class fully satisfies every principle.

- **Single Responsibility Principle (SRP):** Workflow responsibilities are separated among `AppointmentService`, `QueueManager`, `ConsultationService`, `PharmacyService`, and `BillingService`. `HospitalFacade` and some Swing panels remain broad coordination classes.
- **Open/Closed Principle (OCP):** `QueueManager` accepts the `QueuePolicy` abstraction, so another queue-ordering policy can be added without rewriting the manager. Appointment transitions can also be represented by additional `AppointmentState` implementations.
- **Liskov Substitution Principle (LSP):** `FifoPolicy` and `PriorityPolicy` implement the same queue-selection contract and can be used by the manager interchangeably. Appointment state implementations follow the `AppointmentState` contract.
- **Interface Segregation Principle (ISP):** Small interfaces separate queue policy, queue notifications, appointment transitions, and price calculation rather than imposing one general interface on unrelated implementations.
- **Dependency Inversion Principle (DIP):** The GUI depends on `HospitalFacade`; `QueueManager` depends on `QueuePolicy`. However, several services depend directly on the concrete `Repository<T>` class, so dependency inversion at the persistence boundary is incomplete.

## 10. Exception Handling and Data Integrity

The application uses exceptions to report invalid input and disallowed operations:

- `IllegalArgumentException` is used for missing or invalid values, such as an invalid schedule, payment, patient, or prescription item.
- `IllegalStateException` is used when a requested action is not valid in the current workflow state, such as booking a conflicting slot or dispensing a prescription that is already complete.
- `RepositoryException` wraps persistence and deserialization failures from `Repository<T>`.
- The Swing panels catch expected service and persistence exceptions and display user-facing error dialogs.

Several operations attempt to restore in-memory state when persistence fails. Appointment booking, rescheduling, and state changes roll back the mutation; pharmacy dispensing restores stock and dispensed quantities; billing payment recording restores the previous payment state; consultation creation removes the unpersisted consultation.


## 11. Concurrency Design and Handling

Several mutable workflows use synchronized methods to serialize operations within a service instance. `AppointmentService` protects booking and rescheduling; `QueueManager` protects queue changes; `PharmacyService` protects stock and dispensing operations; and `BillingService` and `Invoice` protect invoice/payment changes. Medication stock operations are synchronized as well.

The pharmacy dispense workflow and billing operations use `SwingWorker` so selected file-backed operations do not block the Swing event-dispatch thread. Appointment, queue, consultation, dashboard, and report operations may still perform file I/O synchronously from GUI event handlers. Queue observers are called synchronously on the mutating thread, so a future background caller would need to marshal Swing updates to the event-dispatch thread.

The locking is in-process and instance-scoped. It does not provide multi-process locking or transaction coordination between separate application instances sharing the same `.dat` files. Concurrency tests cover simultaneous appointment bookings, dispensing, and invoice payments within one service instance.

## 12. Testing Strategy, Cases, and Results

JUnit Jupiter tests live under `src/test/java`. Tests use JUnit’s temporary-directory support so repository-backed tests do not alter the user’s hospital data.

| Test class | Cases covered |
|---|---|
| [PatientTest.java](src/test/java/com/mycompany/hospitalsystem/backend/patient/PatientTest.java) | Different generated patient IDs; rejection of blank names and future dates of birth. |
| [AppointmentServiceTest.java](src/test/java/com/mycompany/hospitalsystem/backend/appointment/AppointmentServiceTest.java) | Valid end-of-schedule booking; invalid slot alignment and out-of-hours slot; overlapping booking rejection; simultaneous same-slot bookings; persistence-failure rollback. |
| [QueueManagerTest.java](src/test/java/com/mycompany/hospitalsystem/backend/queue/QueueManagerTest.java) | Priority policy, FIFO order, appointment check-in state, duplicate check-in prevention, and no-response to `NO_SHOW` transition. |
| [PharmacyServiceTest.java](src/test/java/com/mycompany/hospitalsystem/backend/pharmacy/PharmacyServiceTest.java) | Partial fulfillment and restock completion; invalid quantity; concurrent dispensing cannot dispense the same stock twice. |
| [BillingServiceTest.java](src/test/java/com/mycompany/hospitalsystem/backend/Accountant/BillingServiceTest.java) | Partial and full payment states; overpayment rejection without mutation; concurrent payments cannot overpay an invoice. |
| [HomeFrameRoleAccessTest.java](src/test/java/com/mycompany/hospitalsystem/gui/HomeFrameRoleAccessTest.java) | Confirms only the administrator receives the Overview panel and unsupported roles are rejected. |

**Recorded result:** all main and test sources compiled with `javac --release 27`; the JUnit Platform ran **18 tests, with 18 successful, 0 failed, and 0 skipped**. Maven was not installed in the validation environment, so this run used the locally cached JUnit Platform directly rather than `mvn test`. The Swing GUI itself was not launched as part of this test run.

The tests focus on backend normal, invalid, boundary, persistence-failure, and concurrent cases. GUI interaction, multi-process file contention, all persistence-failure paths, and medical-test workflows are not covered.

## 13. Challenges and Solutions

- **Keeping appointment, queue, and medical-record states consistent:** Appointment states are represented by state classes, while service methods validate schedule availability, overlaps, and permitted transitions. Queue check-in coordinates queue entry persistence with the appointment’s check-in transition.
- **Preventing stock over-fulfillment:** Dispensing uses synchronized service and medication operations, dispenses no more than available stock, tracks dispensed quantities, and supports partial fulfillment.
- **Avoiding incorrect invoice balances:** Payments are validated against the remaining balance; invoice status is derived from payment progress, and failed payment persistence restores the prior in-memory payment state.
- **Maintaining compatibility with older serialized pharmacy files:** The pharmacy service recognizes data saved under the earlier package structure, converts legacy medications and prescriptions to the current model, and saves the migrated data. This addresses the earlier startup failure caused by Java serialization being unable to locate the old class name.
- **Initializing a usable system on first run:** Bootstrap creates the hospital data directory, seeds the standard departments, and creates the default administrator through `UserFactory` when absent.
- **Limitations remaining:** Persistence is file-based and not atomic; GUI responsiveness is not uniform across panels; there is no medical-test module, database, or multi-instance coordination.

## 14. GUI Screenshots


1. Login screen.
2. Administrator overview/dashboard.
3. Patient directory and patient registration/edit form.
4. Doctor/department management and working schedule.
5. Appointment scheduling and patient queue in FIFO/priority mode.
6. Doctor consultation and prescription workflow.
7. Pharmacy inventory and dispensing result.
8. Billing/payment screen and one reports view.



## 15. Team-Member Contribution Summary

The summary below is **provisional and based on the available Git commit history and project files**. Commit authorship does not prove the full division of work; each member should verify this section before submission, especially for work completed collaboratively or outside Git.

| Team member | Evidence-based contribution summary |
|---|---|
| **Ahmed Tarek — 10119** | Repository history shows work on the initial application structure, user management and file persistence, queue-related changes, and later integration of bootstrap, facade, appointment/queue workflows, and multiple GUI panels and reports. |
| **Jana Sabri — 9861** | Repository history shows early work on core domain types, including patients, doctors, departments, schedules, appointments, appointment states, and medical-record-related classes, as well as doctor/receptionist-related work. |
| **Mawda Ashraf — 10279** | Repository history shows work on the pharmacy module and billing/accounting classes, including invoice pricing and decorator-related components. |

## 16. Instructions to Run the Application

### 16.1 Using NetBeans

1. Install JDK 27 and Apache Maven.
2. Open the repository as a Maven project in NetBeans.
3. Set the project JDK to JDK 27.
4. Run `com.mycompany.hospitalsystem.HospitalSystem`.
5. Sign in with the default administrator account on a fresh data directory: username `admin`, password `admin123`.

### 16.2 Using a terminal

From the repository root, build and run the application:

```shell
mvn package
mvn compile exec:java -Dexec.mainClass=com.mycompany.hospitalsystem.HospitalSystem
```

Run the automated test phase with:

```shell
mvn test
```

On startup, the application creates local data directories relative to its working directory. Preserve those directories to retain records. The default credentials are for initial access only and must be changed before storing sensitive information.

