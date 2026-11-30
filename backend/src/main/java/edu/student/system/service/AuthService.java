package edu.student.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.system.config.AuthProperties;
import edu.student.system.entity.SysUser;
import edu.student.system.mapper.SysUserMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    public record LoginResult(String token, String username, String role, Long studentId) {}
    public record SessionUser(String username, String role, Long studentId) {}
    private record SessionEntry(SessionUser user, Instant expiresAt) {}

    private final SysUserMapper userMapper;
    private final AuthProperties authProperties;
    private final JdbcTemplate jdbc;
    private final Map<String, SessionEntry> sessions = new ConcurrentHashMap<>();

    public AuthService(SysUserMapper userMapper, AuthProperties authProperties, JdbcTemplate jdbc) {
        this.userMapper = userMapper;
        this.authProperties = authProperties;
        this.jdbc = jdbc;
    }

    public LoginResult login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException(400, "请输入用户名和密码");
        }
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()));
        if (user == null || !matchesPassword(password, user.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }
        if (user.getStudentId() != null) {
            Long exists = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sys_student WHERE id = ? AND deleted = 0",
                    Long.class, user.getStudentId());
            if (exists == null || exists == 0) {
                throw new BizException(401, "关联学生档案不存在或已停用");
            }
        }
        String token = UUID.randomUUID().toString();
        long ttlHours = Math.max(1, authProperties.getTokenTtlHours());
        SessionUser sessionUser = new SessionUser(user.getUsername(), user.getRole(), user.getStudentId());
        sessions.put(token, new SessionEntry(sessionUser, Instant.now().plus(ttlHours, ChronoUnit.HOURS)));
        return new LoginResult(token, user.getUsername(), user.getRole(), user.getStudentId());
    }

    public SessionUser requireUser(String rawToken) {
        String token = normalizeToken(rawToken);
        SessionEntry entry = token == null ? null : sessions.get(token);
        if (entry == null) {
            throw new BizException(401, "请先登录后再访问该资源");
        }
        if (Instant.now().isAfter(entry.expiresAt())) {
            sessions.remove(token);
            throw new BizException(401, "登录已过期，请重新登录");
        }
        return entry.user();
    }

    public SessionUser requireAdmin(String rawToken) {
        SessionUser user = requireUser(rawToken);
        if (!"ROLE_ADMIN".equals(user.role())) {
            throw new BizException(403, "仅系统管理员可访问该资源");
        }
        return user;
    }

    public void logout(String rawToken) {
        String token = normalizeToken(rawToken);
        if (token != null) {
            sessions.remove(token);
        }
    }

    public IPage<SysUser> pageUsers(String rawToken, int page, int size) {
        requireAdmin(rawToken);
        return userMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId));
    }

    private String normalizeToken(String raw) {
        if (!StringUtils.hasText(raw)) return null;
        String trimmed = raw.trim();
        if (trimmed.regionMatches(true, 0, "Bearer ", 0, 7)) {
            trimmed = trimmed.substring(7).trim();
        }
        return trimmed.isEmpty() ? null : trimmed;
    }

    private boolean matchesPassword(String raw, String stored) {
        if (stored == null) return false;
        if (stored.startsWith("$sha256$")) {
            return stored.substring(8).equalsIgnoreCase(sha256(raw));
        }
        return MessageDigest.isEqual(
                raw.getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));
    }

    private String sha256(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
