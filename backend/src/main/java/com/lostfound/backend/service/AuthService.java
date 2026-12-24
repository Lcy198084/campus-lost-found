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
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final int LOGIN_LIMIT_PER_MINUTE = 10;
    private static final String LOGIN_RATE_KEY_PREFIX = "lostfound:auth:login:rate:";

    private final SysUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final StringRedisTemplate redisTemplate;

    public AuthService(SysUserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       StringRedisTemplate redisTemplate) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.redisTemplate = redisTemplate;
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
        String username = request.username().trim();
        checkLoginRateLimit(username);
        SysUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> BusinessException.unauthorized("用户名或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw BusinessException.unauthorized("用户名或密码错误");
        }
        String token = jwtUtil.generate(user.getId(), user.getUsername(), user.getRole());
        return new LoginResponse(token, UserView.from(user));
    }

    /**
     * 登录尝试限流：同一用户名每分钟最多 10 次，Redis 不可用时跳过限流不影响登录。
     */
    private void checkLoginRateLimit(String username) {
        try {
            String key = LOGIN_RATE_KEY_PREFIX + username.toLowerCase();
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, Duration.ofMinutes(1));
            }
            if (count != null && count > LOGIN_LIMIT_PER_MINUTE) {
                throw BusinessException.badRequest("登录尝试过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("登录限流检查跳过 err={}", e.getMessage());
        }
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
