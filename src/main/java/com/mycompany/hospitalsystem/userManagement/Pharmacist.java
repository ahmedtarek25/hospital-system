package com.mycompany.hospitalsystem.userManagement;

public class Pharmacist extends User {

    public Pharmacist(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    @Override
    public String getRole() {
        return "Pharmacist";
    }
    
}
