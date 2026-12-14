package com.mycompany.hospitalsystem.userManagement;

public class Doctor extends User{

    private String specialty;
    private double consultationFee;
    private boolean active;
    private Department department;
    private Schedule schedule;

    public Doctor(String username, String password, String fullName, String specialty, double consultationFee, Department department, Schedule schedule) {
        super(username, password, fullName);
        this.specialty = specialty;
        this.consultationFee = consultationFee;
        this.active = true;
        this.department = department;
        this.schedule = schedule;
    }

    public String getSpecialty() {
        return specialty;
    }

    public double getConsultationFee() {
        return consultationFee;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Department getDepartment() {
        return department;
    }

    public Schedule getSchedule() {
        return schedule;
    }

    @Override
    public String getRole() {
        return "Doctor";
    }
}
