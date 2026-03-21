package com.nova.authorized.auth;

import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.AuthService;
import com.nova.authorized.entity.dto.user.ChangePasswordRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.service.RegisterService;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "认证管理")
@RestController
@RequestMapping(value = "/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AuthService authService;
    private final JwtProvider jwtProvider;
    private final RegisterService registerService;

    public AuthController(AuthenticationManager authenticationManager, AuthService authService,
                          JwtProvider jwtProvider, RegisterService registerService) {
        this.authenticationManager = authenticationManager;
        this.authService = authService;
        this.jwtProvider = jwtProvider;
        this.registerService = registerService;
    }

    @Operation(summary = "直接登录")
    @PostMapping(value = "/login")
    public LoginResponse login(@RequestBody TenantLoginRequest request) {
        Authentication authentication;
        try {
            authentication = this.authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            throw new com.nova.authorized.exception.BusinessException(5001, "用户名或密码错误");
        }
        AuthUser authUser = (AuthUser) authentication.getPrincipal();

        TenantUserDetailVO vo = this.authService.loadUserTenantDetailById(request.getTenantId(), authUser.getUserId());
        if (vo == null) {
            throw new AccessDeniedException("用户不属于该租户");
        }

        // 查询用户角色列表
        List<String> roles = this.authService.loadRoles(request.getTenantId(), authUser.getUserId());
        String accessToken = this.jwtProvider.generateAccessToken(request.getTenantId(), vo.getId(), vo.getUsername(), roles);
        String refreshToken = this.jwtProvider.generateRefreshToken(request.getTenantId(), vo.getId());

        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTenantId(vo.getTenantId());
        response.setTenantName(vo.getTenantName());
        response.setUserId(vo.getId());
        response.setUsername(vo.getUsername());
        response.setExpiresIn(jwtProvider.getAccessTokenExpireSeconds());
        return response;
    }

    @Operation(summary = "临时登录（双阶段）")
    @PostMapping(value = "/login-temp")
    public LoginTempResponse loginTemp(@RequestBody LoginRequest request) {
        Authentication authentication;
        try {
            authentication = this.authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (BadCredentialsException e) {
            throw new com.nova.authorized.exception.BusinessException(5001, "用户名或密码错误");
        }
        AuthUser authUser = (AuthUser) authentication.getPrincipal();
        List<TenantUserDetailVO> vos = this.authService.loadUserTenantDetailByUserId(authUser.getUserId());
        List<LoginTempResponse.TenantOption> tenantOptions = vos.stream().map(u -> {
            LoginTempResponse.TenantOption option = new LoginTempResponse.TenantOption();
            option.setTenantId(u.getTenantId());
            option.setTenantName(u.getTenantName());
            option.setUsername(u.getUsername());
            return option;
        }).toList();
        LoginTempResponse response = new LoginTempResponse();
        response.setTempToken(this.jwtProvider.generateTempToken(authUser.getUserId()));
        response.setTenants(tenantOptions);
        return response;
    }

    @Operation(summary = "用户注册")
    @PostMapping(value = "/register")
    public void register(@RequestBody @Valid UserRegisterRequest request) {
        this.registerService.register(request);
    }

    @Operation(summary = "选择租户")
    @PostMapping("/select-tenant")
    public LoginResponse selectTenant(@RequestHeader("Authorization") String header, @RequestBody SelectTenantRequest request) {
        String token = header.substring(7);
        Claims claims = this.jwtProvider.parseToken(token);
        if (!"TEMP".equals(claims.get("type"))) {
            throw new BusinessException(5014, "临时Token无效或已过期");
        }
        Long userId = Long.valueOf(claims.getSubject());
        Long tenantId = request.getTenantId();
        TenantUserDetailVO vo = this.authService.loadUserTenantDetailById(tenantId, userId);
        if (vo == null) {
            throw new AccessDeniedException("用户不属于该租户");
        }
        List<String> roles = this.authService.loadRoles(tenantId, userId);
        String accessToken = this.jwtProvider.generateAccessToken(tenantId, userId, vo.getUsername(), roles);
        String refreshToken = this.jwtProvider.generateRefreshToken(tenantId, userId);

        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTenantId(vo.getTenantId());
        response.setTenantName(vo.getTenantName());
        response.setUserId(vo.getId());
        response.setUsername(vo.getUsername());
        response.setExpiresIn(jwtProvider.getAccessTokenExpireSeconds());
        return response;
    }

    @Operation(summary = "获取当前用户信息及权限")
    @GetMapping(value = "/current")
    public AuthCurrentResponse getCurrentLoginUser(@AuthenticationPrincipal AuthUser principal) {
        return this.authService.loadAuthCurrentInfo(principal.getTenantId(), principal.getUserId());
    }

    @Operation(summary = "修改密码")
    @PutMapping(value = "/change-password")
    public void changePassword(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid ChangePasswordRequest request) {
        this.authService.changePassword(principal.getTenantId(), principal.getUserId(), request);
    }

    @Operation(summary = "刷新Token")
    @PostMapping(value = "/refresh-token")
    public LoginResponse refreshToken(@RequestBody RefreshTokenRequest request) {
        return this.authService.refreshToken(request.getRefreshToken());
    }

    @Operation(summary = "登出")
    @PostMapping(value = "/logout")
    public void logout() {
        // 当前阶段：仅客户端侧清理
        // 目标阶段：将 AccessToken 加入 Redis 黑名单
    }
}
