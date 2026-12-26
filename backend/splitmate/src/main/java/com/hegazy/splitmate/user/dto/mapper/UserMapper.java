package com.hegazy.splitmate.user.dto.mapper;

import com.hegazy.splitmate.user.dto.UserResponse;
import com.hegazy.splitmate.user.entity.User;

public class UserMapper {
    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail());
    }

}
