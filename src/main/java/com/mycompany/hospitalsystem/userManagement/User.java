package com.mycompany.hospitalsystem.userManagement;

import java.io.Serializable;

public abstract class User implements Serializable {
    private String id;
    private String username;
    private String password;
    private String fullName;

    private static int idCounter = 1;

    public User(String username, String password, String fullName) {
        this.id = "user_" + idCounter++;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPassword() {
        return password;
    }

    public abstract String getRole();
}
