package com.starlight.booking.security;

public class UserContext {

    private static final ThreadLocal<AuthenticatedUser> CURRENT_USER = new ThreadLocal<>();

    public record AuthenticatedUser(Long userId, String username, String role) {}

    public static void setCurrentUser(Long userId, String username, String role) {
        CURRENT_USER.set(new AuthenticatedUser(userId, username, role));
    }

    public static AuthenticatedUser getCurrentUser() {
        return CURRENT_USER.get();
    }

    public static Long getUserId() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null ? user.userId() : null;
    }

    public static String getUsername() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null ? user.username() : null;
    }

    public static String getRole() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null ? user.role() : null;
    }

    public static boolean hasUser() {
        return CURRENT_USER.get() != null;
    }

    public static boolean isGuest() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null && "GUEST".equalsIgnoreCase(user.role());
    }

    public static boolean isStaff() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null && "STAFF".equalsIgnoreCase(user.role());
    }

    public static boolean isAdmin() {
        AuthenticatedUser user = CURRENT_USER.get();
        return user != null && "ADMIN".equalsIgnoreCase(user.role());
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
