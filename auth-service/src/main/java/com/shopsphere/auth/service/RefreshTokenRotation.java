package com.shopsphere.auth.service;

import com.shopsphere.auth.user.User;

public record RefreshTokenRotation(
        User user,
        String refreshToken
) {}