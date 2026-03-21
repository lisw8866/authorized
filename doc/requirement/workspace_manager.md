# 工作空间管理需求文档

## 文档概述

本文档描述了 Authorized 系统的工作空间管理功能需求。工作空间是租户内的项目/协作单元，与部门（组织架构）互补，支持跨部门组建临时或长期的项目团队。

## 项目背景

> Authorized 是一个基于 Spring Boot 3 的多租户 RBAC 权限管理系统。项目背景详见 [用户管理需求文档](user_manager.md)。

工作空间是租户级功能，支持以下业务场景：

- **项目管理**：租户内创建项目空间，组织跨部门团队
- **协作隔离**：不同工作空间的数据和成员独立管理
- **灵活组队**：工作空间成员可来自不同部门，不受组织架构限制
- **多空间归属**：一个用户可以同时参与多个工作空间

### 工作空间与部门的区别

| 维度 | 部门（Department） | 工作空间（Workspace） |
|------|-------------------|---------------------|
| 性质 | 组织架构，长期稳定 | 项目/协作空间，可临时 |
| 结构 | 树形层级（parent_id） | 扁平，无层级 |
| 成员来源 | 通常不跨部门 | 可跨部门 |
| scope_type | DEPARTMENT | PROJECT |
| 典型场景 | 技术中心 → 前端组 → 前端一组 | XX项目组、XX专项 |

## 状态定义

> 设计原则：系统不提供"删除"操作，所有实体通过状态管理生命周期。

### 工作空间可见性 (`WorkspaceVisibility`)

| 值 | 名称 | 描述 |
|---|------|------|
| `PUBLIC` | 公开 | 所有租户成员可查看工作空间列表，工作空间成员可操作 |
| `PRIVATE` | 私有 | 仅工作空间成员可查看和操作，需邀请加入 |

> **查询规则**：
> - `GET /workspace` 和 `GET /workspace/list` 仅返回 `PUBLIC` 状态的工作空间
> - `PRIVATE` 工作空间仅通过 `GET /member/{userId}/workspace`（用户维度）和 `GET /workspace/{id}`（成员身份校验）查询

### 工作空间状态 (`WorkspaceStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `DISABLED` | 禁用 | `ACTIVE` | 管理员手动停用 |
| 1 | `ACTIVE` | 正常启用 | — | 管理员创建 / 启用 |
| 2 | `ARCHIVED` | 归档 | `ACTIVE` | 项目结束，管理员归档 |

**状态转换**：
```
ACTIVE    ↔ DISABLED （管理员停用 / 启用）
ACTIVE    → ARCHIVED  （管理员归档，项目结束）
ARCHIVED  → ACTIVE    （管理员重新激活）
DISABLED  → ARCHIVED  （管理员操作）
ARCHIVED  → DISABLED  （管理员操作）
```

> `ARCHIVED` 与 `DISABLED` 的区别：`DISABLED` 是临时停用（如暂停项目），`ARCHIVED` 表示项目已完结，不再活跃。两者在权限校验上的行为一致：工作空间下的 PROJECT 作用域角色权限不生效。

## 核心概念

### 1. 工作空间（Workspace）

工作空间是租户内的项目/协作单元，采用扁平结构（无层级关系）。

- **归属租户**：每个工作空间都属于一个租户（`tenant_id`）
- **扁平结构**：与部门不同，工作空间没有父子层级关系
- **编码唯一**：租户内唯一（`tenant_id + code` 联合唯一）
- **名称唯一**：租户内不重复（`tenant_id + name` 联合唯一）
- **可见性**：`PUBLIC`（公开）或 `PRIVATE`（私有），决定非成员是否能看到该工作空间

### 2. 工作空间成员

用户与工作空间的关联关系，存储在 `sys_user_workspace` 中。

- **多空间归属**：一个用户在同一租户内可属于多个工作空间
- **跨部门**：成员不受部门限制，可来自任意部门
- **工作空间角色**：成员在工作空间内可绑定 PROJECT 作用域的角色（如 `PROJECT_MANAGER`、`PROJECT_MEMBER`）

### 3. 工作空间角色与权限

工作空间相关的权限分为两个作用域：

| 作用域 | 权限前缀 | 持有者 | 说明 |
|--------|---------|--------|------|
| `TENANT` | `workspace:*` | 租户管理员 | 工作空间本身的创建、更新、归档等操作 |
| `PROJECT` | `workspace-member:*` | 工作空间管理员 | 工作空间成员的添加、移除、角色分配等操作 |

> 详细权限编码见 [角色与权限管理需求文档](role_manager.md) 的权限编码表。

## 功能需求

### 1. 工作空间定义管理

> 工作空间是租户级资源，由租户管理员统一维护。`tenantId` 从当前 Token 中获取。

#### 1.1 工作空间创建
- **功能描述**：创建新工作空间
- **输入参数**：
  - 工作空间编码（code，租户内唯一）
  - 工作空间名称（name，租户内唯一）
  - 可见性（visibility，默认 `PUBLIC`）
  - 描述（可选）
- **业务规则**：
  - 工作空间编码在租户内唯一
  - 工作空间名称在租户内唯一
  - 创建后状态默认为 `ACTIVE`
  - 可见性默认为 `PUBLIC`，创建后不可修改
  - 创建者自动成为该工作空间的 `PROJECT_MANAGER`（业务层同时完成三步：插入 `sys_workspace`、插入 `sys_user_workspace`、绑定 PROJECT_MANAGER 角色）
- **权限要求**：`workspace:create`（租户级权限）
- **API接口**：`POST /workspace`

#### 1.2 工作空间更新
- **功能描述**：更新工作空间信息
- **可更新字段**：
  - 工作空间名称
  - 描述
- **业务规则**：
  - 工作空间编码创建后不可修改
- **权限要求**：`workspace:update`（租户级权限）
- **API接口**：`PUT /workspace/{id}`

#### 1.3 工作空间状态管理
- **状态转换接口**：
  - 禁用：`PUT /workspace/{id}/disable`（将 ACTIVE → DISABLED，需`workspace:disable`权限）
  - 启用：`PUT /workspace/{id}/enable`（将 DISABLED/ARCHIVED → ACTIVE，需`workspace:enable`权限）
  - 归档：`PUT /workspace/{id}/archive`（将 ACTIVE/DISABLED → ARCHIVED，需`workspace:archive`权限）
- **业务规则**：
  - 禁用/归档后，该工作空间下成员的 PROJECT 角色权限不生效
  - 禁用/归档后不可执行任何写操作（添加/移除成员、修改信息等），仅查询和启用可用
  - 归档操作不可逆为 ACTIVE（需通过启用接口恢复）

#### 1.4 工作空间查询
- **分页查询**：`GET /workspace`（需`workspace:query`权限）
  - 查询条件：编码、名称、状态、可见性
  - 仅返回 `PUBLIC` 工作空间（`PRIVATE` 工作空间通过用户维度查询）
  - 非成员可查看 `PUBLIC` 工作空间的基本信息（编码、名称、描述、成员数量），不可查看成员列表
- **列表查询**：`GET /workspace/list`（需`workspace:query`权限，不分页）
  - 同上，仅返回 `PUBLIC` 工作空间
- **工作空间详情**：`GET /workspace/{id}`（需`workspace:query`权限）
  - `PUBLIC` 工作空间：非成员可查看基本信息（编码、名称、描述、成员数量），成员可查看完整信息（含成员列表）
  - `PRIVATE` 工作空间：仅成员可查看，非成员请求返回错误码 4010
- **编码唯一性校验**：`GET /workspace/exists/code?code=xxx`（需`workspace:query`权限）

### 2. 工作空间成员管理

> 工作空间成员的操作者有两种：租户管理员（通过 `workspace-member:*` 或 `member:*` 权限）和工作空间管理员（通过 `workspace-member:*` 权限）。
>
> 租户管理员可以管理所有工作空间的成员；工作空间管理员只能管理自己担任管理员的工作空间。
>
> **工作空间管理员权限校验规则**：由于 `sys_user_role` 没有 `workspace_id` 字段，PROJECT 作用域的权限在租户内全局生效。为防止越权操作，业务层需额外校验：**操作工作空间成员（添加/移除/角色绑定/角色解绑）时，除检查用户是否拥有 PROJECT 权限外，还必须检查用户在该工作空间下是否持有 `PROJECT_MANAGER` 角色**。租户管理员（持有 TENANT 级权限）不受此限制，可管理所有工作空间。

#### 2.1 添加工作空间成员
- **功能描述**：将用户添加到工作空间
- **输入参数**：
  - 用户ID列表（userIdList）
- **业务规则**：
  - 用户必须属于当前租户（`sys_user_tenant` 中存在 ACTIVE 记录）
  - 不可重复添加（同一用户不可重复加入同一工作空间）
  - 添加后自动绑定 `PROJECT_MEMBER` 角色（默认绑定）
  - 工作空间必须为 `ACTIVE` 状态
- **权限要求**：`workspace-member:add`（PROJECT 级权限）
- **API接口**：`POST /workspace/{id}/member`

#### 2.2 移除工作空间成员
- **功能描述**：将用户从工作空间移除
- **输入参数**：
  - 用户ID列表（userIdList）
- **业务规则**：
  - 移除后自动解绑该用户在此工作空间下的所有 PROJECT 角色绑定
  - 不限制最小成员数量（允许工作空间没有成员）
  - 工作空间管理员不可移除自己（如需离开，需租户管理员操作）
- **权限要求**：`workspace-member:remove`（PROJECT 级权限）
- **API接口**：`PUT /workspace/{id}/member/remove`

#### 2.3 查询工作空间成员
- **功能描述**：查询工作空间下的成员列表
- **API接口**：`GET /workspace/{id}/member`（需`workspace-member:query`权限）
- **查询条件**：用户名（模糊查询）、角色
- **返回信息**：
  - 用户基本信息（用户名、邮箱、手机号）
  - 所属部门
  - 在该工作空间下的角色列表

#### 2.4 工作空间成员角色管理

> 工作空间成员的角色绑定仅限 PROJECT 作用域的角色。TENANT 和 DEPARTMENT 作用域的角色在各自的接口中管理。

- **绑定角色**：`POST /workspace/{id}/member/{userId}/role`（请求体包含 `roleId`，需`workspace-member:role-bind`权限）
- **解绑角色**：`PUT /workspace/{id}/member/{userId}/role/unbind`（请求体包含 `roleId`，需`workspace-member:role-unbind`权限）
- **查询角色**：`GET /workspace/{id}/member/{userId}/role`（需`workspace-member:query`权限）
- **业务规则**：
  - 只能绑定 PROJECT 作用域的角色（`scope_type = 'PROJECT'`）
  - 角色必须属于当前租户
  - 不能解绑用户的最后一个 PROJECT 角色（至少保留一个）
  - 绑定/解绑时需校验操作者在该工作空间下是否持有 `PROJECT_MANAGER` 角色（租户管理员不受限制）

#### 2.5 邀请加入工作空间
- **功能描述**：向用户发送工作空间加入邀请
- **API接口**：`POST /workspace/{id}/invite`（请求体包含 `userIdList`，需`workspace-member:add`权限）
- **业务规则**：
  - 仅 `PRIVATE` 工作空间需要邀请（`PUBLIC` 工作空间通过直接添加成员接口）
  - 被邀请用户必须属于当前租户
  - 不可重复邀请已在工作空间中的用户
  - 被邀请用户需确认后才能正式加入（见下方 2.6）

#### 2.6 接受/拒绝工作空间邀请
- **API接口**：
  - 接受邀请：`POST /workspace/{id}/join`（已认证即可，当前用户必须是受邀者）
  - 拒绝邀请：`PUT /workspace/{id}/join/decline`（已认证即可）
- **业务规则**：
  - 仅当前用户自己的邀请可操作
  - 接受邀请后自动绑定 `PROJECT_MEMBER` 角色
  - 工作空间必须为 `ACTIVE` 状态
  - 拒绝后邀请标记为已拒绝，可重新邀请

### 3. 用户工作空间关联查询

> 从用户维度查询所属工作空间。

- **查询用户所属工作空间**：`GET /member/{userId}/workspace`（需`member:query`权限）
- **返回信息**：该用户在当前租户内所属的所有工作空间列表，包含每个工作空间下的角色

## 非功能需求

### 1. 性能要求
- 工作空间查询响应时间：< 200ms（1000 条记录内）
- 工作空间成员查询响应时间：< 200ms（1000 条记录内）

### 2. 安全性要求
- 非租户管理员只能查看和操作自己所属工作空间的信息
- 工作空间管理员不可越权操作其他工作空间
- 敏感操作需记录审计日志

## 数据模型

### 核心数据表

#### 1. 工作空间表 (`sys_workspace`)

> 租户级资源表，存储工作空间定义。工作空间为扁平结构，无层级关系。

```sql
CREATE TABLE sys_workspace (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT       NOT NULL COMMENT '所属租户ID',
    code        VARCHAR(64)  NOT NULL COMMENT '工作空间编码（租户内唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '工作空间名称（租户内唯一）',
    visibility  VARCHAR(16)  NOT NULL DEFAULT 'PUBLIC' COMMENT '可见性: PUBLIC=公开,PRIVATE=私有（创建后不可修改）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=DISABLED,1=ACTIVE,2=ARCHIVED',
    description VARCHAR(255) DEFAULT NULL COMMENT '工作空间描述',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT       DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_workspace_code (tenant_id, code),
    UNIQUE KEY uk_workspace_name (tenant_id, name),
    KEY idx_tenant (tenant_id),
    KEY idx_status (status)
)
```

#### 2. 用户-工作空间关联表 (`sys_user_workspace`)

> 存储用户与工作空间的关联关系。一个用户可属于多个工作空间。

```sql
CREATE TABLE sys_user_workspace (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id     BIGINT NOT NULL COMMENT '租户ID',
    user_id       BIGINT NOT NULL COMMENT '用户ID',
    workspace_id  BIGINT NOT NULL COMMENT '工作空间ID',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by    BIGINT DEFAULT NULL COMMENT '创建人ID',
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by    BIGINT DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uq_user_workspace (tenant_id, user_id, workspace_id),
    KEY idx_user_id (user_id),
    KEY idx_workspace_id (workspace_id)
)
```

#### 3. 工作空间邀请表 (`sys_workspace_invite`)

> 存储私有工作空间的加入邀请记录。

```sql
CREATE TABLE sys_workspace_invite (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id     BIGINT NOT NULL COMMENT '租户ID',
    workspace_id  BIGINT NOT NULL COMMENT '工作空间ID',
    user_id       BIGINT NOT NULL COMMENT '被邀请用户ID',
    inviter_id    BIGINT NOT NULL COMMENT '邀请人ID',
    status        TINYINT NOT NULL DEFAULT 0 COMMENT '邀请状态: 0=PENDING待确认,1=ACCEPTED已接受,2=DECLINED已拒绝',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uq_pending_invite (workspace_id, user_id, status),
    KEY idx_workspace_id (workspace_id),
    KEY idx_user_id (user_id),
    KEY idx_inviter_id (inviter_id)
)
```

### 数据关系

```
sys_workspace (1) ↔ (n) sys_user_workspace (n) ↔ (1) sys_user_tenant → sys_user

权限校验链路（工作空间成员）：
sys_user → sys_user_workspace → sys_user_role → sys_role(PROJECT类型)
    → sys_role_template_permission → sys_permission → code
```

## 权限设计

### 权限编码

> 完整权限编码表见 [角色与权限管理需求文档](role_manager.md) 的权限编码表，此处仅列出与本模块相关的权限。

#### 工作空间管理权限（TENANT 作用域）

| 权限编码 | 操作 | 说明 | 默认角色 |
|---------|------|------|----------|
| `workspace:create` | 创建工作空间 | 创建新工作空间 | TENANT_ADMIN |
| `workspace:update` | 更新工作空间 | 更新工作空间信息 | TENANT_ADMIN |
| `workspace:query` | 查询工作空间 | 查询工作空间列表 | TENANT_ADMIN |
| `workspace:enable` | 启用工作空间 | 启用已禁用/归档的工作空间 | TENANT_ADMIN |
| `workspace:disable` | 禁用工作空间 | 禁用工作空间 | TENANT_ADMIN |
| `workspace:archive` | 归档工作空间 | 归档已完结的工作空间 | TENANT_ADMIN |

#### 工作空间成员管理权限（PROJECT 作用域）

| 权限编码 | 操作 | 说明 | 默认角色 |
|---------|------|------|----------|
| `workspace-member:query` | 查询成员 | 查询工作空间成员列表 | PROJECT_MANAGER |
| `workspace-member:add` | 添加成员 | 添加用户到工作空间 | PROJECT_MANAGER |
| `workspace-member:remove` | 移除成员 | 从工作空间移除用户 | PROJECT_MANAGER |
| `workspace-member:role-bind` | 绑定角色 | 为工作空间成员绑定角色 | PROJECT_MANAGER |
| `workspace-member:role-unbind` | 解绑角色 | 解绑工作空间成员角色 | PROJECT_MANAGER |

### 角色权限矩阵

| 角色 | workspace:query | workspace:create | workspace:update | workspace:enable | workspace:disable | workspace:archive | workspace-member:query | workspace-member:add | workspace-member:remove | workspace-member:role-bind | workspace-member:role-unbind |
|------|:---------------:|:----------------:|:----------------:|:----------------:|:-----------------:|:-----------------:|:--------------------:|:--------------------:|:-----------------------:|:-------------------------:|:---------------------------:|
|------|:---------:|:---------:|:--------:|:---------:|:----------:|:----------:|:---------:|:-------:|:----------:|:-------------:|:--------------:|
| TENANT_ADMIN | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| MEMBER | Y | N | N | N | N | N | N | N | N | N | N |
| PROJECT_MANAGER | Y | N | N | N | N | N | Y | Y | Y | Y | Y |
| PROJECT_MEMBER | Y | N | N | N | N | N | Y | N | N | N | N |

> `MEMBER` 拥有 `workspace:query` 仅能查看 `PUBLIC` 工作空间的基本信息。`PRIVATE` 工作空间仅对成员可见。

## API 设计

### 工作空间管理接口 (`/workspace`)

> 租户管理员操作本租户内的工作空间，`tenantId` 从当前 Token 中获取，无需在路径中传递。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/workspace` | 创建工作空间 | `workspace:create` |
| PUT | `/workspace/{id}` | 更新工作空间 | `workspace:update` |
| GET | `/workspace` | 分页查询工作空间 | `workspace:query` |
| GET | `/workspace/list` | 列表查询工作空间 | `workspace:query` |
| GET | `/workspace/{id}` | 工作空间详情 | `workspace:query` |
| GET | `/workspace/exists/code` | 检查编码存在 | `workspace:query` |
| PUT | `/workspace/{id}/enable` | 启用工作空间 | `workspace:enable` |
| PUT | `/workspace/{id}/disable` | 禁用工作空间 | `workspace:disable` |
| PUT | `/workspace/{id}/archive` | 归档工作空间 | `workspace:archive` |
| POST | `/workspace/{id}/invite` | 邀请加入工作空间 | `workspace-member:add` |
| POST | `/workspace/{id}/join` | 接受工作空间邀请 | 已认证 |
| PUT | `/workspace/{id}/join/decline` | 拒绝工作空间邀请 | 已认证 |

### 工作空间成员管理接口 (`/workspace/{id}/member`)

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/workspace/{id}/member` | 添加工作空间成员 | `workspace-member:add` |
| PUT | `/workspace/{id}/member/remove` | 移除工作空间成员 | `workspace-member:remove` |
| GET | `/workspace/{id}/member` | 查询工作空间成员 | `workspace-member:query` |
| POST | `/workspace/{id}/member/{userId}/role` | 绑定成员角色 | `workspace-member:role-bind` |
| PUT | `/workspace/{id}/member/{userId}/role/unbind` | 解绑成员角色 | `workspace-member:role-unbind` |
| GET | `/workspace/{id}/member/{userId}/role` | 查询成员角色 | `workspace-member:query` |
| GET | `/workspace/{id}/invite` | 查询工作空间邀请列表 | `workspace-member:query` |

### 用户维度工作空间查询

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| GET | `/member/{userId}/workspace` | 查询用户所属工作空间 | `member:query` |

## 功能实现状态

> 图例：✅ 已实现 · ⬜ 未实现 · ⚠️ 部分实现（路径/行为与文档不一致）
>
> 优先级：🔴 高 · 🟡 中 · 🟢 低 · 🔵 依赖基础设施

### 工作空间管理接口 (`/workspace`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/workspace` | 创建工作空间 | ⬜ 未实现 | 🟡 中 |
| PUT | `/workspace/{id}` | 更新工作空间 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace` | 分页查询工作空间 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace/list` | 列表查询工作空间 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace/{id}` | 工作空间详情 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace/exists/code` | 检查编码存在 | ⬜ 未实现 | 🟢 低 |
| PUT | `/workspace/{id}/enable` | 启用工作空间 | ⬜ 未实现 | 🟡 中 |
| PUT | `/workspace/{id}/disable` | 禁用工作空间 | ⬜ 未实现 | 🟡 中 |
| PUT | `/workspace/{id}/archive` | 归档工作空间 | ⬜ 未实现 | 🟡 中 |

### 工作空间成员管理接口 (`/workspace/{id}/member`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/workspace/{id}/member` | 添加工作空间成员 | ⬜ 未实现 | 🟡 中 |
| PUT | `/workspace/{id}/member/remove` | 移除工作空间成员 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace/{id}/member` | 查询工作空间成员 | ⬜ 未实现 | 🟡 中 |
| POST | `/workspace/{id}/member/{userId}/role` | 绑定成员角色 | ⬜ 未实现 | 🟡 中 |
| PUT | `/workspace/{id}/member/{userId}/role/unbind` | 解绑成员角色 | ⬜ 未实现 | 🟡 中 |
| GET | `/workspace/{id}/member/{userId}/role` | 查询成员角色 | ⬜ 未实现 | 🟢 低 |

### 用户维度工作空间查询
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| GET | `/member/{userId}/workspace` | 查询用户所属工作空间 | ⬜ 未实现 | 🟡 中 |

### 待办事项

> 以下为非接口层面的待办事项，与上方接口实现状态不重复。

#### 数据与迁移
- [ ] 编写 `sys_workspace` 表的 Flyway 迁移脚本
- [ ] 编写 `sys_user_workspace` 表的 Flyway 迁移脚本
- [ ] 编写 `sys_workspace_invite` 表的 Flyway 迁移脚本
- [ ] 插入 PROJECT 作用域的权限种子数据（`workspace:*` 和 `workspace-member:*` 系列权限）
- [ ] 插入 PROJECT 作用域的角色模板种子数据（`PROJECT_MANAGER`、`PROJECT_MEMBER`）

#### 跨模块依赖
- [ ] 权限校验（RbacService）需支持 PROJECT 作用域的权限判断
- [ ] 工作空间成员角色绑定需限制只能绑定 PROJECT 作用域的角色
- [ ] 工作空间管理员的可见范围需限制在自己担任管理员的工作空间（操作时校验 PROJECT_MANAGER 角色）
- [ ] 更新 `user_manager.md` 第 6.2 节工作空间关联，交叉引用本文档 API
- [ ] 更新 `project.md` 补充 `sys_workspace_invite` 表和 `sys_workspace.visibility` 字段

## 附录

### 错误码定义
| 错误码 | 描述 | 解决方案 |
|--------|------|----------|
| 4001 | 工作空间编码已存在 | 使用其他编码 |
| 4002 | 工作空间名称已存在 | 使用其他名称 |
| 4003 | 工作空间不存在 | 检查工作空间ID |
| 4004 | 用户已在该工作空间中 | 无需重复添加 |
| 4005 | 用户不属于当前租户 | 请先添加用户到租户 |
| 4006 | 工作空间管理员不可移除自己 | 需租户管理员操作 |
| 4007 | 不能解绑成员的最后一个工作空间角色 | 请先绑定新角色再解绑 |
| 4008 | 只能绑定 PROJECT 作用域的角色 | 角色类型不匹配 |
| 4009 | 无权操作该工作空间 | 仅能操作自己担任管理员的工作空间 |
| 4010 | 无权查看该工作空间 | PRIVATE 工作空间仅成员可查看 |
| 4011 | 邀请已存在 | 该用户已有待确认的邀请 |
| 4012 | 邀请不存在 | 检查邀请记录 |
| 4013 | 不能修改工作空间可见性 | 可见性创建后不可修改 |

### 安全规范
1. **工作空间隔离**
   - 工作空间管理员只能查看和操作自己担任管理员的工作空间
   - 工作空间管理员不可越权操作其他工作空间
   - 租户管理员可操作所有工作空间

2. **数据安全**
   - 工作空间成员变更需记录审计日志
   - 工作空间角色绑定/解绑需记录审计日志
   - 审计日志记录操作人、操作时间、变更内容

---
*文档版本：1.1*
*更新日期：2026-03-21*
*适用系统：Authorized 多租户权限管理系统*
