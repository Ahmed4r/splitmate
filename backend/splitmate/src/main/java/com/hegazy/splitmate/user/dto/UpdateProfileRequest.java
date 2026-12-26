package com.hegazy.splitmate.user.dto;

import jakarta.validation.constraints.*;

public record UpdateProfileRequest(
                @NotBlank @Size(max = 100) String name) {
}