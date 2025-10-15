package org.boda.server.requests;

// DTO for reset request
public class ResetPasswordRequest {
    private String token;
    private String newPassword;
    // getters/setters

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
}
