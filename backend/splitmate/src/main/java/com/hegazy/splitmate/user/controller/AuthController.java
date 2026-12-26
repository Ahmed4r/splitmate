package com.hegazy.splitmate.user.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.hegazy.splitmate.user.dto.CreateUserRequest;
import com.hegazy.splitmate.user.dto.LoginRequest;
import com.hegazy.splitmate.user.dto.UserResponse;
import com.hegazy.splitmate.user.dto.mapper.UserMapper;
import com.hegazy.splitmate.user.entity.User;
import com.hegazy.splitmate.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody CreateUserRequest request) {

        User user = userService.createUser(
                request.name(),
                request.email(),
                request.password());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(UserMapper.toResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(
            @Valid @RequestBody LoginRequest request) {

        User user = userService.login(

                request.email(),
                request.password());

        return ResponseEntity.ok(UserMapper.toResponse(user));
    }
}