package com.nova.authorized.controller;

import com.nova.authorized.auth.AuthCurrentResponse;
import com.nova.authorized.entity.dto.user.ChangePasswordRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.AuthService;
import com.nova.authorized.service.RegisterService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import com.nova.authorized.auth.AuthUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 内部接口 —— 仅供网关通过 Feign 调用，不对外暴露
 */
@RestController
@RequestMapping("/internal/auth")
public class InternalAuthController {

    private final AuthenticationManager authenticationManager;
    private final AuthService authService;
    private final RegisterService registerService;

    public InternalAuthController(AuthenticationManager authenticationManager,
                                  AuthService authService,
                                  RegisterService registerService) {
        this.authenticationManager = authenticationManager;
        this.authService = authService;
        this.registerService = registerService;
    }

    @PostMapping("/verify-credentials")
    public Map<String, Object> verifyCredentials(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");
        Authentication authentication;
        try {
            authentication = this.authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, password)
            );
        } catch (BadCredentialsException e) {
            throw new BusinessException(5001, "用户名或密码错误");
        }
        AuthUser authUser = (AuthUser) authentication.getPrincipal();
        return Map.of("userId", authUser.getUserId());
    }

    @GetMapping("/users/{userId}/tenants")
    public List<TenantUserDetailVO> getUserTenants(@PathVariable Long userId) {
        return this.authService.loadUserTenantDetailByUserId(userId);
    }

    @GetMapping("/users/{userId}/tenants/{tenantId}/detail")
    public TenantUserDetailVO getTenantDetail(@PathVariable Long userId, @PathVariable Long tenantId) {
        return this.authService.loadUserTenantDetailById(tenantId, userId);
    }

    @GetMapping("/users/{userId}/tenants/{tenantId}/authorities")
    public List<String> getAuthorities(@PathVariable Long userId, @PathVariable Long tenantId) {
        return this.authService.loadAuthorize(tenantId, userId);
    }

    @GetMapping("/current")
    public AuthCurrentResponse getCurrentInfo(@RequestParam Long tenantId, @RequestParam Long userId) {
        return this.authService.loadAuthCurrentInfo(tenantId, userId);
    }

    @PostMapping("/register")
    public void register(@RequestBody UserRegisterRequest request) {
        this.registerService.register(request);
    }

    @PutMapping("/users/{userId}/tenants/{tenantId}/change-password")
    public void changePassword(@PathVariable Long userId, @PathVariable Long tenantId,
                               @RequestBody ChangePasswordRequest request) {
        this.authService.changePassword(tenantId, userId, request);
    }
}
