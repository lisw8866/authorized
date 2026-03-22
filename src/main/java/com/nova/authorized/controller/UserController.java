package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.SecurityContext;
import com.nova.authorized.auth.TokenInfo;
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
import org.springframework.web.bind.annotation.*;


@Tag(name = "平台用户管理")
@RestController
@RequestMapping(value = "/internal/user")
public class UserController {

    private final UserService userService;
    private final RegisterService registerService;
    private final SecurityContext securityContext;

    public UserController(UserService userService, RegisterService registerService, SecurityContext securityContext) {
        this.userService = userService;
        this.registerService = registerService;
        this.securityContext = securityContext;
    }

    @Operation(summary = "创建用户")
    @PostMapping
    public void create(@RequestBody @Valid UserRegisterRequest request) {
        this.registerService.register(request);
    }

    @Operation(summary = "更新用户")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody @Valid UserUpdateRequest dto) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.userService.updateById(principal.getTenantId(), dto);
    }

    @Operation(summary = "分页查询用户")
    @GetMapping
    public IPage<UserVO> pageList(UserQueryRequest dto, ApiPageParam apiPageParam) {
        return this.userService.pageList(dto, apiPageParam);
    }

    @Operation(summary = "查询用户详情")
    @GetMapping(value = "/detail/{id}")
    public UserVO getUserDetailById(@PathVariable(name = "id") Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.userService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查邮箱是否存在")
    @GetMapping("/exists/email")
    public boolean checkEmailExists(@RequestParam(name = "userId", required = false) Long userId, @RequestParam(name = "email") String email) {
        return this.userService.checkEmailExists(userId, email);
    }

    @Operation(summary = "检查手机号是否存在")
    @GetMapping("/exists/phone")
    public boolean checkPhoneExists(@RequestParam(name = "userId", required = false) Long userId, @RequestParam(name = "phone") String phone) {
        return this.userService.checkPhoneExists(userId, phone);
    }

    @Operation(summary = "停用用户")
    @PutMapping(value = "/{id}/disable")
    public void forbidden(@PathVariable(name = "id") Long id) {
        this.userService.changeStatus(id, UserStatus.DISABLED);
    }

    @Operation(summary = "启用用户")
    @PutMapping(value = "/{id}/enable")
    public void enable(@PathVariable(name = "id") Long id) {
        this.userService.changeStatus(id, UserStatus.ACTIVE);
    }

}
