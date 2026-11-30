package edu.student.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import edu.student.common.Result;
import edu.student.system.entity.SysUser;
import edu.student.system.service.AuthService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthApiController {

    private final AuthService authService;

    public AuthApiController(AuthService authService) {
        this.authService = authService;
    }

    public record LoginRequest(String username, String password) {}

    @PostMapping("/auth/login")
    public Result<AuthService.LoginResult> login(@RequestBody LoginRequest req) {
        return Result.ok(authService.login(req.username(), req.password()));
    }

    @GetMapping("/auth/me")
    public Result<AuthService.SessionUser> me(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Auth-Token", required = false) String xToken) {
        String token = authorization != null ? authorization : xToken;
        return Result.ok(authService.requireUser(token));
    }

    @PostMapping("/auth/logout")
    public Result<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Auth-Token", required = false) String xToken) {
        authService.logout(authorization != null ? authorization : xToken);
        return Result.ok();
    }

    @GetMapping("/users")
    public Result<IPage<SysUser>> users(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Auth-Token", required = false) String xToken,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        String token = authorization != null ? authorization : xToken;
        return Result.ok(authService.pageUsers(token, page, size));
    }
}
