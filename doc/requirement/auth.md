# 认证管理需求文档

## 文档概述

本文档描述了 Authorized 系统的认证（Authentication）功能需求。认证是系统的入口模块，负责用户身份验证、Token 管理、密码管理、验证码等。认证与权限（Authorization）分离，认证关注"你是谁"，权限关注"你能做什么"。

> 权限相关需求详见 [角色与权限管理需求文档](role_manager.md)。

## 项目背景

> Authorized 是一个基于 Spring Boot 3 的多租户 RBAC 权限管理系统。项目背景详见 [用户管理需求文档](user_manager.md)。

系统认证有以下特殊性：

- **多租户认证**：一个用户可属于多个租户，登录后需选择目标租户
- **双阶段登录**：用户先验证身份，再选择租户获取权限
- **三种 Token**：临时Token、AccessToken、RefreshToken 各司其职

## 核心概念

### 1. 登录凭证

用户登录使用 `sys_user_tenant.username`（租户内用户名），而非邮箱或手机号。

| 标识 | 存储位置 | 唯一范围 | 用途 |
|------|---------|---------|------|
| username | `sys_user_tenant` | 租户内唯一 | 登录凭证 |
| email | `sys_user` | 全局唯一 | 密码重置、通知 |
| phone | `sys_user` | 全局唯一 | 密码重置、通知 |

> **设计原因**：同一个自然人在不同租户中可能使用不同的用户名。

### 2. Token 体系

| Token 类型 | 有效期 | 用途 | 存储位置 |
|-----------|--------|------|---------|
| 临时Token | 5分钟 | 双阶段登录中间态 | 仅服务端签发，不持久化 |
| AccessToken | 24小时 | 接口访问凭证 | 无状态 JWT，客户端存储 |
| RefreshToken | 7天 | 刷新 AccessToken | 当前：客户端存储；目标：服务端持久化（Redis） |

**Token 内容（JWT Payload）**：
```
{
  "userId": "平台用户ID",
  "tenantId": "当前租户ID",     // 临时Token无此字段
  "username": "租户内用户名",
  "roles": ["TENANT_ADMIN", "MEMBER"],  // 用户角色列表
  "type": "ACCESS | REFRESH | TEMP",
  "iat": "签发时间",
  "exp": "过期时间"
}
```

> **权限不在 JWT 中**：JWT 仅包含角色列表，不包含权限编码列表。权限校验通过 `@PreAuthorize` 注解在每次请求时从数据库实时查询（含模板继承），确保角色/权限变更立即生效，避免 Token 签发后权限不一致的问题。

> **当前阶段**：AccessToken 为纯无状态 JWT，签发后无法主动撤回，仅依赖过期时间失效。
>
> **目标阶段**：引入 Redis 后，RefreshToken 存储在服务端支持主动失效；AccessToken 通过黑名单机制支持登出/改密后立即失效。

### 3. 并发登录策略

> **当前策略**：允许多设备同时登录，不主动踢掉旧会话。

| 维度 | 说明 |
|------|------|
| 多设备 | 同一用户可在多个设备同时持有有效 Token |
| Token 独立 | 每次登录生成独立的 AccessToken 和 RefreshToken |
| 登出范围 | 登出仅使当前 Token 失效，不影响其他设备的会话 |
| 目标阶段 | 引入 Redis 后，可支持单设备登录策略（新登录踢掉旧会话） |

### 4. 登录锁定机制

登录锁定是**租户维度**的行为：

| 维度 | 说明 |
|------|------|
| 锁定条件 | 在同一租户内连续登录失败 5 次 |
| 锁定状态 | `sys_user_tenant.status` → `LOCKED` |
| 自动解锁 | 30 分钟后系统自动解锁 |
| 手动解锁 | `PUT /member/{userId}/unlock`（需 `member:enable` 权限） |
| 跨租户独立 | 用户在租户 A 被锁定不影响在租户 B 登录 |

## 功能需求

### 1. 用户注册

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
- **API接口**：`POST /auth/register`（待实现）

### 2. 用户登录

#### 2.1 直接登录
- **功能描述**：用户名 + 密码 + 租户ID 一步完成登录
- **API接口**：`POST /auth/login`
- **输入参数**：
  - username（租户内用户名）
  - password（明文密码）
  - tenantId（租户ID）
- **业务流程**：
  1. 根据 `tenantId + username` 查找 `sys_user_tenant` 记录
  2. 校验租户用户状态（INACTIVE/DISABLED/EXPIRED/LOCKED 拒绝登录）
  3. 校验平台用户状态（INIT/DISABLED 拒绝登录）
  4. 验证密码（BCrypt 比对）
  5. 密码错误：记录失败次数 + 时间，达到 5 次锁定该租户用户
  6. 密码正确：重置失败次数，生成 AccessToken + RefreshToken 返回
- **返回信息**：AccessToken、RefreshToken、租户信息、用户基本信息

#### 2.2 双阶段登录
- **适用场景**：用户忘记自己属于哪个租户，或用户名在多个租户中存在

**阶段一：临时登录**
- **API接口**：`POST /auth/login-temp`
- **输入参数**：
  - username（跨租户唯一）或 email 或 phone
  - password（明文密码）
- **业务流程**：
  1. 根据输入凭证跨所有租户查找匹配的用户记录
  2. 验证密码
  3. 筛选出状态正常的租户列表（ACTIVE）
  4. 生成临时 Token（5 分钟有效）
- **返回信息**：临时Token、可用租户列表（租户ID、租户名称、租户内用户名）

**阶段二：选择租户**
- **API接口**：`POST /auth/select-tenant`
- **输入参数**：
  - tenantId（从临时登录返回的列表中选择）
- **前置条件**：请求头携带有效的临时 Token
- **业务流程**：
  1. 校验临时 Token 有效性
  2. 校验用户在该租户内的状态正常
  3. 生成 AccessToken + RefreshToken 返回
- **返回信息**：AccessToken、RefreshToken、租户信息、用户基本信息

> **用户名跨租户唯一性**：当前设计中 `username` 仅在租户内唯一（`uk_tenant_user`）。双阶段登录需先确定唯一性方案：
> - **方案A（推荐）**：要求 `username` 全局唯一
> - **方案B**：临时登录接口改为输入邮箱/手机号（天然全局唯一）

### 3. Token 管理

#### 3.1 刷新 Token
- **API接口**：`POST /auth/refresh-token`
- **输入参数**：RefreshToken
- **业务流程**：
  1. 校验 RefreshToken 有效性和签名
  2. 校验用户在对应租户内状态正常
  3. 生成新的 AccessToken 返回
  4. RefreshToken 保持不变，不采用 Rotation 策略（当前阶段简化实现；目标阶段引入 Redis 后可升级为 Rotation）
- **返回信息**：新的 AccessToken
- **状态**：待实现（依赖 Redis）

#### 3.2 登出
- **API接口**：`POST /auth/logout`
- **前置条件**：请求头携带有效的 AccessToken
- **业务流程**：
  - 当前阶段：仅作客户端侧清理（清除本地存储的 Token）
  - 目标阶段：将 AccessToken 加入 Redis 黑名单，使 RefreshToken 失效
- **状态**：待实现（依赖 Redis）

#### 3.3 获取当前用户信息
- **API接口**：`GET /auth/current`
- **前置条件**：请求头携带有效的 AccessToken
- **返回信息**：
  - 平台用户基本信息（ID、邮箱、手机号）
  - 租户关联信息（用户名、状态）
  - 当前租户信息（租户ID、租户名称）
  - 角色列表（权限编码从数据库实时加载，不包含在 Token 中）

### 4. 密码管理

#### 4.1 密码修改
- **API接口**：`PUT /auth/change-password`
- **前置条件**：请求头携带有效的 AccessToken
- **输入参数**：
  - oldPassword（原密码）
  - newPassword（新密码）
- **业务规则**：
  - 验证原密码正确
  - 新密码必须符合密码策略
  - 新密码不可与最近 3 次历史密码重复
  - 修改成功后使当前 Token 失效（目标阶段）
- **状态**：待实现

> 原 `user_manager.md` 中的路径 `PUT /internal/user/{id}/change-password` 改为本路径，任何人修改自己的密码不需要额外权限。

#### 4.2 密码重置
- **适用场景**：用户忘记密码，无法登录
- **重置流程**：
  1. 用户提交邮箱/手机号 → `POST /auth/forgot-password`
  2. 系统发送验证码（邮件/短信）
  3. 用户提交验证码 + 新密码 → `POST /auth/reset-password`
  4. 系统校验验证码，更新密码
- **业务规则**：
  - 验证码有效期 10 分钟
  - 同一邮箱/手机号 60 秒内不可重复发送
  - 验证码错误 5 次后失效，需重新获取
  - 密码重置成功后使该用户所有 Token 失效（目标阶段）
  - 密码重置成功后解锁该用户在所有租户的 LOCKED 状态
- **状态**：待实现（依赖短信/邮件服务）

#### 4.3 密码策略
| 规则 | 说明 |
|------|------|
| 最小长度 | 8 位 |
| 字符要求 | 同时包含大写字母、小写字母和数字 |
| 特殊字符 | 建议包含，不强制 |
| 历史密码 | 不可与最近 3 次历史密码重复 |
| 加密存储 | BCrypt，强度因子 >= 10 |

### 5. 验证码管理

> 验证码服务支持密码重置、注册验证等场景。

#### 5.1 发送验证码
- **API接口**：`POST /auth/captcha/send`
- **输入参数**：
  - target（邮箱或手机号）
  - type（用途：`RESET_PASSWORD` / `REGISTER` / `BIND_PHONE` / `BIND_EMAIL`）
- **业务规则**：
  - 同一 target + type 60 秒内不可重复发送
  - 验证码有效期 10 分钟
  - 验证码格式：6 位数字
  - 发送频率限制：同一 IP 每小时最多 10 次
- **状态**：待实现（依赖短信/邮件服务）

#### 5.2 校验验证码
- **功能描述**：内部接口，供密码重置等场景调用，不暴露为 HTTP 接口
- **业务规则**：
  - 验证码错误 5 次后失效
  - 验证码使用一次后失效

### 6. 第三方认证（预留）

> 当前阶段不实现，预留接口设计。

#### 6.1 OAuth2.0 登录
- **支持的提供商**（预留）：GitHub、Google、微信
- **登录流程**：
  1. 前端跳转到第三方授权页面
  2. 用户授权后回调到系统，携带 authorization_code
  3. 后端用 code 换取 access_token，查询用户信息
  4. 匹配或创建平台用户，创建租户关联
  5. 生成系统 Token 返回
- **绑定接口**（已登录用户绑定第三方账号）：
  - 绑定：`POST /auth/oauth/bind`（需已认证）
  - 解绑：`PUT /auth/oauth/unbind`（需已认证）

#### 6.2 LDAP 登录（预留）
- 适用于企业内部部署场景
- 通过 LDAP 协议验证用户名密码
- 首次登录自动创建平台用户

## API 设计

### 认证接口 (`/auth`)

> 所有认证接口均为公开接口或仅需 Token 认证，无需 RBAC 权限。

#### 登录注册

| 方法 | 路径 | 描述 | 认证要求 | 状态 |
|------|------|------|---------|------|
| POST | `/auth/register` | 用户注册 | 无 | ⬜ 待实现 |
| POST | `/auth/login` | 直接登录 | 无 | ✅ 已实现 |
| POST | `/auth/login-temp` | 临时登录（双阶段） | 无 | ✅ 已实现 |
| POST | `/auth/select-tenant` | 选择租户 | 临时Token | ✅ 已实现 |

#### Token 管理

| 方法 | 路径 | 描述 | 认证要求 | 状态 |
|------|------|------|---------|------|
| POST | `/auth/refresh-token` | 刷新Token | 有效RefreshToken | ⬜ 待实现（依赖 Redis） |
| POST | `/auth/logout` | 登出 | 已认证 | ⬜ 待实现（依赖 Redis） |
| GET | `/auth/current` | 当前用户信息 | 已认证 | ✅ 已实现 |

#### 密码管理

| 方法 | 路径 | 描述 | 认证要求 | 状态 |
|------|------|------|---------|------|
| PUT | `/auth/change-password` | 修改密码 | 已认证 | ⬜ 待实现 |
| POST | `/auth/forgot-password` | 发起密码重置 | 无 | ⬜ 待实现（依赖短信/邮件） |
| POST | `/auth/reset-password` | 执行密码重置 | 无（需验证码） | ⬜ 待实现（依赖短信/邮件） |

#### 验证码

| 方法 | 路径 | 描述 | 认证要求 | 状态 |
|------|------|------|---------|------|
| POST | `/auth/captcha/send` | 发送验证码 | 无（频率限制） | ⬜ 待实现（依赖短信/邮件） |

#### 第三方认证（预留）

| 方法 | 路径 | 描述 | 认证要求 | 状态 |
|------|------|------|---------|------|
| GET | `/auth/oauth/{provider}` | 获取第三方授权URL | 无 | ⬜ 预留 |
| POST | `/auth/oauth/{provider}/callback` | 第三方授权回调 | 无 | ⬜ 预留 |
| POST | `/auth/oauth/bind` | 绑定第三方账号 | 已认证 | ⬜ 预留 |
| PUT | `/auth/oauth/unbind` | 解绑第三方账号 | 已认证 | ⬜ 预留 |

## 功能实现状态

> 图例：✅ 已实现 · ⬜ 未实现 · ⚠️ 部分实现（路径/行为与文档不一致）
>
> 优先级：🔴 高 · 🟡 中 · 🟢 低 · 🔵 依赖基础设施

### 基础接口
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/auth/login` | 直接登录 | ✅ 已实现 | — |
| POST | `/auth/login-temp` | 临时登录（双阶段） | ✅ 已实现 | — |
| POST | `/auth/select-tenant` | 选择租户 | ✅ 已实现 | — |
| GET | `/auth/current` | 当前用户信息 | ✅ 已实现 | — |

### 待实现接口
| 方法 | 路径 | 描述 | 状态 | 优先级 |
|------|------|------|------|--------|
| POST | `/auth/register` | 用户注册 | ⬜ 未实现 | 🔴 高 |
| PUT | `/auth/change-password` | 修改密码 | ⬜ 未实现 | 🔴 高 |
| POST | `/auth/forgot-password` | 发起密码重置 | ⬜ 未实现（依赖短信/邮件） | 🟡 中 |
| POST | `/auth/reset-password` | 执行密码重置 | ⬜ 未实现（依赖短信/邮件） | 🟡 中 |
| POST | `/auth/captcha/send` | 发送验证码 | ⬜ 未实现（依赖短信/邮件） | 🟡 中 |
| POST | `/auth/refresh-token` | 刷新Token | ⬜ 未实现（依赖 Redis） | 🔵 依赖基础设施 |
| POST | `/auth/logout` | 登出 | ⬜ 未实现（依赖 Redis） | 🔵 依赖基础设施 |

### 待办事项

#### 基础设施
- [ ] 引入 Redis，实现 AccessToken 黑名单和 RefreshToken 服务端存储
- [ ] 集成短信服务（如阿里云短信、Twilio）
- [ ] 集成邮件服务（如 SMTP、SendGrid）
- [ ] 实现验证码服务（发送 + 校验 + 频率限制）

#### 数据
- [ ] 新建 `sys_user_password_history` 表（密码历史记录）
- [ ] 新建 `sys_captcha` 表（验证码记录）
- [ ] 用户注册流程需引用 `TENANT_ADMIN` 模板创建角色（依赖角色模板机制）
- [ ] 确定用户名唯一性方案：全局唯一（方案 A）或邮箱/手机号登录（方案 B）
- [ ] 密码重置成功后需使该用户所有 Token 失效（依赖 Redis）

#### 路径迁移
- [ ] `PUT /internal/user/{id}/change-password` 迁移为 `PUT /auth/change-password`（改密码不需要管理员权限，仅需本人认证）

## 数据模型

### 补充数据表

> 用户表、租户用户关联表等基础表定义见 [用户管理需求文档](user_manager.md)。以下为本模块新增的数据表。

#### 1. 密码历史表 (`sys_user_password_history`)

> 记录用户密码变更历史，用于"不可与最近 3 次历史密码重复"校验。每个租户用户独立维护历史。

```sql
CREATE TABLE sys_user_password_history (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT      NOT NULL COMMENT '租户ID',
    user_id     BIGINT      NOT NULL COMMENT '平台用户ID',
    password    VARCHAR(255) NOT NULL COMMENT 'BCrypt加密后的密码哈希',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_user_tenant (tenant_id, user_id, created_at DESC)
)
```

> **清理策略**：每个用户仅保留最近 10 条记录（超出时自动清理最早的），"最近 3 次"校验基于此表按 `created_at DESC` 取前 3 条。

#### 2. 验证码表 (`sys_captcha`)

> 存储验证码发送和校验记录，支持频率限制和错误计数。

```sql
CREATE TABLE sys_captcha (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    target      VARCHAR(128) NOT NULL COMMENT '接收目标（邮箱或手机号）',
    type        VARCHAR(32)  NOT NULL COMMENT '用途: RESET_PASSWORD/REGISTER/BIND_PHONE/BIND_EMAIL',
    code        VARCHAR(16)  NOT NULL COMMENT '验证码',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '状态: 0=PENDING待校验,1=VERIFIED已通过,2=EXPIRED已过期,3=FAILED错误过多',
    fail_count  INT          NOT NULL DEFAULT 0 COMMENT '校验失败次数',
    ip_address  VARCHAR(64)  DEFAULT NULL COMMENT '发送者IP地址',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    expired_at  TIMESTAMP    NOT NULL COMMENT '过期时间',
    KEY idx_target_type (target, type, created_at DESC),
    KEY idx_ip_time (ip_address, created_at)
)
```

> **清理策略**：定时任务清理已过期且超过 24 小时的记录。

### 数据关系

```
sys_user (1) ↔ (n) sys_user_password_history（每个租户用户独立历史）
sys_captcha（独立表，通过 target 字段关联 sys_user.email/phone）
```

## 附录

### 错误码定义

| 错误码 | 描述 | 解决方案 |
|--------|------|----------|
| 5001 | 用户名或密码错误 | 检查输入或找回密码 |
| 5002 | 用户名在该租户内不存在 | 检查用户名和租户ID |
| 5003 | 用户在该租户内已被锁定 | 等待30分钟自动解锁或联系管理员 |
| 5004 | 用户在该租户内未激活 | 联系租户管理员激活 |
| 5005 | 用户在该租户内订阅已到期 | 续订服务 |
| 5006 | 用户在该租户内已被停用 | 联系租户管理员 |
| 5007 | 平台用户状态异常 | 联系平台管理员 |
| 5008 | 原密码错误 | 输入正确的原密码 |
| 5009 | 密码不符合策略 | 密码需8位以上，包含大小写字母和数字 |
| 5010 | 新密码不可与历史密码重复 | 请使用不同的密码 |
| 5011 | AccessToken 已过期 | 使用 RefreshToken 刷新或重新登录 |
| 5012 | AccessToken 无效 | 重新登录 |
| 5013 | RefreshToken 已过期或失效 | 重新登录 |
| 5014 | 临时Token 已过期 | 重新发起临时登录 |
| 5015 | 验证码错误 | 重新输入或重新获取 |
| 5016 | 验证码已过期 | 重新获取验证码 |
| 5017 | 验证码错误次数过多 | 重新获取验证码 |
| 5018 | 验证码发送过于频繁 | 请60秒后重试 |
| 5019 | 邮箱或手机号不存在 | 检查输入或联系管理员 |

### 安全规范

1. **密码安全**
   - 前端传输需加密（HTTPS）
   - 后端存储需哈希加密（BCrypt，强度因子 >= 10）
   - 密码不得明文显示或日志记录
   - 密码修改/重置后应使所有已颁发的 Token 失效（目标阶段）

2. **Token安全**
   - 临时Token有效期5分钟
   - AccessToken有效期24小时
   - RefreshToken有效期7天
   - Token需包含用户ID和租户ID
   - Token需签名防篡改
   - **当前阶段**：AccessToken 为纯无状态 JWT，签发后无法主动撤回，仅依赖过期时间失效
   - **目标阶段**：引入 Redis 后，RefreshToken 存储在服务端支持主动失效；AccessToken 通过黑名单机制支持登出/改密后立即失效

3. **接口安全**
   - 防暴力破解：连续登录失败5次锁定30分钟
   - 防重放攻击：接口幂等性 + nonce/时间戳校验
   - 验证码频率限制：同一 target 60 秒内不可重复发送，同一 IP 每小时最多 10 次
   - 验证码错误次数限制：5 次错误后失效

4. **数据安全**
   - 接口返回中邮箱和手机号应脱敏（如 `138****1234`）
   - 日志中不得记录密码、Token、验证码等敏感信息
   - 登录/密码重置等操作需记录审计日志（IP、时间、结果）

5. **第三方认证安全（预留）**
   - OAuth2.0 state 参数防 CSRF
   - 回调 URL 白名单校验
   - 第三方账号绑定需验证当前密码

---
*文档版本：1.1*
*更新日期：2026-03-21*
*适用系统：Authorized 多租户权限管理系统*
