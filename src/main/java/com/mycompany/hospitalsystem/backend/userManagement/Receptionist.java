package com.mycompany.hospitalsystem.backend.userManagement;

public class Receptionist extends User {
    public Receptionist(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    @Override
    public String getRole() {
        return "Receptionist";
    }
}
