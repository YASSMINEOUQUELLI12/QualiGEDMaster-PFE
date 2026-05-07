package com.qualiged.auth.client;

import com.qualiged.auth.dto.UserSyncDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "user-service", url = "http://localhost:8082")
public interface UserServiceClient {

    @GetMapping("/users/email/{email}")
    UserSyncDto getUserByEmail(@PathVariable String email);

    @PostMapping("/users")
    void createUser(@RequestBody UserSyncDto user);
}
