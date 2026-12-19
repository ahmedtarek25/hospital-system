# Hospital System

A Java Swing hospital management application for managing patient and staff records, appointments, consultations, prescriptions, pharmacy inventory, billing, and operational reports. Application data is stored locally in serialized `.dat` files.

## Developed by

* Ahmed Tarek - 10119
* Jana Sabri - 9861
* Mawda Ashraf - 10279

## Run the application


In NetBeans, open the repository as a Maven project and run `com.mycompany.hospitalsystem.HospitalSystem`.

On the first launch, the application creates its data directories, adds the sample departments if they are missing, and creates the default administrator account if it does not already exist:

| Username | Password |
| --- | --- |
| `admin` | `admin123` |

Change the default credentials before using the application with real or sensitive data.

## User roles

- **Admin:** all panels, including user and doctor/department management.
- **Receptionist:** patients, appointments, and patient queue.
- **Doctor:** the doctor's appointments and consultations.
- **Pharmacist:** pharmacy.
- **Accountant:** billing and reports.

## Main features

- Register, edit, search, and review patient records.
- Manage doctors, departments, specialties, fees, and work schedules.
- Book, reschedule, cancel, and track appointments and their status transitions.
- Check patients in and manage the queue using FIFO or priority ordering.
- Record consultation symptoms, vital signs, diagnoses, notes, and prescriptions.
- Manage medication inventory and dispense prescriptions, including partial fulfillment.
- Generate invoices, apply discounts, record full or partial payments, and review balances.
- Review role-appropriate dashboard metrics and reports for appointments, consultations, invoices, payments, and inventory.

The Overview dashboard is available to administrators only.

Medical test requests are not supported by the current application.

## Data storage

The application stores data in directories relative to its working directory:

- `hospital-data/` — users, patients, departments, appointments, and queue entries.
- `pharmacy-data/` — medications and prescriptions.
- `billing-data/` — invoices and payments.

These directories are created and populated as the application runs. They are excluded from Git. Back up these directories to preserve application data; do not remove them unless you intend to reset the corresponding records.

## Build and tests

Build the project:

```shell
mvn package
```

Run the automated tests:

```shell
mvn test
```

Tests are under `src/test/java` and use JUnit Jupiter. They cover patient validation, appointment scheduling and booking concurrency, queue ordering and check-in transitions, prescription dispensing and stock limits, and invoice payments.

