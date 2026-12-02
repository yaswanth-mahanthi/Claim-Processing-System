package com.yaswanth.claimflow.dto.response;

import com.yaswanth.claimflow.dto.UserDTO;

public record AuthResponse(String token, UserDTO user) {
}
