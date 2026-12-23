package com.lostfound.backend.service;

import com.lostfound.backend.auth.JwtUtil;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.dto.AuthDtos.LoginRequest;
import com.lostfound.backend.dto.AuthDtos.LoginResponse;
import com.lostfound.backend.dto.AuthDtos.RegisterRequest;
import com.lostfound.backend.dto.AuthDtos.UpdateProfileRequest;
import com.lostfound.backend.dto.AuthDtos.UserView;
import com.lostfound.backend.entity.SysUser;
import com.lostfound.backend.repository.SysUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(SysUserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public UserView register(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw BusinessException.badRequest("用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        String nickname = request.nickname();
        user.setNickname(nickname == null || nickname.isBlank() ? username : nickname.trim());
        user.setPhone(request.phone());
        user.setRole("USER");
        return UserView.from(userRepository.save(user));
    }

    public LoginResponse login(LoginRequest request) {
        SysUser user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> BusinessException.unauthorized("用户名或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getRole());
        return new LoginResponse(token, UserView.from(user));
    }

    public UserView me() {
        Long userId = UserContext.require().id();
        SysUser user = userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.unauthorized("用户不存在"));
        return UserView.from(user);
    }

    @Transactional
    public UserView updateMe(UpdateProfileRequest request) {
        Long userId = UserContext.require().id();
        SysUser user = userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.unauthorized("用户不存在"));
        String nickname = request.nickname();
        user.setNickname(nickname == null || nickname.isBlank() ? null : nickname.trim());
        String phone = request.phone();
        user.setPhone(phone == null || phone.isBlank() ? null : phone.trim());
        return UserView.from(userRepository.save(user));
    }
}
