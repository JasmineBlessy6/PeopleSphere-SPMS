package com.peoplesphere.spms.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Contact details an employee may edit. Sensitive fields stay HR-controlled. */
public class ProfileForm {
    @Pattern(regexp = "^[0-9+\\-() ]{7,20}$", message = "Enter a valid phone number (7-20 digits, + - ( ) allowed)")
    private String phone;
    @Size(max = 255)
    private String address;

    public String getPhone() { return phone; } public void setPhone(String v) { this.phone = v; }
    public String getAddress() { return address; } public void setAddress(String v) { this.address = v; }
}
