# Hospital System

A Java Swing hospital management application for managing patient and staff records, appointments, consultations, prescriptions, pharmacy inventory, billing, and operational reports. Application data is stored locally in serialized `.dat` files.

## Developed by

* Ahmed Tarek - 10119
* Jana Sabri - 9861
* Mawda Ashraf - 10279

## Run the application

### Run the packaged Windows app

Open the `release-v1/installer/JAM Hospital Management/` folder and double-click `JAM Hospital Management.exe`. The installer folder includes the Java runtime, so Java does not need to be installed separately. Keep the `app/` and `runtime/` folders alongside the `.exe`; moving the executable by itself will prevent it from launching.

### Run from NetBeans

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

The application stores its data in `%APPDATA%\JAM Hospital Management` on Windows:

- `hospital-data/` — users, patients, departments, appointments, and queue entries.
- `pharmacy-data/` — medications and prescriptions.
- `billing-data/` — invoices and payments.

These directories are created as the application runs, so data is kept outside the installation folder when the app is packaged as an executable. On first launch, existing files in the corresponding working-directory folders are copied into AppData when no AppData copy exists; existing AppData files are never overwritten. Back up `%APPDATA%\JAM Hospital Management` to preserve application data; do not remove it unless you intend to reset the corresponding records.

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

