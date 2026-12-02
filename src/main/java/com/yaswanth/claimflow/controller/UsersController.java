package com.yaswanth.claimflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;

import com.yaswanth.claimflow.dto.request.LoginRequest;
import com.yaswanth.claimflow.dto.request.RegisterRequest;
import com.yaswanth.claimflow.dto.response.AuthResponse;
import com.yaswanth.claimflow.dto.UserDTO;
import com.yaswanth.claimflow.service.UserService;
import com.yaswanth.claimflow.service.JwtService;

@RestController
@RequestMapping("/users")  // Maps all URLs under '/users' to this controller.
@Validated
public class UsersController {
    private final UserService userService;
    private final JwtService jwtService;

    public UsersController(UserService userService, JwtService jwtService) {
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserDTO> registerUser(@Valid @RequestBody RegisterRequest request) {
        UserDTO registeredUser = userService.registerUser(request);
        return ResponseEntity.status(201).body(registeredUser);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> loginUser(@Valid @RequestBody LoginRequest credentials) {
        UserDTO user = userService.loginUser(credentials.username(), credentials.password());
        return ResponseEntity.ok(new AuthResponse(jwtService.issue(user.getUsername(), user.getRole()), user));
    }


    @GetMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> getUserById(@PathVariable Long userId) {
    	UserDTO user = userService.findUserById(userId);
        return ResponseEntity.ok(user);
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> updateUser(@PathVariable Long userId, @RequestBody com.yaswanth.claimflow.entity.User updatedUser) {
        return ResponseEntity.ok(userService.updateUser(userId, updatedUser));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteUser(@PathVariable Long userId) {
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }
}
