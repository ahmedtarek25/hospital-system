package com.mycompany.hospitalsystem.backend.doctor;
import java.io.Serializable;

public class Department implements Serializable {
  private String name;

  public Department(String name)
  {
    setName(name);
  }

  public String getName()
  {
    return name;
  }

  public void setName(String name)
  {
    if(name == null || name.isBlank())
    {
      throw new IllegalArgumentException("Department name Can't be empty");
    }
    this.name = name.trim();
  }
  
  
}
