package com.hegazy.splitmate.user.dto;

public record CreateUserRequest(
        String name,
        String email,
        String password) {

}
