package com.mycompany.hospitalsystem.backend.userManagement;

public class Pharmacist extends User {

    public Pharmacist(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    @Override
    public String getRole() {
        return "Pharmacist";
    }
    
}
