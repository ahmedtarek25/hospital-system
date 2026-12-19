package com.mycompany.hospitalsystem.backend.doctor;
import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class Schedule implements Serializable {

  private DayOfWeek day;
  private LocalTime start;
  private LocalTime end;
  private int slotMinutes;

  public Schedule(DayOfWeek day, LocalTime start, LocalTime end, int slotMinutes) {

    if(day == null || start == null || end == null){
      throw new IllegalArgumentException("Schedule details can't be null");
    }
    
    if(!start.isBefore(end)){
      throw new IllegalArgumentException("Start time must be before end time");
    }
    if(slotMinutes <= 0){
      throw new IllegalArgumentException("Slot duration must be positive");
    }
    this.day = day;
    this.start = start;
    this.end = end;
    this.slotMinutes = slotMinutes;
  }

  public DayOfWeek getDay() {
    return day;
  }

  public LocalTime getStart() {
    return start;
  }

  public LocalTime getEnd() {
    return end;
  }

  public int getSlotMinutes() {
    return slotMinutes;
  }
  public boolean isWithinHours(LocalDateTime dateTime) {

    if (dateTime == null) {
       return false;
    }

    if (dateTime.getDayOfWeek() != day) {
          return false;
       }

     LocalTime appointmentEnd = dateTime.toLocalTime().plusMinutes(slotMinutes);

    return !dateTime.toLocalTime().isBefore(start) && !appointmentEnd.isAfter(end);
    }

  

}
