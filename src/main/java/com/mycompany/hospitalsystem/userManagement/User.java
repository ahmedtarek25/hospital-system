package com.mycompany.hospitalsystem.userManagement;

import java.io.Serializable;
import java.util.UUID;

public abstract class User implements Serializable {
    private String id;
    private String username;
    private String password;
    private String fullName;

    public User(String username, String password, String fullName) {
        this.id = "user-" + UUID.randomUUID();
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
