package com.mycompany.hospitalsystem.doctor;
import java.util.*;
import com.mycompany.hospitalsystem.userManagement.User;

public class Doctor extends User{

  private String specialty;
  private double consultationFee;
  private boolean active;
  private ArrayList<Schedule> schedules;
  private Department department;




  public Doctor(String username,String password,String fullName,String specialty,double consultationFee,Department department)
  {
    super(username,password,fullName);
    setSpecialty(specialty);
    setConsultationFee(consultationFee);
    setDepartment(department);
    active=true;
    this.schedules=new ArrayList<>();
  }

  public String getSpecialty(){
    return specialty;
  }

  public double getConsultationFee(){
    return consultationFee;
  }

  public Department getDepartment()
  {
    return department;
  }
  public List<Schedule> getSchedules()
  {
    return  Collections.unmodifiableList(schedules);
  }

  public void setSpecialty(String specialty)
  {
    if(specialty==null || specialty.isBlank())
    {
      throw new IllegalArgumentException("Specialty can't be empty");
    }
    this.specialty=specialty.trim();
  }

  public void setConsultationFee(double consultationFee)
  {
    if(consultationFee<0 || !Double.isFinite(consultationFee))
    {
      throw new IllegalArgumentException("Invalid Consultation fee");
    }
    this.consultationFee=consultationFee;
  }

  public boolean isActive(){
    return active;
  }

  @Override
  public String getRole(){
    return "Doctor";
  }

  public void setDepartment(Department department){
    if(department == null)
    {
      throw new IllegalArgumentException("Department can't be null");
    }
    if(this.department != department)
    {
      department.addDoctor(this);
    }
  }
  void updateDepartment(Department department)
  {
    this.department=department;
  }

  public void addSchedule(Schedule schedule)
  {
    if(schedule==null)
    {
      throw new IllegalArgumentException("Schedule can't be null");
    }
    if(schedules.contains(schedule))
    {
      throw new IllegalArgumentException("This schedule already exists");
    }
    for(Schedule existing : schedules){
      if(existing.getDay() == schedule.getDay()){
        boolean overlaps = schedule.getStart().isBefore(existing.getEnd()) &&
                           existing.getStart().isBefore(schedule.getEnd());
        if(overlaps){
          throw new IllegalArgumentException("This schedule overlaps with an existing schedule");
        } 
      }
    }
    schedules.add(schedule);

  }
  public void removeSchedule(Schedule schedule)
  {
    if(schedule == null || !schedules.contains(schedule))
    {
      throw new IllegalArgumentException("Schedule doesn't exist");
    }
    schedules.remove(schedule);
  }
  public void activate()
  {
    active=true;
  } 
  public void deactivate()
  {
    active=false;
  }
  
}
