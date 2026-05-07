package com.qualiged.user.config;

import lombok.Data;

@Data
public class UserContext {
    private String userId;
    private String email;
    private String role;
    
    public boolean isAuthenticated() {
        return userId != null && !userId.isEmpty();
    }
    
    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
