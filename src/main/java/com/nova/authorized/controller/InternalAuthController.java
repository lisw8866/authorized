package com.nova.authorized.controller;

import com.nova.authorized.auth.AuthCurrentResponse;
import com.nova.authorized.entity.dto.user.ChangePasswordRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.AuthService;
import com.nova.authorized.service.RegisterService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 内部接口 —— 仅供网关通过 Feign 调用，不对外暴露
 */
@RestController
@RequestMapping("/internal/auth")
public class InternalAuthController {

    private final AuthService authService;
    private final RegisterService registerService;
    private final PasswordEncoder passwordEncoder;

    public InternalAuthController(AuthService authService,
                                  RegisterService registerService,
                                  PasswordEncoder passwordEncoder) {
        this.authService = authService;
        this.registerService = registerService;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/verify-credentials")
    public Map<String, Object> verifyCredentials(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        User user = this.authService.loadByEmailOrPhone(username);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(5001, "用户名或密码错误");
        }
        return Map.of("userId", user.getId());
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
