package com.cts.hams.medical.client.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserResponse {
    private String token;
    private Integer userId;
    private String role;
    private String email;
    private String message;
}
