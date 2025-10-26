package org.boda.server.requests;

public class EmployeeLoginRequest {
    private String email;
    private String password;
    // getters/setters
    // ✅ Add constructors, getters, and setters
    public EmployeeLoginRequest() {}

    public EmployeeLoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
