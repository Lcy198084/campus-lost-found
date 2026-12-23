package com.lostfound.backend.auth;

import com.lostfound.backend.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER = "Bearer ";

    private final JwtUtil jwtUtil;

    public AuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        boolean hasToken = header != null && header.startsWith(BEARER);
        if (hasToken) {
            JwtUtil.Claims claims = jwtUtil.parse(header.substring(BEARER.length()).trim());
            if (request.getRequestURI().startsWith("/api/admin") && !"ADMIN".equals(claims.role())) {
                throw BusinessException.forbidden("需要管理员权限");
            }
            UserContext.set(new UserContext.LoginUser(claims.userId(), claims.username(), claims.role()));
            return true;
        }
        if (isPublic(request)) {
            return true;
        }
        throw BusinessException.unauthorized("未登录");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean isPublic(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (!"GET".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        if ("/api/categories".equals(path) || "/api/lost-items".equals(path) || "/api/seek-posts".equals(path)
                || "/api/search".equals(path) || "/api/status".equals(path)) {
            return true;
        }
        return path.matches("/api/lost-items/\\d+")
                || path.matches("/api/seek-posts/\\d+")
                || path.matches("/api/seek-posts/\\d+/matches");
    }
}
