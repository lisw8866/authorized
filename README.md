# authorized


① 基础主体（Tenant / User）
② 认证（Login / Token）
③ 角色体系（Role / Permission）
④ 绑定关系（User-Role / Role-Permission）
⑤ Workspace（作用域）
⑥ 权限校验（真正的 RBAC）

1. 第一阶段：租户（Tenant）——一切的根
```
Tenant 接口（Platform 级）
⚠️ 这些接口：
❌ 普通用户不能访问
✅ 只给 PLATFORM_ADMIN

POST   /api/platform/tenants
GET    /api/platform/tenants
GET    /api/platform/tenants/{id}
PUT    /api/platform/tenants/{id}/status
```
2. 第二阶段：用户（User）——但还不谈权限
```
User 接口（Tenant 级）

POST   /api/tenants/{tenantId}/users
GET    /api/tenants/{tenantId}/users
GET    /api/users/{id}
PUT    /api/users/{id}/status

```

3. 第三阶段：认证（Auth）——让系统能“用起来
```
这时候：
    不要做权限判断
    只判断：
    用户是否存在
    是否 ACTIVE
    密码是否正确

POST /api/auth/login
POST /api/auth/logout
GET  /api/auth/me

```
4. 第四阶段：权限基础数据（Role / Permission）
```
Permission（平台级，几乎只读）
    POST /api/platform/permissions
    GET  /api/platform/permissions
Role 接口（Tenant / Platform）
    POST /api/tenants/{tenantId}/roles
    GET  /api/tenants/{tenantId}/roles
    GET  /api/roles/{id}

```

5. 第五阶段：绑定关系（真正的 RBAC 结构）
```
用户绑定角色
    POST /api/users/{userId}/roles
    DELETE /api/users/{userId}/roles/{roleId}
    GET /api/users/{userId}/roles
角色绑定权限
    POST /api/roles/{roleId}/permissions
    GET  /api/roles/{roleId}/permissions

```
6. 第六阶段：Workspace（作用域）
```
POST /api/tenants/{tenantId}/workspaces
GET  /api/tenants/{tenantId}/workspaces

```

7. 权限校验
```
boolean hasPermission(userId, permissionCode, scopeType, scopeId) {
    roles = user.roles
    for role in roles:
        if role.scopeType == scopeType
           && role.scopeId == scopeId
           && role.has(permissionCode):
              return true
    return false
}

```

