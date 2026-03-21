package com.nova.authorized.auth;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class AuthHolder {

    public static boolean isLoggedIn() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }
        if (auth instanceof AnonymousAuthenticationToken) {
            return false;
        }
        return auth.getPrincipal() instanceof AuthUser;
    }

    public static AuthUser getLoginUser() {
        if (!isLoggedIn()) {
            return null;
        }
        return (AuthUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    public static boolean isPlatformAdmin() {
        AuthUser user = getLoginUser();
        return user != null && user.getScope().equals(AuthScope.PLATFORM.getCode());
    }
}
