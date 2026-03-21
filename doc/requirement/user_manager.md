# 用户管理需求文档

## 文档概述

本文档描述了 Authorized 系统的用户管理功能需求。用户管理是多租户 RBAC 权限系统的核心模块，涉及用户账户的全生命周期管理，包括注册、认证、信息维护、状态管理、权限分配等。

## 项目背景

Authorized 是一个基于 Spring Boot 3 的多租户 RBAC 权限管理系统。系统需要支持：
- 多租户隔离：不同租户的数据和权限完全隔离
- 精细权限控制：基于角色的访问控制（RBAC）
- 用户多租户归属：一个用户可以属于多个租户，在不同租户中有不同角色和权限

## 状态定义

> 设计原则：系统不提供"删除"操作，所有实体通过状态管理生命周期。禁用/停用的实体可随时恢复，保留完整历史数据用于审计。

### 平台用户状态 (`UserStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `INIT` | 初始状态，未设置密码，不可登录 | `ACTIVE` | 平台管理员创建用户时未指定密码 |
| 1 | `ACTIVE` | 正常可用 | — | 用户设置密码 / 管理员启用 |
| 2 | `DISABLED` | 停用 | `ACTIVE` | 管理员手动操作（如员工离职、账号冻结） |

**状态转换**：
```
INIT     ↔ ACTIVE   （设置密码 / 管理员操作）
INIT     ↔ DISABLED （管理员操作）
ACTIVE   ↔ DISABLED （管理员停用 / 启用）
```

> 平台用户不包含 `LOCKED` 状态。登录锁定是租户维度的行为（见 `TenantUserStatus.LOCKED`），一个租户的锁定不应影响用户在其他租户的访问。

### 租户用户状态 (`TenantUserStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `INACTIVE` | 未激活 | `ACTIVE` | 用户刚被关联到租户，尚未被管理员激活 |
| 1 | `ACTIVE` | 正常可用 | — | 管理员激活 / 续订恢复 / 管理员启用 / 系统自动解锁 |
| 2 | `LOCKED` | 锁定 | `ACTIVE` | 在该租户内连续登录失败 5 次，系统自动触发；30 分钟后自动解锁 |
| 3 | `DISABLED` | 被停用 | `ACTIVE` | 管理员手动操作（如用户离开该租户） |
| 4 | `EXPIRED` | 到期 | `ACTIVE` | 订阅到期，系统自动标记；续订后自动恢复 |

**状态转换**：
```
INACTIVE ↔ ACTIVE    （管理员激活 / 管理员停用）
ACTIVE   ↔ DISABLED （管理员停用 / 启用）
ACTIVE   ↔ EXPIRED  （订阅到期系统自动 / 续订自动恢复）
ACTIVE   ↔ LOCKED   （连续登录失败5次系统锁定 / 管理员解锁或30分钟自动解锁）
INACTIVE ↔ DISABLED （管理员操作）
EXPIRED  ↔ DISABLED （管理员停用 / 续订后仍可被管理员手动停用）
INACTIVE ↔ LOCKED   （管理员操作）
EXPIRED  ↔ LOCKED   （管理员操作）
LOCKED   ↔ DISABLED （管理员操作）
* LOCKED 可自动恢复为 ACTIVE（30分钟超时）
```

### 租户状态 (`TenantStatus`)

| 值 | 名称 | 描述 | 可恢复为 | 触发方式 |
|---|------|------|---------|---------|
| 0 | `INACTIVE` | 未激活 | `ACTIVE` | 租户刚创建，尚未正式启用 |
| 1 | `ACTIVE` | 正常可用 | — | 管理员激活 / 续订恢复 / 管理员启用 |
| 2 | `DISABLED` | 被停用 | `ACTIVE` | 平台管理员手动操作（如违规、欠费） |
| 3 | `EXPIRED` | 到期 | `ACTIVE` | 订阅到期，系统自动标记；续订后自动恢复 |

**状态转换**：
```
INACTIVE   → ACTIVE    （管理员激活）
ACTIVE     → DISABLED （平台管理员手动停用）
DISABLED  → ACTIVE    （平台管理员手动启用）
ACTIVE     → EXPIRED   （订阅到期，系统自动）
EXPIRED    → ACTIVE    （续订后，系统自动恢复）
INACTIVE   → DISABLED （平台管理员直接停用）
EXPIRED    → DISABLED （平台管理员手动停用）
```

## 用户角色

### 系统角色
1. **平台管理员** (Platform Administrator)
   - 管理平台级资源（租户、平台用户、权限定义）
   - 拥有所有平台级权限

2. **租户管理员** (Tenant Administrator)
   - 管理租户内资源（租户用户、角色、部门、工作空间）
   - 拥有所有租户级权限

3. **租户用户** (Tenant User)
   - 普通业务用户
   - 根据分配的角色拥有相应权限

### 用户类型
1. **平台用户** (Platform User)
   - 在平台层面创建的用户账户
   - 可以关联到多个租户
   - 通过邮箱或手机号作为全局唯一身份标识

2. **租户用户** (Tenant User)
   - 在特定租户内创建的用户关联（`sys_user_tenant` 记录）
   - 包含租户内用户名（用于登录）和状态
   - 绑定租户内角色

> **设计说明**：平台级 `sys_user` 表不包含 `username` 字段。用户的全局身份由 `email` 或 `phone` 标识，而在每个租户内的登录凭证是 `sys_user_tenant.username`（租户内唯一）。这样设计的原因是：同一个自然人在不同租户中可能使用不同的用户名。

## 功能需求

### 1. 用户账户管理

#### 1.1 用户注册
- **功能描述**：新用户注册，系统自动创建个人租户
- **输入参数**：
  - 租户内用户名（将作为个人租户内的用户名）
  - 邮箱或手机号（至少提供一个，全局唯一）
  - 密码
- **业务流程**：
  1. 用户提供用户名、邮箱/手机号、密码
  2. 系统校验邮箱/手机号全局唯一性
  3. 系统校验密码符合安全策略
  4. 创建个人类型租户
  5. 创建平台用户账户（状态为 ACTIVE）
  6. 创建租户用户关联（状态为 ACTIVE）
  7. 引用内置模板创建租户管理员角色并绑定用户
  8. 返回注册成功
- **权限要求**：无（公开接口）
- **API接口**：`POST /auth/register` (待实现)

#### 1.2 用户创建（平台级）
- **功能描述**：平台管理员创建平台用户
- **输入参数**：
  - 邮箱（可选，全局唯一）
  - 手机号（可选，全局唯一）
  - 密码（可选，不指定时用户状态为 INIT，不可登录）
  - 备注：邮箱和手机号至少提供一个
- **业务规则**：
  - 邮箱和手机号至少提供一个
  - 邮箱和手机号需全局唯一
  - 指定密码时：密码需加密存储（BCrypt），创建后用户状态为 ACTIVE
  - 未指定密码时：用户状态为 INIT，需通过密码重置流程设置密码后变为 ACTIVE
  - **注意**：平台用户创建后尚未关联到任何租户，需通过 1.3 节接口关联到租户后才可登录
- **权限要求**：`user:create`（平台级权限）
- **API接口**：`POST /internal/user`

#### 1.3 用户创建（租户级）
- **功能描述**：租户管理员将现有平台用户关联到当前租户
- **输入参数**：
  - 用户ID（平台用户ID）
  - 租户内用户名（租户内唯一）
  - 初始角色ID列表（可选，默认为普通用户角色）
- **业务规则**：
  - 用户必须已作为平台用户存在
  - 租户内用户名需唯一
  - 创建后状态默认为 ACTIVE
  - 如果指定了角色ID，角色必须属于当前租户
- **权限要求**：`member:create`（租户级权限）
- **API接口**：`POST /member` (待实现)

### 2. 用户信息管理

#### 2.1 用户信息查询

##### 2.1.1 平台用户查询
- **功能描述**：平台管理员查询平台用户列表
- **查询条件**：
  - 用户状态
  - 邮箱（模糊查询）
  - 手机号（模糊查询）
  - 用户ID
- **返回信息**：
  - 用户基本信息（ID、邮箱、手机号、状态）
  - 所属租户信息
  - 创建/更新时间
- **权限要求**：`user:query`（平台级权限）
- **API接口**：`GET /internal/user`

##### 2.1.2 租户用户查询
- **功能描述**：租户管理员查询租户内用户列表
- **查询条件**：
  - 租户用户状态
  - 用户名（模糊查询）
  - 用户ID
- **返回信息**：
  - 用户基本信息（邮箱、手机号）
  - 租户关联信息（用户名、状态）
  - 绑定角色列表
  - 所属部门
- **权限要求**：`member:query`（租户级权限）
- **API接口**：`GET /member`

##### 2.1.3 用户详情查询
- **功能描述**：查询用户详细信息
- **平台级详情**：`GET /internal/user/detail/{id}`（需`user:query`权限）
- **租户级详情**：`GET /member/{userId}`（需`member:view`权限）

#### 2.2 用户信息更新

##### 2.2.1 平台用户更新
- **功能描述**：更新平台用户基本信息
- **可更新字段**：
  - 邮箱
  - 手机号
- **业务规则**：
  - 邮箱和手机号更新需保持全局唯一
  - 更新后必须保证邮箱和手机号至少一个非空
  - 仅限平台管理员操作
- **权限要求**：`user:update`（平台级权限）
- **API接口**：`PUT /internal/user/{id}`

##### 2.2.2 租户用户更新
- **功能描述**：更新用户在租户内的信息
- **可更新字段**：
  - 租户内用户名
- **业务规则**：
  - 用户名更新后需保证租户内唯一
- **权限要求**：`member:update`（租户级权限）
- **API接口**：`PUT /member/{userId}`

#### 2.3 唯一性校验
- **功能描述**：检查邮箱/手机号/用户名是否已存在
- **邮箱检查**：`GET /internal/user/exists/email?email=xxx`（需`user:query`权限）
- **手机号检查**：`GET /internal/user/exists/phone?phone=xxx`（需`user:query`权限）
- **用户名检查**：`GET /member/exists/username?username=yyy`（需`member:query`权限）

### 3. 用户状态管理

#### 3.1 平台用户状态管理

> 状态枚举及转换规则详见 [状态定义 - 平台用户状态](#平台用户状态-userstatus)

- **状态转换接口**：
  - 启用：`PUT /internal/user/{id}/enable`（将 INIT/DISABLED → ACTIVE，需`user:enable`权限）
  - 禁用：`PUT /internal/user/{id}/disable`（将 ACTIVE/INIT → DISABLED，需`user:disable`权限）
- **业务规则**：
  - 用户状态影响全局登录能力
  - `DISABLED` 用于管理员手动停用用户（如员工离职），DISABLED 状态可随时恢复为 ACTIVE
  - 登录锁定不在此层面管理，而是租户维度（见 3.2 节）

#### 3.2 租户用户状态管理

> 状态枚举及转换规则详见 [状态定义 - 租户用户状态](#租户用户状态-tenantuserstatus)

- **状态转换接口**：
  - 启用：`PUT /member/{userId}/enable`（需`member:enable`权限）
  - 禁用：`PUT /member/{userId}/disable`（需`member:disable`权限）
  - 解锁：`PUT /member/{userId}/unlock`（将 LOCKED → ACTIVE，需`member:enable`权限）
- **业务规则**：
  - 租户用户状态只影响在该租户内的访问权限
  - 用户可能在一个租户内被锁定或禁用，在其他租户仍可正常访问
  - `LOCKED` 由系统自动触发（在该租户内连续登录失败 5 次），30 分钟后自动解锁
  - 即使租户用户状态正常，平台用户状态异常时仍无法登录

### 4. 用户权限管理

#### 4.1 用户角色绑定
- **功能描述**：为用户分配租户内角色
- **操作类型**：
  - 绑定角色：`POST /member/{userId}/role`（请求体包含 `roleId`，需`member:role-bind`权限）
  - 解绑角色：`PUT /member/{userId}/role/unbind`（请求体包含 `roleId`，需`member:role-unbind`权限）
  - 查询绑定：`GET /member/{userId}/role`（需`member:role-query`权限）
- **业务规则**：
  - 一个用户可以绑定多个角色
  - 角色必须属于当前租户
  - 角色解绑不影响其他租户的角色绑定
  - 不能解绑用户的最后一个角色（至少保留一个角色，保证用户始终有基础权限）
  - 注：此处限制的是用户不能没有角色，但角色本身可以没有任何权限（由角色权限管理控制）

#### 4.2 权限校验
- **功能描述**：检查用户是否拥有特定权限
- **校验维度**：
  - 权限编码（如`member:create`）
  - 作用域（平台、租户、部门、项目）
  - 作用域ID（如租户ID、部门ID）
- **实现方式**：通过`@PreAuthorize("@rbacService.hasPermission('permission:code')")`注解

### 5. 用户认证管理

> 认证相关需求（登录、注册、密码管理、Token 管理、验证码等）已独立为 [认证管理需求文档](auth.md)，此处不再重复。

### 6. 用户关联管理

#### 6.1 部门关联
- **功能描述**：将用户关联到部门
- **数据表**：`sys_user_dept`
- **业务规则**：
  - 一个用户在同一租户内可属于多个部门
  - 部门必须属于当前租户
- **API接口**：详见 [部门管理需求文档](dept_manager.md) 的 `/dept/{id}/member` 和 `/member/{userId}/dept` 系列接口

#### 6.2 工作空间关联
- **功能描述**：待规划
- **业务场景**：用户在不同工作空间可能有不同权限

## 非功能需求

### 1. 性能要求
- 用户查询响应时间：< 500ms（1000条记录内）
- 用户登录验证时间：< 200ms
- 权限校验时间：< 50ms

### 2. 安全性要求
- 密码加密存储（BCrypt）
- 登录失败锁定机制（连续5次失败锁定30分钟）
- Token有效期控制（AccessToken + RefreshToken）
- 防重放攻击
- 敏感信息脱敏（日志、接口返回中邮箱/手机号部分掩码）

### 3. 可用性要求
- 系统可用性：99.9%
- 用户数据备份与恢复
- 操作审计日志

### 4. 扩展性要求
- 支持用户自定义字段
- 支持第三方认证集成（OAuth2.0、LDAP）
- 支持多语言用户信息

## 数据模型

### 核心数据表

#### 1. 系统用户表 (`sys_user`)

> 平台级用户表，存储用户的全局身份信息和密码。`username` 不在此表中——用户在每个租户中的登录名存储在 `sys_user_tenant` 中。

```sql
CREATE TABLE sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    password    VARCHAR(255) NOT NULL COMMENT 'BCrypt加密密码',
    email       VARCHAR(128) DEFAULT NULL COMMENT '邮箱，全局唯一（NULL表示未设置）',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号，全局唯一（NULL表示未设置）',
    status      TINYINT     NOT NULL DEFAULT 0 COMMENT '状态: 0=INIT,1=ACTIVE,2=DISABLED',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT      DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT      DEFAULT NULL COMMENT '修改人ID',
    CONSTRAINT chk_email_or_phone CHECK (email IS NOT NULL OR phone IS NOT NULL),
    UNIQUE KEY uk_email (email),
    UNIQUE KEY uk_phone (phone),
    KEY idx_status (status)
)
```

> **关于 UNIQUE 约束与 NULL**：MySQL 中 `UNIQUE` 约束允许多个 NULL 值，因此 `email` 和 `phone` 列的 UNIQUE 约束只对非 NULL 值生效。这意味着允许多个用户不设置邮箱，但不允许两个用户设置相同的邮箱。

#### 2. 用户-租户关联表 (`sys_user_tenant`)

> 此表是用户在租户内的身份凭证。`username` 是用户在该租户内的登录名。

```sql
CREATE TABLE sys_user_tenant (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id     BIGINT      NOT NULL COMMENT '平台用户ID',
    tenant_id   BIGINT      NOT NULL COMMENT '租户ID',
    username    VARCHAR(64) NOT NULL COMMENT '租户内用户名（登录凭证）',
    status      TINYINT     NOT NULL DEFAULT 0 COMMENT '状态: 0=INACTIVE,1=ACTIVE,2=LOCKED,3=DISABLED,4=EXPIRED',
    login_fail_count INT         NOT NULL DEFAULT 0 COMMENT '连续登录失败次数',
    login_fail_at   TIMESTAMP   DEFAULT NULL COMMENT '最近一次登录失败时间',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT      DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT      DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uk_user_tenant (user_id, tenant_id),
    UNIQUE KEY uk_tenant_user (tenant_id, username),
    KEY idx_user_id (user_id),
    KEY idx_tenant_id (tenant_id)
)
```

> **注意**：如果采用"用户名全局唯一"的方案（见 5.1 节登录凭证说明），应移除 `uk_tenant_user` 索引，改为在 `username` 列上创建全局唯一索引 `UNIQUE KEY uk_username (username)`。

#### 3. 用户-角色关联表 (`sys_user_role`)
```sql
CREATE TABLE sys_user_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT NOT NULL COMMENT '租户ID',
    user_id     BIGINT NOT NULL COMMENT '用户ID',
    role_id     BIGINT NOT NULL COMMENT '角色ID',
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uq_user_role (tenant_id, user_id, role_id),
    KEY idx_user_id (user_id),
    KEY idx_role_id (role_id)
)
```

#### 4. 用户-部门关联表 (`sys_user_dept`)
```sql
CREATE TABLE sys_user_dept (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT NOT NULL COMMENT '租户ID',
    user_id     BIGINT NOT NULL COMMENT '用户ID',
    dept_id     BIGINT NOT NULL COMMENT '部门ID',
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    created_by  BIGINT DEFAULT NULL COMMENT '创建人ID',
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    updated_by  BIGINT DEFAULT NULL COMMENT '修改人ID',
    UNIQUE KEY uq_user_dept (tenant_id, user_id, dept_id),
    KEY idx_user_id (user_id),
    KEY idx_dept_id (dept_id)
)
```

### 数据关系
```
sys_user (1) ↔ (n) sys_user_tenant (n) ↔ (1) sys_tenant
sys_user_tenant (1) ↔ (n) sys_user_role (n) ↔ (1) sys_role
sys_user_tenant (1) ↔ (n) sys_user_dept (n) ↔ (1) sys_dept
sys_role (n) ↔ (n) sys_permission (通过 sys_role_permission)
```

> **外键约束说明**：上述 DDL 未定义物理外键约束，这是微服务架构中的常见做法。数据一致性通过以下方式保证：
> - 应用层在插入/更新前校验关联数据存在性
> - 用户停用时同步清理其所有租户关联（如禁用租户用户、解绑角色）
> - 定时任务校验孤儿数据

## 权限设计

### 权限编码规范
- 格式：`资源:操作`
- 示例：`user:create`, `member:query`, `role:bind`

### 用户管理权限矩阵

#### 平台级权限 (`scope_type = 'PLATFORM'`)
| 权限编码 | 操作 | 描述 | 默认角色 |
|---------|------|------|----------|
| `user:create` | 创建 | 创建平台用户 | Platform-Administrator |
| `user:update` | 更新 | 更新平台用户 | Platform-Administrator |
| `user:query` | 查询 | 查询平台用户列表 | Platform-Administrator |
| `user:view` | 查看 | 查看平台用户详情 | Platform-Administrator |
| `user:disable` | 禁用 | 禁用平台用户 | Platform-Administrator |
| `user:enable` | 启用 | 启用平台用户 | Platform-Administrator |

#### 租户级权限 (`scope_type = 'TENANT'`)
| 权限编码 | 操作 | 描述 | 默认角色 |
|---------|------|------|----------|
| `member:create` | 创建 | 添加成员到本租户 | Tenant-Administrator |
| `member:update` | 更新 | 更新成员信息 | Tenant-Administrator |
| `member:query` | 查询 | 查询本租户成员列表 | Tenant-Administrator |
| `member:view` | 查看 | 查看成员详情 | Tenant-Administrator |
| `member:disable` | 禁用 | 禁用本租户内成员 | Tenant-Administrator |
| `member:enable` | 启用 | 启用/解锁本租户内成员 | Tenant-Administrator |
| `member:role-bind` | 绑定 | 绑定成员角色 | Tenant-Administrator |
| `member:role-unbind` | 解绑 | 解绑成员角色 | Tenant-Administrator |
| `member:role-query` | 查询 | 查询成员角色绑定 | Tenant-Administrator |

## API 设计

### 认证相关接口
| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/auth/register` | 用户注册 | 无 |
| POST | `/auth/login-temp` | 临时登录（双阶段） | 无 |
| POST | `/auth/select-tenant` | 选择租户 | ROLE_TEMP_USER |
| POST | `/auth/login` | 直接登录 | 无 |
| POST | `/auth/refresh-token` | 刷新Token | 有效RefreshToken |
| POST | `/auth/logout` | 登出 | 已认证 |
| GET | `/auth/current` | 当前用户信息 | 已认证 |

### 平台用户管理接口 (`/internal/user`)
| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/internal/user` | 创建平台用户 | `user:create` |
| PUT | `/internal/user/{id}` | 更新平台用户 | `user:update` |
| GET | `/internal/user` | 分页查询用户 | `user:query` |
| GET | `/internal/user/detail/{id}` | 用户详情 | `user:query` |
| GET | `/internal/user/exists/email` | 检查邮箱存在 | `user:query` |
| GET | `/internal/user/exists/phone` | 检查手机号存在 | `user:query` |
| PUT | `/internal/user/{id}/enable` | 启用用户 | `user:enable` |
| PUT | `/internal/user/{id}/disable` | 禁用用户 | `user:disable` |
| PUT | `/internal/user/{id}/change-password` | 修改密码 | 已认证（本人）或 `user:update` |

### 成员管理接口 (`/member`)

> 租户管理员操作本租户内的成员，`tenantId` 从当前 Token 中获取，无需在路径中传递。

| 方法 | 路径 | 描述 | 权限要求 |
|------|------|------|----------|
| POST | `/member` | 添加成员到本租户 | `member:create` |
| GET | `/member` | 分页查询本租户成员 | `member:query` |
| GET | `/member/exists/username` | 检查用户名存在 | `member:query` |
| GET | `/member/{userId}` | 成员详情 | `member:view` |
| PUT | `/member/{userId}` | 更新成员信息 | `member:update` |
| PUT | `/member/{userId}/enable` | 启用/解锁成员 | `member:enable` |
| PUT | `/member/{userId}/disable` | 禁用成员 | `member:disable` |
| PUT | `/member/{userId}/unlock` | 解锁成员 | `member:enable` |
| GET | `/member/{userId}/role` | 查询成员角色 | `member:role-query` |
| POST | `/member/{userId}/role` | 绑定成员角色 | `member:role-bind` |
| PUT | `/member/{userId}/role/unbind` | 解绑成员角色 | `member:role-unbind` |

## 业务流程

### 用户注册流程
```mermaid
graph TD
    A[用户提交注册信息] --> B[验证信息格式]
    B --> C[检查邮箱/手机全局唯一性]
    C --> D[校验密码策略]
    D --> E[创建个人租户]
    E --> F[创建平台用户账户 - 状态ACTIVE]
    F --> G[创建租户用户关联 - 状态ACTIVE]
    G --> H[引用TENANT_ADMIN模板创建管理员角色]
    H --> I[绑定角色到用户]
    I --> J[返回注册成功]
```

### 用户登录流程
```mermaid
graph TD
    A[用户输入用户名+密码] --> B[根据用户名查找匹配的租户用户记录]
    B --> C{验证平台用户密码}
    C -->|失败| D[记录该租户下登录失败次数]
    D --> E{该租户下失败次数>=5?}
    E -->|是| F[锁定该租户下的用户账号]
    E -->|否| G[返回密码错误]
    C -->|成功| H[重置失败次数]
    H --> I{用户属于多个租户且仅一个租户ACTIVE?}
    I -->|是且仅一个| J[直接返回AccessToken和RefreshToken]
    I -->|否或有多个| K[返回临时Token和可用租户列表]
    K --> L[用户选择租户]
    L --> M[验证用户在租户内状态正常]
    M --> N[返回AccessToken和RefreshToken]
```

### 用户状态转换

> 状态枚举及完整转换规则详见 [状态定义](#状态定义) 章节。

```
平台用户:
  INIT     ↔ ACTIVE   （设置密码 / 管理员操作）
  INIT     ↔ DISABLED （管理员操作）
  ACTIVE   ↔ DISABLED （管理员停用 / 启用）

租户用户:
  INACTIVE ↔ ACTIVE    （管理员激活 / 管理员停用）
  ACTIVE   ↔ DISABLED （管理员停用 / 启用）
  ACTIVE   ↔ EXPIRED  （订阅到期系统自动 / 续订自动恢复）
  ACTIVE   ↔ LOCKED   （登录失败5次系统锁定 / 管理员解锁或30分钟自动解锁）
  INACTIVE ↔ DISABLED （管理员操作）
  EXPIRED  ↔ DISABLED （管理员停用 / 续订后仍可被管理员手动停用）
  INACTIVE ↔ LOCKED   （管理员操作）
  EXPIRED  ↔ LOCKED   （管理员操作）
  LOCKED   ↔ DISABLED （管理员操作）
  * LOCKED 可自动恢复为 ACTIVE（30分钟超时）
```


## 功能实现状态

> 图例：✅ 已实现 · ⬜ 未实现 · ⚠️ 部分实现（路径/行为与文档不一致）
>
> 优先级：🔴 高 · 🟡 中 · 🟢 低 · 🔵 依赖基础设施

### 认证相关接口 (`/auth`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/auth/register` | 用户注册 | ⬜ 未实现 | 🔴 高 |
| POST | `/auth/login-temp` | 临时登录（双阶段） | ✅ 已实现 | — |
| POST | `/auth/select-tenant` | 选择租户 | ✅ 已实现 | — |
| POST | `/auth/login` | 直接登录 | ✅ 已实现 | — |
| POST | `/auth/refresh-token` | 刷新Token | ⬜ 未实现（依赖 Redis） | 🔵 依赖基础设施 |
| POST | `/auth/logout` | 登出 | ⬜ 未实现（依赖 Redis） | 🔵 依赖基础设施 |
| GET | `/auth/current` | 当前用户信息 | ✅ 已实现 | — |

### 平台用户管理接口 (`/internal/user`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/internal/user` | 创建平台用户 | ✅ 已实现 | — |
| PUT | `/internal/user/{id}` | 更新平台用户 | ⚠️ 路径不匹配，实际为 `PUT /internal/user`（无路径变量） | 🟡 中 |
| GET | `/internal/user` | 分页查询用户 | ✅ 已实现 | — |
| GET | `/internal/user/detail/{id}` | 用户详情 | ✅ 已实现 | — |
| GET | `/internal/user/exists/email` | 检查邮箱存在 | ✅ 已实现 | — |
| GET | `/internal/user/exists/phone` | 检查手机号存在 | ⬜ 未实现 | 🔴 高 |
| PUT | `/internal/user/{id}/enable` | 启用用户 | ✅ 已实现 | — |
| PUT | `/internal/user/{id}/disable` | 禁用用户 | ✅ 已实现 | — |
| PUT | `/internal/user/{id}/change-password` | 修改密码 | ⬜ 未实现 | 🔴 高 |

### 成员管理接口 (`/member`)
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/member` | 添加成员到本租户 | ⬜ 未实现 | 🔴 高 |
| GET | `/member` | 分页查询本租户成员 | ⚠️ 路径需从 `/tenant-user` 改为 `/member` | 🟡 中 |
| GET | `/member/exists/username` | 检查用户名存在 | ⬜ 未实现 | 🔴 高 |
| GET | `/member/{userId}` | 成员详情 | ⚠️ 路径需从 `/tenant-user/.../detail` 改为 `/member/{userId}` | 🟡 中 |
| PUT | `/member/{userId}` | 更新成员信息 | ⚠️ 路径需从 `/tenant-user/.../update` 改为 `/member/{userId}` | 🟡 中 |
| PUT | `/member/{userId}/enable` | 启用/解锁成员 | ⚠️ 路径需从 `/tenant-user/.../enable` 改为 `/member/{userId}/enable` | 🟡 中 |
| PUT | `/member/{userId}/disable` | 禁用成员 | ⚠️ 路径需从 `/tenant-user/.../disable` 改为 `/member/{userId}/disable` | 🟡 中 |
| PUT | `/member/{userId}/unlock` | 解锁成员 | ⬜ 未实现 | 🟡 中 |
| GET | `/member/{userId}/role` | 查询成员角色 | ⚠️ 路径需从 `/tenant-user/.../role` 改为 `/member/{userId}/role` | 🟡 中 |
| POST | `/member/{userId}/role` | 绑定成员角色 | ⚠️ 路径需从 `/tenant-user/.../role` 改为 `/member/{userId}/role` | 🟡 中 |
| PUT | `/member/{userId}/role/unbind` | 解绑成员角色 | ⬜ 未实现 | 🟡 中 |

### 需修正的已实现接口
> 以下接口已实现但路径与本文档设计不一致：
> 1. ⚠️ `PUT /internal/user` → 应改为 `PUT /internal/user/{id}`，增加路径变量
> 2. ⚠️ 成员管理系列接口路径需从 `/tenant-user` 统一改为 `/member`

### 待办事项

> 以下为非接口层面的待办事项，与上方接口实现状态不重复。

#### 基础设施
- [ ] 引入 Redis，实现 Token 黑名单机制（支持登出/改密后立即失效 AccessToken）
- [ ] 实现 RefreshToken 存储在服务端（支持主动失效和 Rotation 策略）
- [ ] 实现密码历史记录（不可与最近 3 次历史密码重复）
- [ ] 实现密码重置功能（通过邮箱/手机验证码）

#### 数据与迁移
- [ ] 用户注册流程改造：注册时需引用 `TENANT_ADMIN` 模板创建角色（依赖角色模板机制实现）
- [ ] 确定用户名唯一性方案：选择全局唯一（方案 A）或邮箱/手机号登录（方案 B）
- [ ] 接口返回中邮箱和手机号脱敏实现（如 `138****1234`）

#### 部门关联（待规划）
- [ ] 设计部门管理需求文档
- [ ] 实现 `sys_user_dept` 相关接口（部门关联/查询/移除）
- [ ] 部门成员管理需与 DEPARTMENT 作用域角色配合

## 附录

### 错误码定义
| 错误码 | 描述 | 解决方案 |
|--------|------|----------|
| 1001 | 邮箱已存在 | 使用其他邮箱或找回账户 |
| 1002 | 手机号已存在 | 使用其他手机号或找回账户 |
| 1003 | 租户内用户名已存在 | 使用其他用户名 |
| 1004 | 密码不符合策略 | 密码需8位以上，包含大小写字母和数字 |
| 1005 | 原密码错误 | 输入正确的原密码 |
| 1006 | 用户不存在 | 检查用户ID或联系管理员 |
| 1007 | 用户已被停用 | 联系管理员启用账户 |
| 1008 | 用户在该租户内已被锁定 | 等待30分钟自动解锁或联系租户管理员 |
| 1009 | 用户不属于该租户 | 选择正确的租户或联系管理员 |
| 1010 | 租户用户未激活 | 联系租户管理员激活 |
| 1011 | 用户在租户内订阅已到期 | 续订服务 |
| 1012 | 不能解绑用户的最后一个角色 | 请先绑定新角色再解绑 |

### 安全规范
1. **密码安全**
   - 前端传输需加密（HTTPS）
   - 后端存储需哈希加密（BCrypt，强度因子 >= 10）
   - 密码不得明文显示或日志记录
   - 密码修改后应使所有已颁发的 Token 失效

2. **Token安全**
   - 临时Token有效期5分钟
   - AccessToken有效期24小时
   - RefreshToken有效期7天
   - Token需包含用户ID和租户ID
   - Token需签名防篡改
   - **当前阶段**：AccessToken 为纯无状态 JWT，签发后无法主动撤回，仅依赖过期时间失效
   - **目标阶段**：引入 Redis 后，RefreshToken 存储在服务端支持主动失效；AccessToken 通过黑名单机制支持登出/改密后立即失效
   - 密码修改后应使所有已颁发的 Token 失效（当前阶段仅 RefreshToken 层面生效，AccessToken 需等过期）

3. **接口安全**
   - 敏感操作需二次验证
   - 重要操作需记录审计日志
   - 防暴力破解（连续登录失败5次锁定30分钟）
   - 防重放攻击（接口幂等性 + nonce/时间戳校验）

4. **数据安全**
   - 接口返回中邮箱和手机号应脱敏（如 `138****1234`）
   - 日志中不得记录密码、Token 等敏感信息
   - 分页查询需限制最大返回条数

---
*文档版本：1.4*
*更新日期：2026-03-21*
*适用系统：Authorized 多租户权限管理系统*
