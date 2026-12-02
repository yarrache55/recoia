package com.recoia.recommendation.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * OpenFeign REST client (same technique as in the course with @FeignClient).
 * name = "user-service" -> Feign asks Eureka for the address of user-service.
 * We only write the interface; Spring generates the HTTP call.
 */
@FeignClient(name = "user-service")
public interface UserClient {

    @GetMapping("/api/users/{id}/profile")
    UserProfile getProfile(@PathVariable("id") Long id);
}
