package com.nova.authorized.auth;

import com.nova.authorized.enums.UserStatus;
import com.nova.authorized.service.AuthService;
import com.nova.authorized.service.UserService;
import com.nova.authorized.entity.po.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

@Service
public class AuthUserDetailsService implements UserDetailsService {

    private final AuthService authService;

    @Autowired
    public AuthUserDetailsService(AuthService authService) {
        this.authService = authService;
    }

    /**
     * AuthController.login()
     *   ↓
     * AuthenticationManager.authenticate(...)
     *   ↓
     * ProviderManager
     *   ↓
     * DaoAuthenticationProvider
     *   ↓
     * AuthUserDetailsService.loadUserByUsername(username)  ← 这里！！！
     *   ↓
     * PasswordEncoder.matches(raw, encoded)
     */
    @Override
    public UserDetails loadUserByUsername(String emailOrPhone) {
        User user = this.authService.loadByEmailOrPhone(emailOrPhone);
        if (user == null) {
            throw new UsernameNotFoundException("User not found with username: " + emailOrPhone);
        }
        if (user.getStatus() != UserStatus.ACTIVE.getCode()) {
            throw new DisabledException("User is not active with username: " + emailOrPhone);
        }
        return new AuthUser(user.getId(), null, null, null, user.getPassword(), Collections.emptyList());
    }

}