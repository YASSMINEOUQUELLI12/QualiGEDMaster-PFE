package com.qualiged.user.client;

import com.qualiged.user.dto.UserSyncDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "auth-service", url = "http://localhost:8081")
public interface AuthServiceClient {

    @PostMapping("/api/auth/sync-user")
    void syncUser(@RequestBody UserSyncDto user);
}
