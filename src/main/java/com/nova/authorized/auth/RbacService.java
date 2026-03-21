package com.nova.authorized.auth;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.stream.Stream;

@Service(value = "rbacService")
public class RbacService {

    public boolean hasPermission(String code) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // 防御性编程：处理匿名访问等情况
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        Stream<? extends GrantedAuthority> stream = authentication.getAuthorities().stream();
        String mapped = "AUTHORIZE_" + code;
        return stream.anyMatch(a -> a.getAuthority().equalsIgnoreCase(mapped));
    }

}
