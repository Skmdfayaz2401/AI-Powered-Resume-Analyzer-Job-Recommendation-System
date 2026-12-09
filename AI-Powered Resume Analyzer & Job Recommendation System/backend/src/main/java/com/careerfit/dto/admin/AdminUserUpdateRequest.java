package com.careerfit.dto.admin;

import com.careerfit.entity.Role;
import jakarta.validation.constraints.NotNull;

public record AdminUserUpdateRequest(
    @NotNull(message = "Role is required")
    Role role,

    @NotNull(message = "Active flag is required")
    Boolean active
) {
}
