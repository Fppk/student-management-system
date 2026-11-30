package edu.student.system.service;

public final class AuthContext {

    private static final ThreadLocal<AuthService.SessionUser> CURRENT = new ThreadLocal<>();

    public static void set(AuthService.SessionUser user) {
        CURRENT.set(user);
    }

    public static AuthService.SessionUser current() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    private AuthContext() {
    }
}
