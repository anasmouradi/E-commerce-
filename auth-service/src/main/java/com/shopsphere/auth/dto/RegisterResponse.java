package com.shopsphere.auth.dto;

public record RegisterResponse(
        Long id,
        String fullName,
        String email,
        String role
) {}