# 部门管理需求文档

## 文档概述

本文档描述了 Authorized 系统的部门管理功能需求。部门是租户内组织用户的逻辑单元，部门管理员可以管理本部门内的成员和角色，实现组织架构的层级化管理。

## 项目背景

> Authorized 是一个基于 Spring Boot 3 的多租户 RBAC 权限管理系统。项目背景详见 [用户管理需求文档](user_manager.md)。

部门管理是租户级功能，支持以下业务场景：

- **组织架构管理**：租户管理员创建和管理部门树，组织用户
- **部门成员管理**：部门经理管理本部门内的成员
- **权限下沉**：通过 DEPARTMENT 作用域角色，实现部门级权限隔离
- **成员多部门归属**：一个用户可以属于多个部门

## 状态定义

> 设计原则：系统不提供"删除"操作，所有实体通过状态管理生命周期。禁用的部门可随时恢复，保留完整历史数据用于审计。

### 部门状态 (`DeptStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `DISABLED` | 禁用 | `ACTIVE` | 管理员手动停用 |
| 1 | `ACTIVE` | 正常启用 | — | 管理员创建 / 启用 |

**状态转换**：
```
ACTIVE   ↔ DISABLED （管理员停用 / 启用）
```

> 部门禁用后，该部门下所有成员的 DEPARTMENT 作用域角色权限暂不生效，但不影响其 TENANT 作用域的权限。部门重新启用后自动恢复。

## 核心概念

### 1. 部门（Department）

部门是租户内组织用户的逻辑单元，采用树形结构。

- **部门归属租户**：每个部门都属于一个租户（`tenant_id`）
- **树形结构**：部门支持父子层级关系（`parent_id`），根部门的 `parent_id = 0`
- **部门编码**：租户内唯一（`tenant_id + code` 联合唯一）
- **部门名称**：同级别部门下名称不重复（同级 `parent_id + name` 联合唯一）

```
示例组织架构：
  技术中心（根部门）
    ├── 前端组
    │   ├── 前端一组
    │   └── 前端二组
    └── 后端组
        ├── 后端一组
        └── 后端二组
```

### 2. 部门成员

用户与部门的关联关系，存储在 `sys_user_dept` 中。

- **多部门归属**：一个用户在同一租户内可属于多个部门
- **无层级约束**：部门成员关系的添加/移除不依赖部门树层级
- **部门角色**：成员在部门内可绑定 DEPARTMENT 作用域的角色（如 `DEPT_MANAGER`、`DEPT_MEMBER`）

### 3. 部门角色与权限

部门相关的权限分为两个作用域：

| 作用域 | 权限前缀 | 持有者 | 说明 |
|--------|---------|--------|------|
| `TENANT` | `dept:*` | 租户管理员 | 部门本身的创建、更新、禁用等操作 |
| `DEPARTMENT` | `dept-member:*` | 部门经理 | 部门成员的添加、移除、角色分配等操作 |

> 详细权限编码见 [角色与权限管理需求文档](role_manager.md) 的权限编码表。

## 功能需求

### 1. 部门定义管理

> 部门是租户级资源，由租户管理员统一维护。`tenantId` 从当前 Token 中获取。

#### 1.1 部门创建
- **功能描述**：创建新部门
- **输入参数**：
  - 部门编码（code，租户内唯一）
  - 部门名称（name，同级不重复）
  - 父部门ID（parent_id，默认 `0` 表示根部门）
  - 排序号（sort_order，默认 `0`，同级部门按此字段升序排列）
  - 描述（可选）
- **业务规则**：
  - 部门编码在租户内唯一
  - 部门名称在同级别部门下不重复（同级 `parent_id + name` 联合唯一）
  - 父部门必须存在且状态为 `ACTIVE`
  - 创建后状态默认为 `ACTIVE`
  - 支持创建多级部门（不限制层级深度）
- **权限要求**：`dept:create`（租户级权限）
- **API接口**：`POST /dept`

#### 1.2 部门更新
- **功能描述**：更新部门信息
- **可更新字段**：
  - 部门名称（同级不重复）
  - 描述
  - 排序号（sort_order）
- **业务规则**：
  - 部门编码创建后不可修改
  - 父部门 ID 创建后不可修改（调整部门归属通过禁用+新建实现，需手动迁移成员关联数据）
- **权限要求**：`dept:update`（租户级权限）
- **API接口**：`PUT /dept/{id}`

#### 1.3 部门状态管理
- **状态转换接口**：
  - 禁用：`PUT /dept/{id}/disable`（将 ACTIVE → DISABLED，需`dept:disable`权限）
  - 启用：`PUT /dept/{id}/enable`（将 DISABLED → ACTIVE，需`dept:enable`权限）
- **业务规则**：
  - 父部门被禁用时，不影响子部门的状态（子部门仍可独立启用/禁用）
  - 禁用部门后，该部门下成员的 DEPARTMENT 角色权限不生效
  - 禁用后不可执行任何写操作（添加/移除成员、修改部门信息、绑定角色等），仅查询和启用可用
  - 不支持"级联禁用"——如需禁用整棵子树，需逐个操作子部门

#### 1.4 部门查询
- **分页查询**：`GET /dept`（需`dept:query`权限）
  - 查询条件：编码、名称、状态、父部门ID
- **树形查询**：`GET /dept/tree`（需`dept:query`权限，不分页）
  - 返回完整部门树结构（仅包含 ACTIVE 状态的部门）
- **部门详情**：`GET /dept/{id}`（需`dept:query`权限）
  - 返回部门基本信息 + 父部门信息 + 子部门列表
- **编码唯一性校验**：`GET /dept/exists/code?code=xxx`（需`dept:query`权限）

### 2. 部门成员管理

> 部门成员的操作者有两种：租户管理员（通过 `dept-member:*` 或 `member:*` 权限）和部门经理（通过 `dept-member:*` 权限）。
>
> 租户管理员可以管理所有部门的成员；部门经理只能管理自己担任经理的部门。
>
> **部门经理权限校验规则**：由于 `sys_user_role` 没有 `dept_id` 字段，DEPARTMENT 作用域的权限（如 `dept-member:add`）在租户内全局生效。为防止部门经理越权操作其他部门，业务层需额外校验：**操作部门成员（添加/移除/角色绑定/角色解绑）时，除检查用户是否拥有 DEPARTMENT 权限外，还必须检查用户在该部门下是否持有 `DEPT_MANAGER` 角色**。租户管理员（持有 TENANT 级权限）不受此限制，可管理所有部门。

#### 2.1 添加部门成员
- **功能描述**：将用户添加到部门
- **输入参数**：
  - 用户ID列表（userIdList）
- **业务规则**：
  - 用户必须属于当前租户（`sys_user_tenant` 中存在 ACTIVE 记录）
  - 不可重复添加（同一用户不可重复加入同一部门）
  - 添加后自动绑定 `DEPT_MEMBER` 角色（可选，默认绑定）
  - 部门必须为 `ACTIVE` 状态
- **权限要求**：`dept-member:add`（DEPARTMENT 级权限）
- **API接口**：`POST /dept/{id}/member`

#### 2.2 移除部门成员
- **功能描述**：将用户从部门移除
- **输入参数**：
  - 用户ID列表（userIdList）
- **业务规则**：
  - 移除后自动解绑该用户在此部门下的所有 DEPARTMENT 角色绑定
  - 不限制最小成员数量（允许部门没有成员）
  - 部门经理不可移除自己（如需离开，需租户管理员操作）
- **权限要求**：`dept-member:remove`（DEPARTMENT 级权限）
- **API接口**：`PUT /dept/{id}/member/remove`

#### 2.3 查询部门成员
- **功能描述**：查询部门下的成员列表
- **API接口**：`GET /dept/{id}/member`（需`dept-member:query`权限）
- **查询条件**：用户名（模糊查询）、角色
- **返回信息**：
  - 用户基本信息（用户名、邮箱、手机号）
  - 在该部门下的角色列表

#### 2.4 部门成员角色管理

> 部门成员的角色绑定仅限 DEPARTMENT 作用域的角色。TENANT 作用域的角色在 `/member/{userId}/role` 中管理。

- **绑定角色**：`POST /dept/{id}/member/{userId}/role`（请求体包含 `roleId`，需`dept-member:role-bind`权限）
- **解绑角色**：`PUT /dept/{id}/member/{userId}/role/unbind`（请求体包含 `roleId`，需`dept-member:role-unbind`权限）
- **查询角色**：`GET /dept/{id}/member/{userId}/role`（需`dept-member:query`权限）
- **业务规则**：
  - 只能绑定 DEPARTMENT 作用域的角色（`scope_type = 'DEPARTMENT'`）
  - 角色必须属于当前租户
  - 不能解绑用户的最后一个 DEPARTMENT 角色（至少保留一个）
  - 绑定/解绑时需校验操作者在该部门下是否持有 `DEPT_MANAGER` 角色（租户管理员不受限制）

### 3. 用户部门关联查询

> 从用户维度查询所属部门。

- **查询用户所属部门**：`GET /member/{userId}/dept`（需`member:query`权限）
- **返回信息**：该用户在当前租户内所属的所有部门列表，包含每个部门下的角色

## 非功能需求

### 1. 性能要求
- 部门树查询响应时间：< 300ms（500 个部门节点内）
- 部门成员查询响应时间：< 200ms（1000 条记录内）

### 2. 安全性要求
- 非租户管理员只能查看和操作自己所属部门的信息
- 部门经理不可越级操作（如将成员分配到其他部门、修改其他部门信息）
- 敏感操作需记录审计日志

## 数据模型

### 核心数据表

#### 1. 部门表 (`sys_dept`)

> 租户级资源表，存储部门定义。部门采用树形结构，通过 `parent_id` 建立层级关系。

```sql
CREATE TABLE sys_dept (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT       NOT NULL COMMENT '所属租户ID',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父部门ID（0表示根部门）',
    code        VARCHAR(64)  NOT NULL COMMENT '部门编码（租户内唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '部门名称（同级不重复）',
    sort_order INT          NOT NULL DEFAULT 0 COMMENT '同级排序号（升序）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0=DISABLED,1=ACTIVE',
    description VARCHAR(255) DEFAULT NULL COMMENT '部门描述',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT       DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_dept_code (tenant_id, code),
    UNIQUE KEY uk_dept_name (tenant_id, parent_id, name),
    KEY idx_tenant (tenant_id),
    KEY idx_parent (parent_id),
    KEY idx_status (status)
)
```

#### 2. 用户-部门关联表 (`sys_user_dept`)

> 此表已在 [用户管理需求文档](user_manager.md) 中定义，此处不再重复。

### 数据关系

```
sys_dept (1) ↔ (n) sys_user_dept (n) ↔ (1) sys_user_tenant → sys_user
sys_dept (1) ↔ (n) sys_dept (parent_id)  ← 树形自关联

权限校验链路（部门成员）：
sys_user → sys_user_dept → sys_user_role → sys_role(DEPARTMENT类型)
    → sys_role_template_permission → sys_permission → code
```

## 权限设计

### 权限编码

> 完整权限编码表见 [角色与权限管理需求文档](role_manager.md) 的权限编码表，此处仅列出与本模块相关的权限。

#### 部门管理权限（TENANT 作用域）

| 权限编码 | 操作 | 说明 | 默认角色 |
|---------|------|------|----------|
| `dept:create` | 创建部门 | 创建新部门 | TENANT_ADMIN |
| `dept:update` | 更新部门 | 更新部门信息 | TENANT_ADMIN |
| `dept:query` | 查询部门 | 查询部门列表/树 | TENANT_ADMIN |
| `dept:enable` | 启用部门 | 启用已禁用的部门 | TENANT_ADMIN |
| `dept:disable` | 禁用部门 | 禁用部门 | TENANT_ADMIN |

#### 部门成员管理权限（DEPARTMENT 作用域）

| 权限编码 | 操作 | 说明 | 默认角色 |
|---------|------|------|----------|
| `dept-member:query` | 查询成员 | 查询部门成员列表 | DEPT_MANAGER |
| `dept-member:add` | 添加成员 | 添加用户到部门 | DEPT_MANAGER |
| `dept-member:remove` | 移除成员 | 从部门移除用户 | DEPT_MANAGER |
| `dept-member:role-bind` | 绑定角色 | 为部门成员绑定角色 | DEPT_MANAGER |
| `dept-member:role-unbind` | 解绑角色 | 解绑部门成员角色 | DEPT_MANAGER |

### 角色权限矩阵

| 角色 | dept:create | dept:update | dept:query | dept:enable | dept:disable | dept-member:query | dept-member:add | dept-member:remove | dept-member:role-bind | dept-member:role-unbind |
|------|:-----------:|:-----------:|:----------:|:-----------:|:------------:|:-----------------:|:---------------:|:------------------:|:--------------------:|:---------------------:|
| TENANT_ADMIN | Y | Y | Y | Y | Y | Y | Y | Y | Y | Y |
| MEMBER | N | N | Y | N | N | N | N | N | N | N |
| DEPT_MANAGER | N | N | Y | N | N | Y | Y | Y | Y | Y |
| DEPT_MEMBER | N | N | Y | N | N | Y | N | N | N | N |

> `MEMBER` 拥有 `dept:query` 是因为普通成员需要查看部门信息（如选择部门、查看同事等），但无权管理部门。

## API 设计

### 部门管理接口 (`/dept`)

> 租户管理员操作本租户内的部门，`tenantId` 从当前 Token 中获取，无需在路径中传递。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/dept` | 创建部门 | `dept:create` |
| PUT | `/dept/{id}` | 更新部门 | `dept:update` |
| GET | `/dept` | 分页查询部门 | `dept:query` |
| GET | `/dept/tree` | 树形查询部门 | `dept:query` |
| GET | `/dept/{id}` | 部门详情 | `dept:query` |
| GET | `/dept/exists/code` | 检查编码存在 | `dept:query` |
| PUT | `/dept/{id}/enable` | 启用部门 | `dept:enable` |
| PUT | `/dept/{id}/disable` | 禁用部门 | `dept:disable` |

### 部门成员管理接口 (`/dept/{id}/member`)

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/dept/{id}/member` | 添加部门成员 | `dept-member:add` |
| PUT | `/dept/{id}/member/remove` | 移除部门成员 | `dept-member:remove` |
| GET | `/dept/{id}/member` | 查询部门成员 | `dept-member:query` |
| POST | `/dept/{id}/member/{userId}/role` | 绑定成员角色 | `dept-member:role-bind` |
| PUT | `/dept/{id}/member/{userId}/role/unbind` | 解绑成员角色 | `dept-member:role-unbind` |
| GET | `/dept/{id}/member/{userId}/role` | 查询成员角色 | `dept-member:query` |

### 用户维度部门查询

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| GET | `/member/{userId}/dept` | 查询用户所属部门 | `member:query` |

## 功能实现状态

> 图例：✅ 已实现 · ⬜ 未实现 · ⚠️ 部分实现（路径/行为与文档不一致）
>
> 优先级：🔴 高 · 🟡 中 · 🟢 低 · 🔵 依赖基础设施

### 部门管理接口 (`/dept`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/dept` | 创建部门 | ⬜ 未实现 | 🔴 高 |
| PUT | `/dept/{id}` | 更新部门 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept` | 分页查询部门 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept/tree` | 树形查询部门 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept/{id}` | 部门详情 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept/exists/code` | 检查编码存在 | ⬜ 未实现 | 🟢 低 |
| PUT | `/dept/{id}/enable` | 启用部门 | ⬜ 未实现 | 🔴 高 |
| PUT | `/dept/{id}/disable` | 禁用部门 | ⬜ 未实现 | 🔴 高 |

### 部门成员管理接口 (`/dept/{id}/member`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/dept/{id}/member` | 添加部门成员 | ⬜ 未实现 | 🔴 高 |
| PUT | `/dept/{id}/member/remove` | 移除部门成员 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept/{id}/member` | 查询部门成员 | ⬜ 未实现 | 🔴 高 |
| POST | `/dept/{id}/member/{userId}/role` | 绑定成员角色 | ⬜ 未实现 | 🔴 高 |
| PUT | `/dept/{id}/member/{userId}/role/unbind` | 解绑成员角色 | ⬜ 未实现 | 🔴 高 |
| GET | `/dept/{id}/member/{userId}/role` | 查询成员角色 | ⬜ 未实现 | 🟡 中 |

### 用户维度部门查询
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| GET | `/member/{userId}/dept` | 查询用户所属部门 | ⬜ 未实现 | 🟡 中 |

### 待办事项

> 以下为非接口层面的待办事项，与上方接口实现状态不重复。

#### 数据与迁移
- [ ] 编写 `sys_dept` 表的 Flyway 迁移脚本
- [ ] 插入 DEPARTMENT 作用域的权限种子数据（`dept-member:*` 系列权限）

#### 跨模块依赖
- [ ] 权限校验（RbacService）需支持 DEPARTMENT 作用域的权限判断
- [ ] 部门成员角色绑定需限制只能绑定 DEPARTMENT 作用域的角色
- [ ] 部门经理的可见范围需限制在自己担任经理的部门（操作时校验 DEPT_MANAGER 角色）

## 附录

### 错误码定义
| 错误码 | 描述 | 解决方案 |
|--------|------|----------|
| 3001 | 部门编码已存在 | 使用其他编码 |
| 3002 | 部门名称在同级已存在 | 使用其他名称 |
| 3003 | 父部门不存在 | 检查父部门ID |
| 3004 | 父部门状态异常 | 父部门必须为 ACTIVE 状态 |
| 3005 | 部门不存在 | 检查部门ID |
| 3006 | 用户已在该部门中 | 无需重复添加 |
| 3007 | 用户不属于当前租户 | 请先添加用户到租户 |
| 3008 | 部门经理不可移除自己 | 需租户管理员操作 |
| 3009 | 不能解绑成员的最后一个部门角色 | 请先绑定新角色再解绑 |
| 3010 | 只能绑定 DEPARTMENT 作用域的角色 | 角色类型不匹配 |
| 3011 | 无权操作该部门 | 仅能操作自己所属的部门 |

### 安全规范
1. **部门隔离**
   - 部门经理只能查看和操作自己所属部门的信息
   - 部门经理不可越级操作（不可管理其他部门、不可修改父/子部门信息）
   - 租户管理员可操作所有部门

2. **数据安全**
   - 部门成员变更需记录审计日志
   - 部门角色绑定/解绑需记录审计日志
   - 审计日志记录操作人、操作时间、变更内容

---
*文档版本：1.1*
*更新日期：2026-03-21*
*适用系统：Authorized 多租户权限管理系统*
