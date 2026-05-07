package com.qualiged.user.dto;

import com.qualiged.user.enums.Role;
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
    private Role role;
    private Boolean active;
}
