package com.qualiged.auth.client;

import com.qualiged.auth.dto.UserSyncDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", url = "http://localhost:8082")
public interface UserServiceClient {

    @GetMapping("/users/email/{email}")
    UserSyncDto getUserByEmail(@PathVariable String email);
}
