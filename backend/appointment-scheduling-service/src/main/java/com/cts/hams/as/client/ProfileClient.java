package com.cts.hams.as.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "profile-management-service")
public interface ProfileClient {

    /** Fetch doctor profile by doctorId — returns a map so we don't need a shared DTO. */
    @GetMapping("/api/doctor-profiles/{doctorId}")
    Map<String, Object> getDoctorProfileById(@PathVariable("doctorId") Integer doctorId);
}
