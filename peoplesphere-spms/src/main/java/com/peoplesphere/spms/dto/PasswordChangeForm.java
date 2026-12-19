package com.peoplesphere.spms.dto;

import jakarta.validation.constraints.NotBlank;

public class PasswordChangeForm {
    @NotBlank(message = "Enter your current password")
    private String currentPassword;
    @NotBlank(message = "Enter a new password")
    private String newPassword;
    @NotBlank(message = "Confirm the new password")
    private String confirmPassword;

    public String getCurrentPassword() { return currentPassword; } public void setCurrentPassword(String v) { this.currentPassword = v; }
    public String getNewPassword() { return newPassword; } public void setNewPassword(String v) { this.newPassword = v; }
    public String getConfirmPassword() { return confirmPassword; } public void setConfirmPassword(String v) { this.confirmPassword = v; }
}
