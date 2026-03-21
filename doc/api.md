# API 接口文档

Base URL: `http://{host}:8080`

所有接口统一响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": ...
}
```

分页接口响应格式：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [...],
    "total": 100,
    "size": 20,
    "current": 1
  }
}
```

认证方式：请求头 `Authorization: Bearer {accessToken}`

---

## 1. 认证管理 `/auth`

### POST /auth/login — 直接登录

**无需认证**

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 邮箱或手机号 |
| password | String | 是 | 密码 |
| tenantId | Long | 是 | 租户ID |

响应体：

| 字段 | 类型 | 说明 |
|------|------|------|
| accessToken | String | 访问令牌（24h 有效） |
| refreshToken | String | 刷新令牌（7d 有效） |
| expiresIn | Long | 访问令牌有效期（秒） |
| tenantId | Long | 租户ID |
| tenantName | String | 租户名称 |
| userId | Long | 平台用户ID |
| username | String | 租户内用户名 |

---

### POST /auth/login-temp — 临时登录（双阶段）

**无需认证**

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 是 | 邮箱或手机号 |
| password | String | 是 | 密码 |

响应体：

| 字段 | 类型 | 说明 |
|------|------|------|
| tempToken | String | 临时令牌（5min 有效） |
| tenants | Array | 用户所属租户列表 |
| tenants[].tenantId | Long | 租户ID |
| tenants[].tenantName | String | 租户名称 |
| tenants[].username | String | 租户内用户名 |

---

### POST /auth/select-tenant — 选择租户

**需要** `ROLE_TEMP_USER` 权限

请求头：`Authorization: Bearer {tempToken}`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| tenantId | Long | 是 | 租户ID |

响应体：同 `POST /auth/login`

---

### GET /auth/current — 获取当前用户信息及权限

**需要认证**

响应体：

| 字段 | 类型 | 说明 |
|------|------|------|
| userId | Long | 平台用户ID |
| tenantId | Long | 租户ID |
| tenantName | String | 租户名称 |
| tenantType | Integer | 租户类型 |
| username | String | 租户内用户名 |
| email | String | 邮箱 |
| phone | String | 手机号 |
| userTenantStatus | Integer | 关联状态（0=未激活 1=正常 2=锁定 3=停用 4=到期） |
| roles | Array\<String\> | 角色编码列表，如 `["ROLE_TENANT_ADMIN"]` |
| permissions | Array\<String\> | 权限编码列表，如 `["member:create", "member:query"]` |

---

### PUT /auth/change-password — 修改密码

**需要认证**

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| oldPassword | String | 是 | 原密码 |
| newPassword | String | 是 | 新密码（至少8位，需含大小写和数字） |

---

### POST /auth/refresh-token — 刷新令牌

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| refreshToken | String | 是 | 刷新令牌 |

响应体：同 `POST /auth/login`

---

### POST /auth/logout — 登出

**需要认证**

---

## 2. 平台用户管理 `/internal/user`

**权限前缀**：`user:*`（平台管理员）

### POST /internal/user — 创建平台用户

**权限**：`user:create`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 否 | 用户名 |
| email | String | 否 | 邮箱（与 phone 至少填一个） |
| phone | String | 否 | 手机号 |
| password | String | 否 | 密码（不填则状态为 INIT） |

---

### PUT /internal/user/{id} — 更新用户

**权限**：`user:update`

路径参数：`id` — 用户ID

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | Long | 是 | 用户ID |
| username | String | 否 | 用户名 |
| email | String | 否 | 邮箱 |
| phone | String | 否 | 手机号 |

---

### GET /internal/user — 分页查询用户

**权限**：`user:query`

查询参数（Query Object 绑定）：

| 字段 | 类型 | 说明 |
|------|------|------|
| userId | Long | 按用户ID筛选 |
| username | String | 按用户名筛选 |
| status | Integer | 按状态筛选 |
| email | String | 邮箱模糊搜索 |
| phone | String | 手机号模糊搜索 |
| current | Long | 当前页码 |
| size | Long | 每页条数 |

---

### GET /internal/user/detail/{id} — 用户详情

**权限**：`user:query`

---

### GET /internal/user/exists/email — 检查邮箱是否存在

**权限**：`user:query`

查询参数：`userId`（可选，排除自身）、`email`（必填）

---

### GET /internal/user/exists/phone — 检查手机号是否存在

**权限**：`user:query`

查询参数：`userId`（可选，排除自身）、`phone`（必填）

---

### PUT /internal/user/{id}/enable — 启用用户

**权限**：`user:enable`

---

### PUT /internal/user/{id}/disable — 停用用户

**权限**：`user:disable`

---

## 3. 租户成员管理 `/member`

**权限前缀**：`member:*`

> 所有接口从 JWT Token 中获取 `tenantId`，无需在请求参数中传递。

### GET /member — 分页查询成员

**权限**：`member:query`

查询参数：

| 字段 | 类型 | 说明 |
|------|------|------|
| userId | Long | 按用户ID筛选 |
| username | String | 按用户名模糊搜索 |
| status | Integer | 按关联状态筛选 |
| current | Long | 当前页码 |
| size | Long | 每页条数 |

响应 records 字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 用户ID |
| tenantId | Long | 租户ID |
| tenantName | String | 租户名称 |
| tenantType | Integer | 租户类型 |
| username | String | 用户名 |
| email | String | 邮箱 |
| phone | String | 手机号 |
| userTenantStatus | Integer | 关联状态 |
| createdAt | String | 创建时间 |
| updatedAt | String | 修改时间 |

---

### GET /member/{userId} — 成员详情

**权限**：`member:query`

---

### POST /member — 添加成员

**权限**：`member:create`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| userId | Long | 是 | 平台用户ID |
| username | String | 是 | 租户内用户名 |
| roleIds | Array\<Long\> | 否 | 初始角色ID列表 |

---

### PUT /member/{userId} — 更新成员

**权限**：`member:update`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | String | 否 | 用户名 |

---

### PUT /member/{userId}/enable — 启用成员

**权限**：`member:enable`

状态变更：INACTIVE/DISABLED/LOCKED → ACTIVE

---

### PUT /member/{userId}/disable — 停用成员

**权限**：`member:disable`

状态变更：ACTIVE → DISABLED

---

### PUT /member/{userId}/unlock — 解锁成员

**权限**：`member:enable`

状态变更：LOCKED → ACTIVE

---

### GET /member/{userId}/role — 查询成员角色

**权限**：`member:role-query`

---

### POST /member/{userId}/role — 绑定角色

**权限**：`member:role-bind`

请求体：`List<Long>` — 角色ID列表

---

### PUT /member/{userId}/role/unbind — 解绑角色

**权限**：`member:role-unbind`

请求体：`List<Long>` — 角色ID列表

---

### GET /member/exists/username — 检查用户名是否存在

**权限**：`member:query`

查询参数：`username`（必填）

---

## 4. 部门管理 `/dept`

**权限前缀**：`dept:*`

### POST /dept — 创建部门

**权限**：`dept:create`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| parentId | Long | 否 | 父部门ID（默认0=根部门） |
| code | String | 是 | 部门编码（租户内唯一） |
| name | String | 是 | 部门名称 |
| sort | Integer | 否 | 排序值 |

---

### PUT /dept/{id} — 更新部门

**权限**：`dept:update`

> code 和 parentId 创建后不可修改

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | String | 是 | 部门名称 |
| description | String | 否 | 部门描述 |
| sortOrder | Integer | 否 | 同级排序号 |

---

### GET /dept — 分页查询部门

**权限**：`dept:query`

查询参数：`code`、`name`、`status`、`parentId` + 分页参数

---

### GET /dept/tree — 树形查询部门

**权限**：`dept:query`

> 仅返回 ACTIVE 状态的部门，按 sort_order 升序

---

### GET /dept/{id} — 部门详情

**权限**：`dept:query`

---

### GET /dept/exists/code — 检查部门编码是否存在

**权限**：`dept:query`

查询参数：`deptId`（可选，排除自身）、`code`（必填）

---

### PUT /dept/{id}/enable — 启用部门

**权限**：`dept:enable`

---

### PUT /dept/{id}/disable — 禁用部门

**权限**：`dept:disable`

---

### POST /dept/{id}/member — 添加部门成员

**权限**：`dept-member:add`

请求体：`List<Long>` — 用户ID列表

---

### PUT /dept/{id}/member/remove — 移除部门成员

**权限**：`dept-member:remove`

请求体：`List<Long>` — 用户ID列表

---

### GET /dept/{id}/member — 查询部门成员

**权限**：`dept-member:query`

---

### POST /dept/{id}/member/{userId}/role — 绑定成员角色

**权限**：`dept-member:role-bind`

请求体：`Long` — 角色ID

---

### PUT /dept/{id}/member/{userId}/role/unbind — 解绑成员角色

**权限**：`dept-member:role-unbind`

请求体：`Long` — 角色ID

---

### GET /dept/{id}/member/{userId}/role — 查询成员角色

**权限**：`dept-member:query`

---

## 5. 角色管理 `/role`

**权限前缀**：`role:*`

### POST /role — 创建角色

**权限**：`role:create`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| code | String | 是 | 角色编码（租户内唯一） |
| name | String | 是 | 角色名称 |
| isBuiltIn | Boolean | 否 | 是否内置角色 |

---

### PUT /role/{id} — 更新角色

**权限**：`role:update`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | Long | 是 | 角色ID |
| code | String | 否 | 角色编码 |
| name | String | 否 | 角色名称 |
| scopeType | String | 否 | 作用域：PLATFORM/TENANT/DEPARTMENT/PROJECT |
| isBuiltIn | Boolean | 否 | 是否内置角色 |

---

### GET /role — 分页查询角色

**权限**：`role:query`

查询参数：`code`、`name`、`status`、`scopeType` + 分页参数

---

### GET /role/list — 角色列表

**权限**：`role:query`

---

### GET /role/exists/code — 检查角色编码是否存在

**权限**：`role:query`

查询参数：`roleId`（可选）、`code`（必填）

---

### PUT /role/{roleId}/enable — 启用角色

**权限**：`role:enable`

---

### PUT /role/{roleId}/disable — 停用角色

**权限**：`role:disable`

---

### GET /role/{roleId}/permission — 查询角色权限列表

**权限**：`role:query`

响应体：`List<Long>` — 权限ID列表

---

### POST /role/{roleId}/permission — 绑定角色权限

**权限**：`role:permission-bind`

请求体：`List<Long>` — 权限ID列表

---

### PUT /role/{roleId}/permission/unbind — 解绑角色权限

**权限**：`role:permission-unbind`

请求体：`List<Long>` — 权限ID列表

---

## 6. 权限管理 `/internal/permission`

**权限前缀**：`permission:*`

### POST /internal/permission — 创建权限

**权限**：`permission:create`

### PUT /internal/permission/{id} — 更新权限

**权限**：`permission:update`

> code、resource、action、scopeType 创建后不可修改

### PUT /internal/permission/{id}/enable — 启用权限

**权限**：`permission:enable`

### PUT /internal/permission/{id}/disable — 停用权限

**权限**：`permission:disable`

### GET /internal/permission — 分页查询权限

**权限**：`permission:query`

查询参数：`code`、`scopeType`、`status` + 分页参数

### GET /internal/permission/list — 权限列表

**权限**：`permission:query`

### GET /internal/permission/exists/code — 检查编码是否存在

**权限**：`permission:query`

查询参数：`code`（必填）

### GET /internal/permission/role/{roleId}/list — 查询角色可绑定权限

**权限**：`permission:query`

---

## 7. 租户管理 `/internal/tenant`

**权限前缀**：`tenant:*`

### POST /internal/tenant — 创建租户

**权限**：`tenant:create`

### PUT /internal/tenant/{id} — 更新租户

**权限**：`tenant:update`

### PUT /internal/tenant/{id}/enable — 启用租户

**权限**：`tenant:enable`

### PUT /internal/tenant/{id}/disable — 停用租户

**权限**：`tenant:disable`

### GET /internal/tenant — 分页查询租户

**权限**：`tenant:query`

### GET /internal/tenant/{id} — 租户详情

**权限**：`tenant:query`

### GET /internal/tenant/exists/code — 检查租户编码是否存在

**权限**：`tenant:query`

查询参数：`tenantId`（可选）、`code`（必填）

---

## 8. 工作空间管理 `/workspace`

**权限前缀**：`workspace:*` / `workspace-member:*`

### POST /workspace — 创建工作空间

**权限**：`workspace:create`

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| code | String | 是 | 编码（租户内唯一） |
| name | String | 是 | 名称 |

---

### PUT /workspace/{id} — 更新工作空间

**权限**：`workspace:update`

> code 创建后不可修改

请求体：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | String | 是 | 名称 |
| description | String | 否 | 描述 |

---

### GET /workspace — 分页查询工作空间

**权限**：`workspace:query`

查询参数：`code`、`name`、`status`、`visibility` + 分页参数

---

### GET /workspace/list — 工作空间列表

**权限**：`workspace:query`

---

### GET /workspace/{id} — 工作空间详情

**权限**：`workspace:query`

---

### GET /workspace/exists/code — 检查编码是否存在

**权限**：`workspace:query`

查询参数：`workspaceId`（可选）、`code`（必填）

---

### PUT /workspace/{id}/enable — 启用

**权限**：`workspace:enable`

### PUT /workspace/{id}/disable — 禁用

**权限**：`workspace:disable`

### PUT /workspace/{id}/archive — 归档

**权限**：`workspace:archive`

---

### POST /workspace/{id}/invite — 邀请加入

**权限**：`workspace-member:add`

请求体：`List<Long>` — 用户ID列表

### POST /workspace/{id}/join — 接受邀请

**需要认证**（必须是被邀请人本人）

### PUT /workspace/{id}/join/decline — 拒绝邀请

**需要认证**（必须是被邀请人本人）

---

### POST /workspace/{id}/member — 添加成员

**权限**：`workspace-member:add`

请求体：`List<Long>` — 用户ID列表

### PUT /workspace/{id}/member/remove — 移除成员

**权限**：`workspace-member:remove`

请求体：`List<Long>` — 用户ID列表

### GET /workspace/{id}/member — 查询成员

**权限**：`workspace-member:query`

---

### POST /workspace/{id}/member/{userId}/role — 绑定成员角色

**权限**：`workspace-member:role-bind`

请求体：`Long` — 角色ID

### PUT /workspace/{id}/member/{userId}/role/unbind — 解绑成员角色

**权限**：`workspace-member:role-unbind`

请求体：`Long` — 角色ID

### GET /workspace/{id}/member/{userId}/role — 查询成员角色

**权限**：`workspace-member:query`

### GET /workspace/{id}/invite — 查询邀请列表

**权限**：`workspace-member:query`

---

## 附录

### 通用状态枚举

**用户状态 UserStatus**：`0=INIT` `1=ACTIVE` `2=DISABLED`

**用户租户关联状态 UserTenantStatus**：`0=INACTIVE` `1=ACTIVE` `2=LOCKED` `3=DISABLED` `4=EXPIRED`

**部门状态 DeptStatus**：`0=DISABLED` `1=ACTIVE`

**工作空间状态 WorkspaceStatus**：`0=DISABLED` `1=ACTIVE` `2=ARCHIVED`

**工作空间可见性 WorkspaceVisibility**：`PUBLIC` `PRIVATE`

**租户类型 TenantType**：`0=PLATFORM` `1=PERSONAL` `2=ORGANIZATION`

### 错误码

| 错误码 | 说明 |
|--------|------|
| 1006 | 用户不存在 |
| 5001 | 用户名或密码错误 |
| 5008 | 原密码错误 |
| 5009 | 密码不符合策略 |
| 5013 | RefreshToken已过期或无效 |
| 5014 | 临时Token无效或已过期 |
