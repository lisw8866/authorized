package com.nova.authorized.auth;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class AuthHolder {

    public static boolean isPlatformAdmin() {
        return getLoginUser().getScope().equals(AuthScope.PLATFORM.getCode());
    }

    public static boolean isLoggedIn() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        // 未认证
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        // 临时登陆
        if (auth instanceof AnonymousAuthenticationToken) {
            return false;
        }
        // 正式登陆
        return auth.getPrincipal() instanceof AuthUser;
    }

    public static AuthUser getLoginUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            return (AuthUser) auth.getPrincipal();
        }
        throw new RuntimeException("No logged-in user currently detected");
    }
}
