package com.mycompany.hospitalsystem.backend.userManagement;

public class Accountant extends User {

    public Accountant(String username, String password, String fullName) {
        super(username, password, fullName);
    }

    @Override
    public String getRole() {
        return "Accountant";
    }
}
