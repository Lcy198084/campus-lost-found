package com.lostfound.backend.auth;

import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.config.AppProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * HS256 JWT 的签发与校验，仅使用 JDK 自带 HMAC-SHA256，不引入额外依赖。
 */
@Component
public class JwtUtil {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HEADER = ENCODER.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final Pattern SUB_PATTERN = Pattern.compile("\"sub\":\"(\\d+)\"");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("\"username\":\"([^\"]*)\"");
    private static final Pattern ROLE_PATTERN = Pattern.compile("\"role\":\"([^\"]*)\"");
    private static final Pattern EXP_PATTERN = Pattern.compile("\"exp\":(\\d+)");

    private final SecretKeySpec key;
    private final long expireSeconds;

    public JwtUtil(AppProperties properties) {
        byte[] secret = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException("app.jwt.secret 长度至少 32 字节");
        }
        this.key = new SecretKeySpec(secret, "HmacSHA256");
        this.expireSeconds = properties.getJwt().getExpireHours() * 3600L;
    }

    public String generate(Long userId, String username, String role) {
        long now = System.currentTimeMillis() / 1000;
        String payload = "{\"sub\":\"" + userId + "\",\"username\":\"" + escape(username)
                + "\",\"role\":\"" + escape(role) + "\",\"iat\":" + now + ",\"exp\":" + (now + expireSeconds) + "}";
        String body = HEADER + "." + ENCODER.encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        return body + "." + ENCODER.encodeToString(sign(body));
    }

    public Claims parse(String token) {
        if (token == null || token.isBlank()) {
            throw BusinessException.unauthorized("未登录");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw BusinessException.unauthorized("登录凭证格式错误");
        }
        String body = parts[0] + "." + parts[1];
        byte[] expected = sign(body);
        byte[] actual;
        try {
            actual = DECODER.decode(parts[2]);
        } catch (IllegalArgumentException e) {
            throw BusinessException.unauthorized("登录凭证格式错误");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw BusinessException.unauthorized("登录凭证无效");
        }
        String payload;
        try {
            payload = new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw BusinessException.unauthorized("登录凭证格式错误");
        }
        Matcher sub = SUB_PATTERN.matcher(payload);
        Matcher exp = EXP_PATTERN.matcher(payload);
        if (!sub.find() || !exp.find()) {
            throw BusinessException.unauthorized("登录凭证无效");
        }
        long expireAt = Long.parseLong(exp.group(1));
        if (System.currentTimeMillis() / 1000 >= expireAt) {
            throw BusinessException.unauthorized("登录已过期，请重新登录");
        }
        return new Claims(Long.parseLong(sub.group(1)), find(payload, USERNAME_PATTERN), find(payload, ROLE_PATTERN), expireAt);
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("JWT 签名失败", e);
        }
    }

    private static String find(String payload, Pattern pattern) {
        Matcher matcher = pattern.matcher(payload);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record Claims(Long userId, String username, String role, long expireAt) {
    }
}
