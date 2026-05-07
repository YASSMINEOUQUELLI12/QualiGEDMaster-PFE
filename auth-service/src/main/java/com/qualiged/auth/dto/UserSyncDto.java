package com.qualiged.auth.dto;

import com.qualiged.auth.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserSyncDto {
    private String firstName;
    private String lastName;
    private String email;
    private String password;
    private String username;
    private String phone;
    private String department;
    private String jobTitle;
    private Role role;
    private Boolean active;
}
