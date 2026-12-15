package com.mycompany.hospitalsystem.doctor;
import java.io.Serializable;
import java.util.*;

public class Department implements Serializable {
  String name;
  ArrayList<Doctor> doctors;

  public Department(String name)
  {
    setName(name);
    doctors = new ArrayList<>();
  }

  public String getName()
  {
    return name;
  }

  public List<Doctor> geDoctors()
  {
    return Collections.unmodifiableList(doctors);
  }

  public void setName(String name)
  {
    if(name == null || name.isBlank())
    {
      throw new IllegalArgumentException("Department name Can't be empty");
    }
    this.name = name.trim();
  }

  public void addDoctor(Doctor doctor)
  {
    if(doctor==null)
    {
      throw new IllegalArgumentException("Doctor can't be null");
    }
    if(doctors.contains(doctor))
    {
      throw new IllegalArgumentException("Doctor already belongs to this department");
    }
    Department oldDepartment = doctor.getDepartment();
    if(oldDepartment != null && oldDepartment != this){
      oldDepartment.removeDoctor(doctor);
    }
    doctors.add(doctor);
    doctor.updateDepartment(this);
  }

  public void removeDoctor(Doctor doctor)
  {
    if( doctor == null || !doctors.contains(doctor))
    {
      throw new IllegalArgumentException("Doctor doesn't exist");
    }
    doctors.remove(doctor);
    if(doctor.getDepartment() == this){
      doctor.updateDepartment(null);
    }
  }
  
  
}
