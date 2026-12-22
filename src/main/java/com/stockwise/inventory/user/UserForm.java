package com.stockwise.inventory.user;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Input of the "new user" form. */
public class UserForm {

    @NotNull
    @Pattern(regexp = "[A-Za-z0-9._-]{3,30}", message = "3 to 30 letters, numbers, dots, dashes or underscores")
    private String username;

    /** BCrypt only reads the first 72 bytes, hence the upper limit. */
    @NotNull
    @Size(min = 8, max = 72, message = "8 to 72 characters")
    private String password;

    @NotNull(message = "Choose a role")
    private Role role = Role.CASHIER;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
