package com.hegazy.splitmate.user.controller;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hegazy.splitmate.user.dto.UpdateProfileRequest;
import com.hegazy.splitmate.user.dto.UserResponse;
import com.hegazy.splitmate.user.dto.CreateUserRequest;
import com.hegazy.splitmate.user.dto.mapper.UserMapper;
import com.hegazy.splitmate.user.entity.User;
import com.hegazy.splitmate.user.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @PatchMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProfileRequest request) {

        User user = userService.updateUser(id, request.name());

        return ResponseEntity.ok(UserMapper.toResponse(user));
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        User user = userService.createUser(request.name(), request.email(), request.password());
        return ResponseEntity.ok(UserMapper.toResponse(user));
    }

}