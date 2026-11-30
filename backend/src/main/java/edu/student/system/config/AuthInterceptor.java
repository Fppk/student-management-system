package edu.student.system.config;

import edu.student.common.BizException;
import edu.student.system.service.AuthContext;
import edu.student.system.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final AuthProperties authProperties;
    private final AuthService authService;

    public AuthInterceptor(AuthProperties authProperties, AuthService authService) {
        this.authProperties = authProperties;
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!authProperties.isEnabled() || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        String xToken = request.getHeader("X-Auth-Token");
        String rawToken = authHeader != null ? authHeader : xToken;

        AuthService.SessionUser user = authService.requireUser(rawToken);
        AuthContext.set(user);

        String uri = request.getRequestURI();
        String method = request.getMethod().toUpperCase();
        String role = user.role();

        if ("ROLE_ADMIN".equals(role)) {
            return true;
        }
        if ("ROLE_TEACHER".equals(role)) {
            if (!isTeacherAllowed(uri, method)) {
                throw new BizException(403, "教师账号无权执行该操作");
            }
            return true;
        }
        if ("ROLE_STUDENT".equals(role)) {
            if (!isStudentAllowed(uri, method)) {
                throw new BizException(403, "学生账号无权访问管理后台或执行该操作");
            }
            return true;
        }
        throw new BizException(403, "未知角色，拒绝访问");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private boolean isTeacherAllowed(String uri, String method) {
        if ("/api/auth/me".equals(uri)) {
            return "GET".equals(method);
        }
        if (uri.startsWith("/api/users") || uri.startsWith("/api/my")) {
            return false;
        }
        if ("PUT".equals(method) && uri.matches("^/api/enrollments/\\d+/score$")) {
            return true;
        }
        return "GET".equals(method);
    }

    private boolean isStudentAllowed(String uri, String method) {
        if ("/api/auth/me".equals(uri) && "GET".equals(method)) {
            return true;
        }
        if (uri.startsWith("/api/my")) {
            return true;
        }
        if ("/api/courses".equals(uri) && "GET".equals(method)) {
            return true;
        }
        if ("GET".equals(method) && uri.matches("^/api/students/\\d+/transcript$")) {
            return true;
        }
        if ("/api/enrollments".equals(uri) && ("GET".equals(method) || "POST".equals(method))) {
            return true;
        }
        return "DELETE".equals(method) && uri.matches("^/api/enrollments/\\d+$");
    }
}
