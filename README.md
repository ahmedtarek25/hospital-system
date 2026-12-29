# JAM Hospital Management System

A Java Swing application for managing hospital patients, staff, appointments, consultations, prescriptions, pharmacy inventory, billing, and reports.

## Contributors

- [Ahmed Tarek](https://github.com/ahmedtarek25)
- [Jana Sabri](https://github.com/janasabri26)
- [Mawda Ashraf](https://github.com/mawdaashraf1010-png)


## Contents

- [Getting started](#getting-started)
- [First launch and sign-in](#first-launch-and-sign-in)
- [Features](#features)
- [User roles](#user-roles)
- [Data and backups](#data-and-backups)
- [Build and tests](#build-and-tests)
- [Contributors](#contributors)

## Getting started

Choose one of the following ways to run the application.

### Packaged Windows app

Open `release-v1\installer\JAM Hospital Management\` and double-click `JAM Hospital Management.exe`. This package includes a Java runtime, so Java does not need to be installed separately. Keep the `app\` and `runtime\` folders alongside the executable; the `.exe` will not run if moved by itself.

### JAR with Java

Use Java 27 or newer. From a terminal opened in the repository root, run:

```shell
java -jar "release-v1\HospitalSystem-1.0-SNAPSHOT.jar"
```

After building the project, the JAR is also available at `target\HospitalSystem-1.0-SNAPSHOT.jar`. If Java 27 or newer is not installed, use the packaged Windows app.

### NetBeans

Open the repository as a Maven project and run `com.mycompany.hospitalsystem.HospitalSystem`.

## First launch and sign-in

On first launch, the application creates its data directories, adds sample departments if they are missing, and creates the default administrator account if one does not already exist:

| Username | Password |
| --- | --- |
| `admin` | `admin123` |

Change the default password before using the application with real or sensitive data.

## Features

- Register, edit, search, and review patient records.
- Manage doctors, departments, specialties, fees, and work schedules.
- Book, reschedule, cancel, and track appointments and their status transitions.
- Check patients in and manage the queue using FIFO or priority ordering.
- Record consultation symptoms, vital signs, diagnoses, notes, and prescriptions.
- Manage medication inventory and dispense prescriptions, including partial fulfillment.
- Generate invoices, apply discounts, record full or partial payments, and review balances.
- Review role-appropriate dashboard metrics and reports for appointments, consultations, invoices, payments, and inventory.

The Overview dashboard is available to administrators only. Medical test requests are not supported.

## User roles

| Role | Access |
| --- | --- |
| **Admin** | All panels, including user and doctor/department management |
| **Receptionist** | Patients, appointments, and patient queue |
| **Doctor** | The doctor's appointments and consultations |
| **Pharmacist** | Pharmacy |
| **Accountant** | Billing and reports |

## Data and backups

On Windows, application data is stored in `%APPDATA%\JAM Hospital Management`, independently of whether you run the packaged `.exe` or the JAR:

- `hospital-data\` — users, patients, departments, appointments, and queue entries.
- `pharmacy-data\` — medications and prescriptions.
- `billing-data\` — invoices and payments.

On first launch, existing files in the corresponding working-directory folders are copied into AppData only when no AppData copy exists; existing AppData files are never overwritten. Running the JAR from the repository root lets the application find any existing local data files during this initial copy. Back up `%APPDATA%\JAM Hospital Management` to preserve records. Do not remove it unless you intend to reset the corresponding data.

## Build and tests

Java 27 or newer and Maven are required to build the project. From the repository root:

```shell
mvn package
mvn test
```

Tests are under `src/test/java` and use JUnit Jupiter. They cover patient validation, appointment scheduling and booking concurrency, queue ordering and check-in transitions, prescription dispensing and stock limits, and invoice payments.

