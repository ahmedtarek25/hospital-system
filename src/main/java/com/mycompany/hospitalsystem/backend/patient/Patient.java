package com.mycompany.hospitalsystem.backend.patient;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public class Patient implements Serializable {

  private String patientId;
  private String name;
  private String phone;
  private String address;
  private LocalDate dateOfBirth;
  private String emergencyContact;
  private boolean active;
  private MedicalRecord medicalRecord;

  public Patient(String name, String phone, String address, LocalDate dateOfBirth, String emergencyContact) {

    this.patientId = "P-" + UUID.randomUUID();
    setName(name);
    setPhone(phone);
    setAddress(address);
    setEmergencyContact(emergencyContact);
    setDateOfBirth(dateOfBirth);
    active = true;

    this.medicalRecord = new MedicalRecord(this);
  }

  public void setName(String name){
    if(name == null || name.isBlank()){
      throw new IllegalArgumentException("Patient's name cannot be empty");
    }
    this.name=name.trim();
  }

  public void setPhone(String phone){
    if(phone == null || phone.isBlank()){
      throw new IllegalArgumentException("Patient's phone number cannot be empty");
    }
    this.phone=phone.trim();
  }

  public void setAddress(String address){
    if(address == null || address.isBlank()){
      throw new IllegalArgumentException("Patient's address cannot be empty");
    }
    this.address=address.trim();
  }

  public void setEmergencyContact(String emergencyContact){
    if(emergencyContact == null || emergencyContact.isBlank()){
      throw new IllegalArgumentException("Patient's emergency contact cannot be empty");
    }
    this.emergencyContact=emergencyContact.trim();
  }

  public void setDateOfBirth(LocalDate dateOfBirth) {
    if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
      throw new IllegalArgumentException("Invalid date of birth");
    }
    this.dateOfBirth = dateOfBirth;
  }

  public void activate(){
    active = true;
  }
  public void deactivate(){
    active = false;
  }

  public String getPatientId() {
    return patientId;
  }

  public String getName() {
    return name;
  }

  public String getPhone() {
    return phone;
  }

  public String getAddress() {
    return address;
  }

  public LocalDate getDateOfBirth() {
    return dateOfBirth;
  }

  public String getEmergencyContact() {
    return emergencyContact;
  }

  public MedicalRecord getMedicalRecord(){
    return medicalRecord;
  }

  public boolean isActive() {
    return active;
  }

}
