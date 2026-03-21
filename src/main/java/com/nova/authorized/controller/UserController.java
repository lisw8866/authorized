package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.user.UserQueryRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.entity.dto.user.UserUpdateRequest;
import com.nova.authorized.entity.vo.UserVO;
import com.nova.authorized.enums.UserStatus;
import com.nova.authorized.service.RegisterService;
import com.nova.authorized.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@Tag(name = "平台用户管理")
@RestController
@RequestMapping(value = "/internal/user")
public class UserController {

    private final UserService userService;
    private final RegisterService registerService;

    public UserController(UserService userService, RegisterService registerService) {
        this.userService = userService;
        this.registerService = registerService;
    }

    @Operation(summary = "创建用户")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('user:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid UserRegisterRequest request) {
        this.registerService.register(request);
    }

    @Operation(summary = "更新用户")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('user:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid UserUpdateRequest dto) {
        this.userService.updateById(principal.getTenantId(), dto);
    }

    @Operation(summary = "分页查询用户")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('user:query')")
    public IPage<UserVO> pageList(UserQueryRequest dto, ApiPageParam apiPageParam) {
        return this.userService.pageList(dto, apiPageParam);
    }

    @Operation(summary = "查询用户详情")
    @GetMapping(value = "/detail/{id}")
    @PreAuthorize("@rbacService.hasPermission('user:query')")
    public UserVO getUserDetailById(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "id") Long id) {
        return this.userService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查邮箱是否存在")
    @GetMapping("/exists/email")
    @PreAuthorize("@rbacService.hasPermission('user:query')")
    public boolean checkEmailExists(@RequestParam(name = "userId", required = false) Long userId, @RequestParam(name = "email") String email) {
        return this.userService.checkEmailExists(userId, email);
    }

    @Operation(summary = "检查手机号是否存在")
    @GetMapping("/exists/phone")
    @PreAuthorize("@rbacService.hasPermission('user:query')")
    public boolean checkPhoneExists(@RequestParam(name = "userId", required = false) Long userId, @RequestParam(name = "phone") String phone) {
        return this.userService.checkPhoneExists(userId, phone);
    }

    @Operation(summary = "停用用户")
    @PutMapping(value = "/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('user:disable')")
    public void forbidden(@PathVariable(name = "id") Long id) {
        this.userService.changeStatus(id, UserStatus.DISABLED);
    }

    @Operation(summary = "启用用户")
    @PutMapping(value = "/{id}/enable")
    @PreAuthorize("@rbacService.hasPermission('user:enable')")
    public void enable(@PathVariable(name = "id") Long id) {
        this.userService.changeStatus(id, UserStatus.ACTIVE);
    }

}
