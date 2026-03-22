package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.SecurityContext;
import com.nova.authorized.auth.TokenInfo;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUpdateRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.vo.DeptUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import com.nova.authorized.enums.DeptStatus;
import com.nova.authorized.service.DeptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "部门管理")
@RestController
@RequestMapping(value = "/dept")
public class DeptController {

    private final DeptService deptService;
    private final SecurityContext securityContext;

    public DeptController(DeptService deptService, SecurityContext securityContext) {
        this.deptService = deptService;
        this.securityContext = securityContext;
    }

    @Operation(summary = "创建部门")
    @PostMapping
    public void create(@RequestBody @Valid DeptCreateRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新部门")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody @Valid DeptUpdateRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.update(principal.getTenantId(), id, request);
    }

    @Operation(summary = "分页查询部门")
    @GetMapping
    public IPage<DeptVO> pageList(DeptQueryRequest request, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.deptService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "树形查询部门")
    @GetMapping("/list")
    public List<DeptVO> list(DeptQueryRequest request) {
        return this.deptService.list(request);
    }

    @Operation(summary = "部门详情")
    @GetMapping("/{id}")
    public DeptVO getDetailById(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.deptService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查部门编码是否存在")
    @GetMapping("/exists/code")
    public boolean checkCodeExists(@RequestParam(name = "deptId", required = false) Long deptId,
                                   @RequestParam(name = "code") String code) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.deptService.checkCodeExists(principal.getTenantId(), deptId, code);
    }

    @Operation(summary = "启用部门")
    @PutMapping("/{id}/enable")
    public void enable(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.changeStatus(principal.getTenantId(), id, DeptStatus.ACTIVE);
    }

    @Operation(summary = "禁用部门")
    @PutMapping("/{id}/disable")
    public void disable(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.changeStatus(principal.getTenantId(), id, DeptStatus.DISABLED);
    }

    // ===== 部门成员管理 =====

    @Operation(summary = "添加部门成员")
    @PostMapping("/{id}/member")
    public void addMember(@PathVariable Long id, @RequestBody List<Long> userIdList) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.addMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "移除部门成员")
    @PutMapping("/{id}/member/remove")
    public void removeMember(@PathVariable Long id, @RequestBody List<Long> userIdList) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.deptService.removeMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "查询部门成员")
    @GetMapping("/{id}/member")
    public IPage<DeptUserDetailVO> pageMemberList(@PathVariable Long id,
                                                   DeptUserQueryRequest request, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.deptService.pageMemberList(principal.getTenantId(), id, request, apiPageParam);
    }
}
