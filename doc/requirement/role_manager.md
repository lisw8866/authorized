# 角色与权限管理需求文档

## 文档概述

本文档描述了 Authorized 系统的角色与权限管理功能需求。角色与权限是 RBAC 权限模型的核心模块，涉及角色定义、权限定义、角色-权限绑定、用户-角色绑定、权限校验等。

## 项目背景

> Authorized 是一个基于 Spring Boot 3 的多租户 RBAC 权限管理系统。项目背景详见 [用户管理需求文档](user_manager.md)。

本系统采用 **RBAC（基于角色的访问控制）** 模型：

```
用户 → 角色 → 权限
```

- **权限（Permission）**：系统中最细粒度的访问控制单元，如 `role:create`、`member:query`
- **角色（Role）**：一组权限的集合，分配给用户后，用户即拥有该角色下的所有权限
- **用户-角色绑定**：用户通过绑定角色获得权限，一个用户在同一租户内可绑定多个角色

## 状态定义

> 设计原则：系统不提供"删除"操作，所有实体通过状态管理生命周期。禁用的实体可随时恢复，保留完整历史数据用于审计。

### 角色类型 (`RoleScope`)

| 值 | 名称 | 管理者 | 说明 |
|---|------|--------|------|
| `PLATFORM` | 平台角色 | 平台超管 | 管理平台级资源（租户、平台用户、权限定义） |
| `TENANT` | 租户角色 | 租户管理员 | 管理租户内资源（成员、部门、租户角色） |
| `DEPARTMENT` | 部门角色 | 租户管理员 | 管理部门内资源（部门成员、部门设置） |
| `PROJECT` | 项目角色 | 租户/项目管理员 | 管理项目内资源（预留） |

> 角色类型决定角色可以绑定哪些作用域的权限，以及角色可以分配给哪个层面的用户。
>
> **约束关系**：角色类型（`scope_type`）与可绑定的权限作用域（`Permission.scope_type`）一一对应。

### 角色状态 (`RoleStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `DISABLED` | 禁用 | `ACTIVE` | 管理员手动停用 |
| 1 | `ACTIVE` | 正常启用 | — | 管理员创建 / 启用 |

**状态转换**：
```
ACTIVE   ↔ DISABLED （管理员停用 / 启用）
```

> 内置角色（`is_built_in = 1`）不建议禁用，因为系统核心功能可能依赖内置角色的权限。

### 权限状态 (`PermissionStatus`)

| 值 | 名称 | 描述 | 触发方式 |
|---|------|------|---------|
| 1 | `ACTIVE` | 正常 | 管理员创建 |
| 2 | `DISABLED` | 禁用 | 管理员手动停用 |
| 9 | `DEPRECATED` | 弃用 | 管理员标记为过时，不再推荐使用 |

**状态转换**：
```
ACTIVE    → DISABLED  （管理员手动停用）
ACTIVE    → DEPRECATED（管理员标记弃用）
DISABLED  → ACTIVE    （管理员手动启用）
DEPRECATED → ACTIVE   （管理员恢复）
```

> `DEPRECATED` 与 `DISABLED` 的区别：`DISABLED` 是临时停用，`DEPRECATED` 表示该权限已被废弃（如旧版 API），建议新角色不再绑定，但已有绑定不受影响。

## 核心概念

### 1. 权限（Permission）

权限是系统中最细粒度的访问控制单元。

- **权限编码**：全局唯一，格式为 `资源:操作`，如 `role:create`、`member:query`、`tenant:enable`
- **作用域（scope_type）**：权限的适用范围，决定该权限在哪个层面生效
  - `PLATFORM` — 平台级权限，仅平台管理员使用（如 `user:create`、`tenant:create`）
  - `TENANT` — 租户级权限，租户管理员使用（如 `member:create`、`member:query`）
  - `DEPARTMENT` — 部门级权限（预留）
  - `PROJECT` — 项目级权限（预留）
- **权限是平台级资源**：由平台管理员统一维护，所有租户共享同一套权限定义

### 2. 角色（Role）

角色是一组权限的集合，简化权限分配和管理。

- **角色归属租户**：每个角色都属于一个租户（`tenant_id`），平台角色属于平台租户
- **角色类型**：角色有作用域分类（`scope_type`），决定可绑定的权限范围和可分配的用户层面
- **角色编码**：租户内唯一（`tenant_id + code` 联合唯一）
- **角色模板**：内置角色通过引用角色模板（`template_id`）获取权限，避免每个租户重复绑定
- **自定义角色**：不引用模板，直接在 `sys_role_permission` 中绑定权限
- **类型与权限的约束**：角色只能绑定与其 `scope_type` 相同的权限

```
角色 scope_type  →  可绑定的权限 scope_type
────────────────────────────────────────────
PLATFORM        →  PLATFORM
TENANT          →  TENANT
DEPARTMENT      →  DEPARTMENT
PROJECT         →  PROJECT
```

#### 角色模板机制

> **设计目标**：解决多租户场景下内置角色权限绑定的数据膨胀问题。

传统方式下，每创建一个租户就需要创建内置角色并逐一绑定权限，导致 `sys_role_permission` 数据随租户数线性增长。角色模板机制将权限绑定集中存储在模板层，租户角色仅引用模板即可继承权限。

```
传统方式（数据膨胀）：
  租户A: TENANT_ADMIN → sys_role_permission × 20
  租户B: TENANT_ADMIN → sys_role_permission × 20  ← 重复
  租户C: TENANT_ADMIN → sys_role_permission × 20  ← 重复

模板方式（权限绑定只存一份）：
  sys_role_template(TENANT_ADMIN) → sys_role_template_permission × 20  ← 全局一份
  租户A: TENANT_ADMIN → template_id 引用模板
  租户B: TENANT_ADMIN → template_id 引用模板
  租户C: TENANT_ADMIN → template_id 引用模板
```

**权限解析规则**：
```
用户最终权限 = 所有绑定角色的权限并集

单个角色的权限 = 引用模板的权限（如有 template_id）
              + sys_role_permission 中直接绑定的权限（自定义角色）
```

- **内置角色**（`is_built_in = 1`）：必须引用模板，不可直接绑定权限
- **自定义角色**（`is_built_in = 0`）：不引用模板，直接绑定权限

### 3. 权限校验机制

系统通过 Spring Security + 自定义 `RbacService` 实现权限校验：

1. 用户登录后，系统加载该用户在当前租户内所有角色的权限编码
2. **权限来源合并**：对于引用模板的角色，从 `sys_role_template_permission` 加载模板权限；对于自定义角色，从 `sys_role_permission` 加载权限。两者取并集
3. 权限编码被映射为 Spring Security 的 `GrantedAuthority`（格式：`AUTHORIZE_{code}`）
4. Controller 方法上通过 `@PreAuthorize("@rbacService.hasPermission('role:create')")` 注解声明所需权限
5. Spring Security 在请求到达方法前校验用户是否拥有对应权限

## 功能需求

### 1. 权限定义管理

> 权限是平台级资源，由平台管理员统一维护。

#### 1.1 权限创建
- **功能描述**：平台管理员创建新权限
- **输入参数**：
  - 资源（resource）：如 `user`、`member`、`role`、`tenant`
  - 操作（action）：如 `create`、`update`、`query`、`enable`、`disable`
  - 作用域（scope_type）：`PLATFORM` / `TENANT` / `DEPARTMENT` / `PROJECT`
  - 描述（可选）
- **业务规则**：
  - 权限编码自动生成，格式为 `{resource}:{action}`（如 `role:create`），全局唯一
  - 作用域决定该权限适用于哪个层面
  - 创建后状态默认为 `ACTIVE`
- **权限要求**：`permission:create`（平台级权限）
- **API接口**：`POST /internal/permission`

#### 1.2 权限更新
- **功能描述**：更新权限信息
- **可更新字段**：
  - 描述
- **业务规则**：
  - 权限编码、资源、操作、作用域创建后不可修改（因为被角色引用）
- **权限要求**：`permission:update`（平台级权限）
- **API接口**：`PUT /internal/permission/{id}` (待实现，当前无路径变量)

#### 1.3 权限状态管理
- **状态转换接口**：
  - 禁用：`PUT /internal/permission/{id}/disable`（将 ACTIVE → DISABLED，需`permission:disable`权限）
  - 启用：`PUT /internal/permission/{id}/enable`（将 DISABLED/DEPRECATED → ACTIVE，需`permission:enable`权限）
- **业务规则**：
  - 权限被禁用后，已绑定该权限的角色不会立即失去权限（权限校验在请求时实时查询）
  - `DEPRECATED` 权限不推荐新角色绑定，但已有绑定仍生效
  - 内置权限不建议禁用

#### 1.4 权限查询
- **分页查询**：`GET /internal/permission`（需`permission:query`权限）
  - 查询条件：编码、作用域、状态
  - 非平台超管只能查看非 `PLATFORM` 作用域的权限
- **列表查询**：`GET /internal/permission/list`（需`permission:query`权限，不分页）
- **编码唯一性校验**：`GET /internal/permission/exists/code?code=xxx`（需`permission:query`权限）

### 2. 角色定义管理

#### 2.1 角色创建
- **功能描述**：创建新角色
- **输入参数**：
  - 角色编码（code，租户内唯一）
  - 角色名称（name）
  - 角色类型（scope_type）：`TENANT` / `DEPARTMENT` / `PROJECT`
  - 模板ID（template_id，可选，引用角色模板则自动继承模板权限）
  - 初始权限ID列表（可选，仅自定义角色可用）
- **业务规则**：
  - 角色编码在租户内唯一
  - 创建后状态默认为 `ACTIVE`
  - 非平台超管只能创建本租户的角色
  - 非平台超管不能创建 `PLATFORM` 类型的角色
  - 引用模板的角色不可同时直接绑定权限（内置角色由模板管理权限）
  - 直接绑定权限时，权限 `scope_type` 必须与角色 `scope_type` 一致
- **权限要求**：`role:create`（租户级权限）
- **API接口**：`POST /role`

#### 2.2 角色更新
- **功能描述**：更新角色信息
- **可更新字段**：
  - 角色名称
- **业务规则**：
  - 角色编码创建后不可修改
  - 内置角色的编码和名称不可修改
- **权限要求**：`role:update`（租户级权限）
- **API接口**：`PUT /role/{id}` (待实现)

#### 2.3 角色状态管理
- **状态转换接口**：
  - 禁用：`PUT /role/{roleId}/disable`（将 ACTIVE → DISABLED，需`role:disable`权限）
  - 启用：`PUT /role/{roleId}/enable`（将 DISABLED → ACTIVE，需`role:enable`权限）
- **业务规则**：
  - 角色被禁用后，绑定该角色的用户不会立即失去权限（权限校验在请求时实时查询）
  - 内置角色不建议禁用

#### 2.4 角色查询
- **分页查询**：`GET /role`（需`role:query`权限）
  - 查询条件：编码、名称、状态、类型（scope_type）
  - 非平台超管只能查看本租户的角色
- **列表查询**：`GET /role/list`（需`role:query`权限，不分页）
- **编码唯一性校验**：`GET /role/exists/code?code=xxx`（需`role:query`权限）

### 3. 角色-权限绑定

#### 3.1 权限绑定
- **功能描述**：为自定义角色绑定权限（内置角色通过模板管理权限，不可直接绑定）
- **API接口**：`POST /role/{roleId}/permission`（请求体包含 `permissionId` 列表，需`role:permission-bind`权限）
- **业务规则**：
  - 仅自定义角色（`template_id` 为空且 `is_built_in = 0`）可绑定权限
  - 内置角色（引用模板）不可直接绑定权限，需通过模板管理
  - 权限必须存在且状态为 `ACTIVE`（`DEPRECATED` 和 `DISABLED` 的权限不可绑定）
  - 不可重复绑定同一权限
  - 绑定的权限 `scope_type` 必须与角色的 `scope_type` 一致
  - 非平台超管只能操作非 `PLATFORM` 类型的角色

#### 3.2 权限解绑
- **功能描述**：解除角色的权限绑定
- **API接口**：`PUT /role/{roleId}/permission/unbind`（请求体包含 `permissionId` 列表，需`role:permission-unbind`权限）
- **业务规则**：
  - 解绑后，绑定该角色的用户将立即失去该权限
  - 不限制最小权限数量（允许角色没有任何权限）

#### 3.3 查询角色权限
- **API接口**：`GET /role/{roleId}/permission`（需`role:query`权限）
- **返回信息**：该角色的权限列表（如引用模板，返回模板权限；如为自定义角色，返回直接绑定的权限）

### 4. 角色模板管理

> 角色模板是平台级资源，由平台管理员维护。模板定义了内置角色的标准权限集合。

#### 4.1 模板创建
- **功能描述**：创建角色模板
- **输入参数**：
  - 模板编码（code，全局唯一）
  - 模板名称（name）
  - 角色类型（scope_type）：`PLATFORM` / `TENANT` / `DEPARTMENT` / `PROJECT`
  - 初始权限ID列表
- **业务规则**：
  - 模板编码全局唯一
  - 绑定的权限 `scope_type` 必须与模板 `scope_type` 一致
- **权限要求**：`role-template:create`（平台级权限）
- **API接口**：`POST /internal/role-template`

#### 4.2 模板更新
- **功能描述**：更新角色模板信息
- **可更新字段**：模板名称
- **权限要求**：`role-template:update`（平台级权限）
- **API接口**：`PUT /internal/role-template/{id}`

#### 4.3 模板权限管理
- **绑定权限**：`POST /internal/role-template/{id}/permission`（需`role-template:permission-bind`权限）
- **解绑权限**：`PUT /internal/role-template/{id}/permission/unbind`（需`role-template:permission-unbind`权限）
- **查询权限**：`GET /internal/role-template/{id}/permission`（需`role-template:query`权限）
- **业务规则**：
  - 修改模板权限后，所有引用该模板的角色立即生效（实时查询，无缓存）

#### 4.4 模板查询
- **分页查询**：`GET /internal/role-template`（需`role-template:query`权限）
- **列表查询**：`GET /internal/role-template/list`（需`role-template:query`权限）

### 5. 用户-角色绑定

> 用户-角色绑定的操作接口定义在 [用户管理需求文档](user_manager.md) 的 `/member/{userId}/role` 系列接口中。本节仅描述业务规则。

#### 5.1 业务规则
- 一个用户在同一租户内可绑定多个角色
- 角色必须属于当前租户
- 不可重复绑定同一角色
- 用户最终权限 = 所绑定角色的权限并集（包含模板继承的权限）
- 角色解绑不影响用户的其他角色

## 非功能需求

### 1. 性能要求
- 权限校验时间：< 50ms（含数据库查询）
- 角色列表查询响应时间：< 200ms（1000 条记录内）

### 2. 安全性要求
- 非平台超管不能查看或操作其他租户的角色和平台级权限
- 禁用角色/权限后立即生效（实时查询，无缓存）
- 敏感操作需记录审计日志

## 数据模型

### 核心数据表

#### 1. 权限表 (`sys_permission`)

> 平台级资源表，存储系统所有权限定义。权限不区分租户，全局共享。

```sql
CREATE TABLE sys_permission (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code        VARCHAR(128) NOT NULL COMMENT '权限编码（全局唯一，格式：资源:操作）',
    resource    VARCHAR(64)  NOT NULL COMMENT '资源名称',
    action      VARCHAR(64)  NOT NULL COMMENT '操作名称',
    scope_type  VARCHAR(32)  NOT NULL COMMENT '权限适用作用域（PLATFORM/TENANT/DEPARTMENT/PROJECT）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1=ACTIVE,2=DISABLED,9=DEPRECATED',
    description VARCHAR(255) DEFAULT NULL COMMENT '权限描述',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT       DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_code (code),
    KEY idx_scope_type (scope_type)
)
```

#### 2. 角色模板表 (`sys_role_template`)

> 平台级资源表，存储角色模板定义。模板定义了内置角色的标准权限集合，避免每个租户重复绑定权限。

```sql
CREATE TABLE sys_role_template (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code        VARCHAR(64)  NOT NULL COMMENT '模板编码（全局唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '模板名称',
    scope_type  VARCHAR(32)  NOT NULL COMMENT '角色类型（PLATFORM/TENANT/DEPARTMENT/PROJECT）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=DISABLED,1=ACTIVE',
    description VARCHAR(255) DEFAULT NULL COMMENT '模板描述',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT       DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_code (code),
    KEY idx_scope_type (scope_type)
)
```

#### 3. 角色表 (`sys_role`)

> 角色属于租户，`tenant_id` 指向所属租户。内置角色通过 `template_id` 引用模板获取权限，自定义角色通过 `sys_role_permission` 直接绑定权限。

```sql
CREATE TABLE sys_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT      NOT NULL COMMENT '所属租户ID（平台角色为平台租户ID）',
    code        VARCHAR(64) NOT NULL COMMENT '角色编码（租户内唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '角色名称',
    scope_type  VARCHAR(32) NOT NULL COMMENT '角色类型（PLATFORM/TENANT/DEPARTMENT/PROJECT）',
    template_id BIGINT      DEFAULT NULL COMMENT '引用的角色模板ID（内置角色必填，自定义角色为空）',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态: 0=DISABLED,1=ACTIVE',
    is_built_in TINYINT     NOT NULL DEFAULT 0 COMMENT '是否系统内置角色（1=内置，不可修改编码/删除）',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT      DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT      DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_role_code (tenant_id, code),
    KEY idx_tenant (tenant_id),
    KEY idx_scope_type (scope_type),
    KEY idx_template (template_id)
)
```

> **`template_id` 约束**：引用模板的角色（`template_id` 非空）不允许在 `sys_role_permission` 中直接绑定权限，权限完全由模板管理。自定义角色（`template_id` 为空）通过 `sys_role_permission` 直接绑定。

#### 4. 角色模板-权限关联表 (`sys_role_template_permission`)

> 存储角色模板的权限绑定关系。模板的权限绑定是全局唯一的，所有引用该模板的角色共享这些权限。

```sql
CREATE TABLE sys_role_template_permission (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    template_id   BIGINT NOT NULL COMMENT '角色模板ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by    BIGINT DEFAULT NULL COMMENT '创建人ID',
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by    BIGINT DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uq_template_permission (template_id, permission_id),
    KEY idx_template_id (template_id),
    KEY idx_permission_id (permission_id)
)
```

#### 5. 角色-权限关联表 (`sys_role_permission`)

> 仅用于自定义角色（`template_id` 为空）的直接权限绑定。内置角色通过模板管理权限，不使用此表。

```sql
CREATE TABLE sys_role_permission (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    role_id       BIGINT NOT NULL COMMENT '角色ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by    BIGINT DEFAULT NULL COMMENT '创建人ID',
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by    BIGINT DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uq_role_permission (role_id, permission_id),
    KEY idx_role_id (role_id),
    KEY idx_permission_id (permission_id)
)
```

#### 6. 用户-角色关联表 (`sys_user_role`)

> 此表已在 [用户管理需求文档](user_manager.md) 中定义，此处不再重复。

### 数据关系

```
权限定义层（平台级，全局一份）：
  sys_permission  ← 全局权限定义
  sys_role_template → sys_role_template_permission → sys_permission  ← 模板与权限绑定

角色实例层（租户级）：
  sys_role.template_id → sys_role_template  ← 内置角色引用模板
  sys_role → sys_role_permission → sys_permission  ← 自定义角色直接绑定

用户绑定层（租户级）：
  sys_user → sys_user_role → sys_role  ← 用户绑定角色

权限校验链路：
  sys_user → sys_user_role → sys_role
    ├→ [有 template_id] → sys_role_template → sys_role_template_permission → sys_permission
    └→ [无 template_id] → sys_role_permission → sys_permission
    → 合并所有权限 code → GrantedAuthority → @PreAuthorize 校验
```

## 权限设计

### 权限编码规范

- 格式：`{resource}:{action}`
- 全局唯一
- 示例：

| 资源 | 操作 | 权限编码 | 作用域 |
|------|------|---------|--------|
| 用户 | 创建 | `user:create` | PLATFORM |
| 用户 | 更新 | `user:update` | PLATFORM |
| 用户 | 查询 | `user:query` | PLATFORM |
| 用户 | 查看 | `user:view` | PLATFORM |
| 用户 | 禁用 | `user:disable` | PLATFORM |
| 用户 | 启用 | `user:enable` | PLATFORM |
| 成员 | 创建 | `member:create` | TENANT |
| 成员 | 更新 | `member:update` | TENANT |
| 成员 | 查询 | `member:query` | TENANT |
| 成员 | 查看 | `member:view` | TENANT |
| 成员 | 禁用 | `member:disable` | TENANT |
| 成员 | 启用 | `member:enable` | TENANT |
| 成员 | 角色绑定 | `member:role-bind` | TENANT |
| 成员 | 角色解绑 | `member:role-unbind` | TENANT |
| 成员 | 角色查询 | `member:role-query` | TENANT |
| 角色 | 创建 | `role:create` | TENANT |
| 角色 | 更新 | `role:update` | TENANT |
| 角色 | 查询 | `role:query` | TENANT |
| 角色 | 禁用 | `role:disable` | TENANT |
| 角色 | 启用 | `role:enable` | TENANT |
| 角色 | 权限绑定 | `role:permission-bind` | TENANT |
| 角色 | 权限解绑 | `role:permission-unbind` | TENANT |
| 权限 | 创建 | `permission:create` | PLATFORM |
| 权限 | 更新 | `permission:update` | PLATFORM |
| 权限 | 查询 | `permission:query` | PLATFORM |
| 权限 | 禁用 | `permission:disable` | PLATFORM |
| 权限 | 启用 | `permission:enable` | PLATFORM |
| 角色模板 | 创建 | `role-template:create` | PLATFORM |
| 角色模板 | 更新 | `role-template:update` | PLATFORM |
| 角色模板 | 查询 | `role-template:query` | PLATFORM |
| 角色模板 | 权限绑定 | `role-template:permission-bind` | PLATFORM |
| 角色模板 | 权限解绑 | `role-template:permission-unbind` | PLATFORM |
| 部门成员 | 查询 | `dept-member:query` | DEPARTMENT |
| 部门成员 | 添加 | `dept-member:add` | DEPARTMENT |
| 部门成员 | 移除 | `dept-member:remove` | DEPARTMENT |
| 部门成员 | 角色绑定 | `dept-member:role-bind` | DEPARTMENT |
| 部门成员 | 角色解绑 | `dept-member:role-unbind` | DEPARTMENT |
| 部门 | 创建 | `dept:create` | TENANT |
| 部门 | 更新 | `dept:update` | TENANT |
| 部门 | 查询 | `dept:query` | TENANT |
| 部门 | 禁用 | `dept:disable` | TENANT |
| 部门 | 启用 | `dept:enable` | TENANT |
| 工作空间 | 创建 | `workspace:create` | TENANT |
| 工作空间 | 更新 | `workspace:update` | TENANT |
| 工作空间 | 查询 | `workspace:query` | TENANT |
| 工作空间 | 启用 | `workspace:enable` | TENANT |
| 工作空间 | 禁用 | `workspace:disable` | TENANT |
| 工作空间 | 归档 | `workspace:archive` | TENANT |
| 工作空间成员 | 查询 | `workspace-member:query` | PROJECT |
| 工作空间成员 | 添加 | `workspace-member:add` | PROJECT |
| 工作空间成员 | 移除 | `workspace-member:remove` | PROJECT |
| 工作空间成员 | 角色绑定 | `workspace-member:role-bind` | PROJECT |
| 工作空间成员 | 角色解绑 | `workspace-member:role-unbind` | PROJECT |

### 内置角色模板

> 内置角色通过角色模板管理权限。租户创建时自动引用对应模板创建角色实例。

#### 模板定义

| 模板编码 | 类型 | 说明 |
|---------|------|------|
| `PLATFORM_ADMIN` | PLATFORM | 拥有所有 PLATFORM 作用域权限 |
| `TENANT_ADMIN` | TENANT | 拥有所有 TENANT 作用域权限（含 `dept:*` 部门管理权限） |
| `MEMBER` | TENANT | 租户内默认角色，拥有基础 TENANT 权限 |
| `DEPT_MANAGER` | DEPARTMENT | 拥有 `dept-member:*` 部门成员管理权限 |
| `DEPT_MEMBER` | DEPARTMENT | 部门内基础角色，拥有 `dept-member:query` |
| `PROJECT_MANAGER` | PROJECT | 拥有 `workspace-member:*` 工作空间成员管理权限 |
| `PROJECT_MEMBER` | PROJECT | 工作空间内基础角色，拥有 `workspace-member:query` |

#### 租户创建时的角色初始化

```
创建租户 → 为该租户创建以下角色实例（引用内置模板）：
  sys_role(tenant_id=新租户, code=TENANT_ADMIN, template_id=TENANT_ADMIN模板)
  sys_role(tenant_id=新租户, code=MEMBER, template_id=MEMBER模板)
  sys_role(tenant_id=新租户, code=DEPT_MANAGER, template_id=DEPT_MANAGER模板)
  sys_role(tenant_id=新租户, code=DEPT_MEMBER, template_id=DEPT_MEMBER模板)
  sys_role(tenant_id=新租户, code=PROJECT_MANAGER, template_id=PROJECT_MANAGER模板)
  sys_role(tenant_id=新租户, code=PROJECT_MEMBER, template_id=PROJECT_MEMBER模板)
```

> 自定义角色由租户管理员按需创建，不引用模板，直接在 `sys_role_permission` 中绑定权限。

## API 设计

### 权限管理接口 (`/internal/permission`)

> 权限是平台级资源，接口路径以 `/internal/` 开头。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/internal/permission` | 创建权限 | `permission:create` |
| PUT | `/internal/permission/{id}` | 更新权限 | `permission:update` |
| GET | `/internal/permission` | 分页查询权限 | `permission:query` |
| GET | `/internal/permission/list` | 列表查询权限（不分页） | `permission:query` |
| GET | `/internal/permission/exists/code` | 检查编码存在 | `permission:query` |
| PUT | `/internal/permission/{id}/enable` | 启用权限 | `permission:enable` |
| PUT | `/internal/permission/{id}/disable` | 禁用权限 | `permission:disable` |
| GET | `/internal/permission/role/{roleId}/list` | 查询角色可绑定的权限列表（按 scope_type 过滤） | `permission:query` |

### 角色模板管理接口 (`/internal/role-template`)

> 角色模板是平台级资源，由平台管理员维护。接口路径以 `/internal/` 开头。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/internal/role-template` | 创建角色模板 | `role-template:create` |
| PUT | `/internal/role-template/{id}` | 更新角色模板 | `role-template:update` |
| GET | `/internal/role-template` | 分页查询角色模板 | `role-template:query` |
| GET | `/internal/role-template/list` | 列表查询角色模板（不分页） | `role-template:query` |
| GET | `/internal/role-template/{id}/permission` | 查询模板权限 | `role-template:query` |
| POST | `/internal/role-template/{id}/permission` | 绑定模板权限 | `role-template:permission-bind` |
| PUT | `/internal/role-template/{id}/permission/unbind` | 解绑模板权限 | `role-template:permission-unbind` |

### 角色管理接口 (`/role`)

> 租户管理员操作本租户内的角色，`tenantId` 从当前 Token 中获取，无需在路径中传递。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/role` | 创建角色 | `role:create` |
| PUT | `/role/{id}` | 更新角色 | `role:update` |
| GET | `/role` | 分页查询角色 | `role:query` |
| GET | `/role/list` | 列表查询角色（不分页） | `role:query` |
| GET | `/role/exists/code` | 检查编码存在 | `role:query` |
| PUT | `/role/{roleId}/enable` | 启用角色 | `role:enable` |
| PUT | `/role/{roleId}/disable` | 禁用角色 | `role:disable` |
| GET | `/role/{roleId}/permission` | 查询角色权限 | `role:query` |
| POST | `/role/{roleId}/permission` | 绑定权限（仅自定义角色） | `role:permission-bind` |
| PUT | `/role/{roleId}/permission/unbind` | 解绑权限（仅自定义角色） | `role:permission-unbind` |

## 功能实现状态

> 图例：✅ 已实现 · ⬜ 未实现 · ⚠️ 部分实现（路径/行为与文档不一致）
>
> 优先级：🔴 高 · 🟡 中 · 🟢 低 · 🔵 依赖基础设施

### 权限管理接口 (`/internal/permission`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/internal/permission` | 创建权限 | ✅ 已实现 | — |
| PUT | `/internal/permission` | 更新权限 | ⚠️ 缺少路径变量 `{id}` | 🟡 中 |
| GET | `/internal/permission` | 分页查询权限 | ✅ 已实现 | — |
| GET | `/internal/permission/list` | 列表查询权限 | ✅ 已实现 | — |
| GET | `/internal/permission/exists/code` | 检查编码存在 | ✅ 已实现 | — |
| PUT | `/internal/permission/{id}/enable` | 启用权限 | ✅ 已实现 | — |
| PUT | `/internal/permission/{id}/disable` | 禁用权限 | ✅ 已实现 | — |
| GET | `/internal/permission/role/{roleId}/list` | 查询角色可用权限 | ✅ 已实现 | — |

### 角色管理接口 (`/role`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/role` | 创建角色 | ✅ 已实现 | — |
| PUT | `/role` | 更新角色 | ⚠️ 缺少路径变量 `{id}` | 🟡 中 |
| GET | `/role` | 分页查询角色 | ✅ 已实现 | — |
| GET | `/role/list` | 列表查询角色 | ✅ 已实现 | — |
| GET | `/role/exists/code` | 检查编码存在 | ✅ 已实现 | — |
| PUT | `/role/{roleId}/enable` | 启用角色 | ✅ 已实现 | — |
| PUT | `/role/{roleId}/disable` | 禁用角色 | ✅ 已实现 | — |
| GET | `/role/{roleId}/permission` | 查询角色权限 | ✅ 已实现 | — |
| POST | `/role/{roleId}/permission` | 绑定权限 | ✅ 已实现 | — |
| DELETE | `/role/{roleId}/permission` | 解绑权限 | ✅ 已实现 | — |

### 角色模板管理接口 (`/internal/role-template`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/internal/role-template` | 创建角色模板 | ⬜ 未实现 | 🔴 高 |
| PUT | `/internal/role-template/{id}` | 更新角色模板 | ⬜ 未实现 | 🔴 高 |
| GET | `/internal/role-template` | 分页查询角色模板 | ⬜ 未实现 | 🔴 高 |
| GET | `/internal/role-template/list` | 列表查询角色模板 | ⬜ 未实现 | 🔴 高 |
| GET | `/internal/role-template/{id}/permission` | 查询模板权限 | ⬜ 未实现 | 🔴 高 |
| POST | `/internal/role-template/{id}/permission` | 绑定模板权限 | ⬜ 未实现 | 🔴 高 |
| PUT | `/internal/role-template/{id}/permission/unbind` | 解绑模板权限 | ⬜ 未实现 | 🔴 高 |

### 需修正的已实现接口
> 以下接口已实现但路径与本文档设计不一致：
> 1. ⚠️ `PUT /internal/permission` → 应改为 `PUT /internal/permission/{id}`，增加路径变量
> 2. ⚠️ `PUT /role` → 应改为 `PUT /role/{id}`，增加路径变量
> 3. ⚠️ 角色解绑权限使用 `DELETE` 方法 → 应改为 `PUT /role/{roleId}/permission/unbind`
> 4. ⚠️ `sys_role` 表需新增 `scope_type`、`template_id` 字段
> 5. ⚠️ 需新建 `sys_role_template` 和 `sys_role_template_permission` 表
> 6. ⚠️ 角色权限绑定逻辑需改造：内置角色走模板，自定义角色走直接绑定
> 7. ⚠️ 权限校验（RbacService）需支持模板权限合并查询
> 8. ⚠️ 租户创建流程需改为引用模板创建内置角色

### 待办事项

#### 数据迁移
- [ ] 编写 Flyway 迁移脚本：`sys_role` 新增 `scope_type`、`template_id` 字段，现有数据设默认值（`scope_type='TENANT'`，`template_id=NULL`）
- [ ] 编写 Flyway 迁移脚本：新建 `sys_role_template` 表
- [ ] 编写 Flyway 迁移脚本：新建 `sys_role_template_permission` 表
- [ ] 迁移现有 `sys_role_permission` 数据：已有角色绑定的权限需决定保留为自定义角色还是迁移到模板引用

#### 种子数据
- [ ] 编写内置角色模板种子数据脚本（`PLATFORM_ADMIN`、`TENANT_ADMIN`、`MEMBER`、`DEPT_MANAGER`、`DEPT_MEMBER`）
- [ ] 编写内置模板-权限绑定种子数据脚本（每个模板对应的权限 ID 列表）
- [ ] 种子数据与 DDL 分离管理（Flyway seed data 方式）

#### 其他
- [ ] `project.md` 中部门管理接口路径 `/internal/dept` 需改为 `/dept`（租户管理员操作，不应在 `/internal/` 下）

## 附录

### 错误码定义
| 错误码 | 描述 | 解决方案 |
|--------|------|----------|
| 2001 | 权限编码已存在 | 使用其他编码 |
| 2002 | 角色编码已存在 | 使用其他编码 |
| 2003 | 权限不存在 | 检查权限编码或联系管理员 |
| 2004 | 角色不存在 | 检查角色ID或联系管理员 |
| 2005 | 角色编码不可修改 | 内置角色的编码不可修改 |
| 2006 | 权限已被弃用 | 请使用替代权限 |
| 2007 | 不能操作其他租户的角色 | 只能操作本租户内的角色 |
| 2008 | 无权查看平台级权限 | 仅平台管理员可查看 PLATFORM 作用域权限 |
| 2009 | 权限作用域与角色类型不匹配 | 只能绑定与角色 scope_type 一致的权限 |
| 2010 | 内置角色不可直接绑定权限 | 内置角色的权限由模板管理 |
| 2011 | 角色模板不存在 | 检查模板ID或联系管理员 |
| 2012 | 角色模板编码已存在 | 使用其他编码 |

### 安全规范
1. **租户隔离**
   - 非平台超管只能查看和操作本租户内的角色
   - 非平台超管不能查看 `PLATFORM` 作用域的权限定义
   - 权限绑定操作需校验角色和权限的租户归属一致性

2. **内置资源保护**
   - 内置角色的编码和名称不可修改
   - 内置角色的权限通过模板管理，不可直接绑定/解绑
   - 内置模板的编码和作用域不可修改
   - 内置角色和模板不建议禁用

3. **数据安全**
   - 重要操作（角色创建、权限绑定、权限解绑）需记录审计日志
   - 操作审计日志记录创建人、操作时间、变更内容

---
*文档版本：1.2*
*更新日期：2026-03-21*
*适用系统：Authorized 多租户权限管理系统*
