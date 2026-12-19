package com.mycompany.hospitalsystem.backend.appointment;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import com.mycompany.hospitalsystem.backend.doctor.Doctor;
import com.mycompany.hospitalsystem.backend.doctor.Schedule;
import com.mycompany.hospitalsystem.backend.fileManagement.Repository;
import com.mycompany.hospitalsystem.backend.patient.Patient;

public class AppointmentService {

    private Repository<ArrayList<Appointment>> repository;
    private ArrayList<Appointment> appointments;

    public AppointmentService(Repository<ArrayList<Appointment>> repository) {

        if (repository == null)
            throw new IllegalArgumentException("Repository can't be null");

        this.repository = repository;

        appointments = repository.getData();

        if (appointments == null) {
            appointments = new ArrayList<>();
            repository.writeData(appointments);
        }
    }


    // Book 
    // Purpose: Create a new appointment if the requested time is available
    public synchronized Appointment book(Patient patient, Doctor doctor, LocalDateTime slot) {

        if (patient == null || doctor == null || slot == null)
            throw new IllegalArgumentException("Booking details can't be null");

        if (!patient.isActive())
            throw new IllegalStateException("Patient is inactive");

        if (!doctor.isActive())
            throw new IllegalStateException("Doctor is inactive");

        if (!slot.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Appointment must be in the future");

        Schedule schedule = findSchedule(doctor, slot);

        if (schedule == null)
            throw new IllegalArgumentException("Doctor is not available");

        if (!isValidSlot(schedule, slot))
            throw new IllegalArgumentException("Invalid appointment slot");

        if (hasConflict(doctor, patient, slot, schedule.getSlotMinutes(),null))
            throw new IllegalStateException("This time is already occupied");

        Appointment appointment = new Appointment(doctor, patient, slot);

        appointments.add(appointment);

        try {
            repository.writeData(appointments);
        } catch (RuntimeException e) {
            appointments.remove(appointment);
            throw e;
        }

        return appointment;
    }


    // Find Schedule
    // Purpose: Find the schedule of the doctor that matches the requested appointment time
    private Schedule findSchedule(Doctor doctor, LocalDateTime slot) {

        for (Schedule schedule : doctor.getSchedules()) {

            if (schedule.isWithinHours(slot))
                return schedule;
        }
        return null;
    }

    // Is Valid Slot
    // Purpose: Check if the requested appointment time fits with the doctor's schedule
    private boolean isValidSlot(Schedule schedule, LocalDateTime slot){

      long minutes = Duration.between(schedule.getStart(),slot.toLocalTime()).toMinutes();
      return minutes % schedule.getSlotMinutes() == 0 ;
    }

    public boolean isBlocking(Appointment appointment)
    {
      if(appointment.getState() instanceof CancelledState ||
         appointment.getState() instanceof CompletedState ||
         appointment.getState() instanceof NoShowState)
         return false;
      return true;
    }
    // Has Conflict
    // Purpose: Check wether the requested appointment overlaps with an existing appointment
    private boolean hasConflict(Doctor doctor,Patient patient,LocalDateTime slot,int duration,Appointment excluded){

      for(Appointment existing : appointments) {
        if(existing == excluded)
          continue;
        if(!isBlocking(existing))
          continue;
        if(existing.getDoctor() == doctor || existing.getPatient() == patient ){
          LocalDateTime oldStart = existing.getSlot();
          LocalDateTime oldEnd = oldStart.plusMinutes(findSchedule(existing.getDoctor(), oldStart).getSlotMinutes());
          LocalDateTime newStart = slot;
          LocalDateTime newEnd = newStart.plusMinutes(duration);
          if(newStart.isBefore(oldEnd) && oldStart.isBefore(newEnd))
            return true;
        }
      }
      return false;
    }

    public synchronized void reschedule(Appointment appointment,LocalDateTime slot){

      if(appointment == null || slot == null)
        throw new IllegalArgumentException("Invalid appointment details");

      if(!appointments.contains(appointment))
        throw new IllegalArgumentException("Appointment doesn't exist");

      if (!(appointment.getState() instanceof BookedState))
        throw new IllegalArgumentException("Only booked appointments can be rescheduled");

      if (!slot.isAfter(LocalDateTime.now()))
        throw new IllegalArgumentException("Appointment must be in the future");

      Schedule schedule = findSchedule(appointment.getDoctor(), slot);
      if (schedule == null)
            throw new IllegalArgumentException("Doctor is not available");

        if (!isValidSlot(schedule, slot))
            throw new IllegalArgumentException("Invalid appointment slot");

        if (hasConflict(appointment.getDoctor(),appointment.getPatient(), slot, schedule.getSlotMinutes(),appointment))
            throw new IllegalStateException("This time is already occupied");
        
        LocalDateTime oldSlot = appointment.getSlot();
        appointment.updateSlot(slot);
        try {
            repository.writeData(appointments);
        } catch (RuntimeException e) {
            appointment.updateSlot(oldSlot);
            throw e;
        }
    }

    public synchronized void cancelAppointment(Appointment appointment){
      changeState(appointment, Appointment::cancel);
    }

    public synchronized void checkIn(Appointment appointment) {
      changeState(appointment, Appointment::checkIn);
    }

    public synchronized void start(Appointment appointment) {
      changeState(appointment, Appointment::start);
    }

    public synchronized void complete(Appointment appointment) {
      changeState(appointment, Appointment::complete);
    }

    public synchronized void markNoShow(Appointment appointment) {
      changeState(appointment, Appointment::markNoShow);
    }

    private void changeState(Appointment appointment, Consumer<Appointment> operation) {
      if (appointment == null)
        throw new IllegalArgumentException("Appointment can't be null");
      if (!appointments.contains(appointment))
        throw new IllegalArgumentException("Appointment doesn't exist");

      AppointmentState oldState = appointment.getState();
      operation.accept(appointment);
      try {
        repository.writeData(appointments);
      } catch (RuntimeException e) {
        appointment.setState(oldState);
        throw e;
      }
    }

    public synchronized List<LocalDateTime> availableSlots(Doctor doctor, LocalDate date) {
      
      if (doctor == null || date == null)
        throw new IllegalArgumentException("Invalid doctor or date");

      if (!doctor.isActive())
        throw new IllegalStateException("Doctor is inactive");

      List<LocalDateTime> available = new ArrayList<>();

      for(Schedule schedule : doctor.getSchedules()){
        
        if(schedule.getDay() != date.getDayOfWeek())
          continue;

        LocalDateTime slot = LocalDateTime.of(date,schedule.getStart());

        while(schedule.isWithinHours(slot)){
          if(slot.isAfter(LocalDateTime.now())) {

            if(!hasConflict(doctor, null, slot,schedule.getSlotMinutes(), null))
              available.add(slot);
          }
          slot = slot.plusMinutes(schedule.getSlotMinutes());
        }
      }
      return available;
    }

    public synchronized List<Appointment> getAppointmentsForPatient(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Patient ID is required");
        }

        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.getPatient().getPatientId().equalsIgnoreCase(patientId)) {
                result.add(appointment);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public synchronized List<Appointment> getAppointmentsForDoctor(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            throw new IllegalArgumentException("Doctor ID is required");
        }

        ArrayList<Appointment> result = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.getDoctor().getId().equalsIgnoreCase(doctorId)) {
                result.add(appointment);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public synchronized List<Appointment> getAppointments() {
        return Collections.unmodifiableList(new ArrayList<>(appointments));
    }

    public synchronized Appointment getAppointmentById(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return null;
        }
        for (Appointment appointment : appointments) {
            if (appointment.getAppointmentId().equals(appointmentId)) {
                return appointment;
            }
        }
        return null;
    }
  }
   