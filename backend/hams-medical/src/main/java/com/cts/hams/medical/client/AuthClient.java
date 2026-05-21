package com.cts.hams.medical.client;

import com.cts.hams.medical.client.dto.AuthUserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Headers (Authorization + signed identity envelope) are forwarded
 * automatically by FeignConfig — callers do not need to pass them.
 */
@FeignClient(name = "hams-auth", path = "/auth")
public interface AuthClient {

    @GetMapping("/me")
    AuthUserResponse getCurrentUser();
}
