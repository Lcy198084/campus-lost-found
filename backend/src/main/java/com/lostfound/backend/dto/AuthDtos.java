package com.lostfound.backend.dto;

import com.lostfound.backend.entity.SysUser;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "不能为空")
            @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "需为3到20位字母、数字或下划线")
            String username,
            @NotBlank(message = "不能为空")
            @Size(min = 6, max = 32, message = "长度需为6到32位")
            String password,
            @Size(max = 50, message = "长度不能超过50")
            String nickname,
            @Size(max = 20, message = "长度不能超过20")
            String phone) {
    }

    public record LoginRequest(
            @NotBlank(message = "不能为空") String username,
            @NotBlank(message = "不能为空") String password) {
    }

    public record UpdateProfileRequest(
            @Size(max = 50, message = "长度不能超过50") String nickname,
            @Size(max = 20, message = "长度不能超过20") String phone) {
    }

    public record UserView(Long id, String username, String nickname, String phone, String role, LocalDateTime createdAt) {

        public static UserView from(SysUser user) {
            return new UserView(user.getId(), user.getUsername(), user.getNickname(), user.getPhone(),
                    user.getRole(), user.getCreatedAt());
        }
    }

    public record LoginResponse(String token, UserView user) {
    }
}
