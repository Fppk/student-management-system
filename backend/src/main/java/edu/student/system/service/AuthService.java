package edu.student.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import edu.student.common.BizException;
import edu.student.system.entity.SysUser;
import edu.student.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    public record LoginResult(String token, String username, String role, Long studentId) {}
    public record SessionUser(String username, String role, Long studentId) {}

    private final SysUserMapper userMapper;
    private final Map<String, SessionUser> sessions = new ConcurrentHashMap<>();

    public AuthService(SysUserMapper userMapper) {
        this.userMapper = userMapper;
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
        String token = UUID.randomUUID().toString();
        sessions.put(token, new SessionUser(user.getUsername(), user.getRole(), user.getStudentId()));
        return new LoginResult(token, user.getUsername(), user.getRole(), user.getStudentId());
    }

    public SessionUser requireUser(String rawToken) {
        String token = normalizeToken(rawToken);
        SessionUser session = token == null ? null : sessions.get(token);
        if (session == null) {
            throw new BizException(401, "请先登录后再访问该资源");
        }
        return session;
    }

    public void logout(String rawToken) {
        String token = normalizeToken(rawToken);
        if (token != null) {
            sessions.remove(token);
        }
    }

    public IPage<SysUser> pageUsers(String rawToken, int page, int size) {
        requireUser(rawToken);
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
