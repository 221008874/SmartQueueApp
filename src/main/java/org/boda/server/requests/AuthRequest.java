package org.boda.server.requests;

public class AuthRequest {
    private String email;
    private String password;

    public AuthRequest() {}

    public String getEmail() { return email; }
    public void setEmail(String username) { this.email = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}