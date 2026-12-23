package com.lostfound.backend.auth;

import com.lostfound.backend.common.BusinessException;

/**
 * 当前请求的登录用户，由 AuthInterceptor 写入并在请求结束时清理。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static LoginUser require() {
        LoginUser user = HOLDER.get();
        if (user == null) {
            throw BusinessException.unauthorized("未登录");
        }
        return user;
    }

    public static LoginUser requireAdmin() {
        LoginUser user = require();
        if (!user.isAdmin()) {
            throw BusinessException.forbidden("需要管理员权限");
        }
        return user;
    }

    public static void clear() {
        HOLDER.remove();
    }

    public record LoginUser(Long id, String username, String role) {
        public boolean isAdmin() {
            return "ADMIN".equals(role);
        }
    }
}
