# Authorized 项目文档

## 项目概述

Authorized 是一个基于 Spring Boot 3 的多租户 RBAC（基于角色的访问控制）权限管理系统。系统提供了完整的用户认证、租户管理、角色权限管理、部门管理和工作空间管理功能。

## 技术栈

### 后端框架
- **Spring Boot 3.2.5** - 应用框架
- **Spring Security** - 安全认证与授权
- **MyBatis-Plus** - 数据持久层
- **Flyway** - 数据库迁移管理
- **SpringDoc OpenAPI** - API 文档生成

### 数据库
- **MySQL 8.0+** - 主数据库
- **HikariCP** - 数据库连接池

### 安全与认证
- **JWT (JJWT)** - Token 认证
- **BCrypt** - 密码加密

### 工具库
- **Lombok** - 减少样板代码
- **MapStruct** - 对象映射
- **Guava** - 工具集合

### 开发环境
- **Java 17**
- **Maven** - 依赖管理

## 系统架构

### 分层架构
```
Controller层 (API接口)
    ↓
Service层 (业务逻辑)
    ↓
Dao层 (数据访问)
    ↓
数据库
```

### 安全架构
- 基于 JWT 的无状态认证
- 多租户隔离设计
- RBAC 权限控制模型
- 临时 Token 与正式 Token 双阶段认证

## 数据库设计

### 核心表结构

#### 1. 租户表 (`sys_tenant`)
- `id` - 主键ID
- `code` - 租户编码（唯一）
- `name` - 名称
- `type` - 类型(0=PLATFORM,1=PERSONAL,2=ORGANIZATION)
- `status` - 状态(0=INACTIVE,1=ACTIVE,2=DISABLED,3=EXPIRED)

#### 2. 用户表 (`sys_user`)
- `id` - 主键ID
- `password` - 密码（加密）
- `email` - 邮箱（唯一）
- `phone` - 手机号（唯一）
- `status` - 状态(0=INIT,1=ACTIVE,2=DISABLED)

#### 3. 用户-租户关联表 (`sys_user_tenant`)
- `user_id` - 用户ID
- `tenant_id` - 租户ID
- `username` - 用户名（租户内唯一）

#### 4. 角色表 (`sys_role`)
- `id` - 主键ID
- `tenant_id` - 所属租户ID
- `code` - 角色编码（租户内唯一）
- `name` - 角色名称
- `status` - 状态(1=启用,0=禁用)
- `is_built_in` - 是否系统内置角色

#### 5. 权限表 (`sys_permission`)
- `id` - 主键ID
- `code` - 权限编码（唯一，格式：`resource:action`）
- `resource` - 资源
- `action` - 操作
- `scope_type` - 权限适用作用域（PLATFORM/TENANT/DEPARTMENT/PROJECT）
- `status` - 权限状态（0=DEPRECATED弃用/1=ACTIVE正常）

#### 6. 角色-权限关联表 (`sys_role_permission`)
- `role_id` - 角色ID
- `permission_id` - 权限ID

#### 7. 用户-角色关联表 (`sys_user_role`)
- `tenant_id` - 租户ID
- `user_id` - 用户ID
- `role_id` - 角色ID

#### 8. 部门表 (`sys_dept`)
- `id` - 主键
- `tenant_id` - 租户ID
- `parent_id` - 父部门ID（0表示根部门）
- `code` - 部门编码（租户内唯一）
- `name` - 部门名称（同级不重复）
- `status` - 状态(0=禁用,1=启用)
- `description` - 部门描述
- `sort_order` - 同级排序号(升序)
- `created_at` - 创建时间
- `created_by` - 创建人ID
- `updated_at` - 更新时间
- `updated_by` - 修改人ID

#### 9. 工作空间表 (`sys_workspace`)
- `id` - 主键ID
- `tenant_id` - 租户ID
- `code` - 工作空间编码（租户内唯一）
- `name` - 工作空间名称（租户内唯一）
- `visibility` - 可见性(PUBLIC=公开,PRIVATE=私有)
- `status` - 状态(0=禁用,1=启用,2=归档)
- `description` - 工作空间描述
- `created_at` - 创建时间
- `created_by` - 创建人ID
- `updated_at` - 更新时间
- `updated_by` - 修改人ID

#### 10. 用户-部门关联表 (`sys_user_dept`)
- `tenant_id` - 租户ID
- `user_id` - 用户ID
- `dept_id` - 部门ID

#### 11. 用户-工作空间关联表 (`sys_user_workspace`)
- `tenant_id` - 租户ID
- `user_id` - 用户ID
- `workspace_id` - 工作空间ID

#### 12. 工作空间邀请表 (`sys_workspace_invite`)
- `tenant_id` - 租户ID
- `workspace_id` - 工作空间ID
- `user_id` - 被邀请用户ID
- `inviter_id` - 邀请人ID
- `status` - 邀请状态(0=待确认,1=已接受,2=已拒绝)

### 枚举类型

#### 租户状态 (`TenantStatus`)
- `INACTIVE(0)` - 未激活
- `ACTIVE(1)` - 正常启用
- `DISABLED(2)` - 被停用/冻结
- `EXPIRED(3)` - 到期（订阅/试用）

#### 用户状态 (`UserStatus`)
- `INIT(0)` - 初始化
- `ACTIVE(1)` - 正常
- `DISABLED(2)` - 禁用

#### 租户用户状态 (`TenantUserStatus`)
- `INACTIVE(0)` - 未激活
- `ACTIVE(1)` - 正常
- `LOCKED(2)` - 锁定（该租户内登录失败）
- `DISABLED(3)` - 被停用
- `EXPIRED(4)` - 到期

#### 角色状态 (`RoleStatus`)
- `DISABLED(0)` - 禁用
- `ENABLED(1)` - 启用

#### 角色类型 (`RoleScope`)
- `PLATFORM` - 平台角色
- `TENANT` - 租户角色
- `DEPARTMENT` - 部门角色
- `PROJECT` - 项目角色

#### 权限作用域 (`PermissionScope`)
- `PLATFORM` - 平台级
- `TENANT` - 租户级
- `DEPARTMENT` - 部门级
- `PROJECT` - 项目级

#### 租户类型 (`TenantType`)
- `PLATFORM` - 平台
- `PERSONAL` - 个人
- `ORGANIZATION` - 组织

## 认证流程

### 双阶段认证流程
1. **临时登录** (`POST /auth/login-temp`)
   - 验证用户名密码
   - 返回临时Token和用户所属租户列表
   - 临时Token有效期为5分钟

2. **选择租户** (`POST /auth/select-tenant`)
   - 使用临时Token和选择的租户ID
   - 验证用户是否属于该租户
   - 返回正式AccessToken
   - AccessToken有效期为24小时

3. **直接登录** (`POST /auth/login`)
   - 一次性提供用户名、密码和租户ID
   - 直接返回AccessToken

### Token 结构
- **临时Token**: 包含`scope: "TEMP"`和用户ID
- **正式Token**: 包含`scope: "ACCESS"`、用户ID和租户ID

## 权限控制

### RBAC 模型
- **用户 (User)** ↔ **角色 (Role)** ↔ **权限 (Permission)**
- 支持多租户隔离：每个租户有独立的角色和权限配置
- 支持作用域：权限可以限定在平台、租户、部门或项目级别

### 权限校验
通过 `@PreAuthorize("@rbacService.hasPermission('permission:code')")` 注解实现方法级权限控制。

示例：
```java
@PreAuthorize("@rbacService.hasPermission('tenant:create')")
public void createTenant() { ... }
```

## API 接口

### 认证接口 (`/auth`)
- `POST /auth/login-temp` - 临时登录（获取租户列表）
- `POST /auth/select-tenant` - 选择租户（获取正式Token）
- `POST /auth/login` - 直接登录
- `GET /auth/current` - 获取当前用户信息

### 租户管理接口 (`/internal/tenant`)
- `POST /internal/tenant` - 创建租户（需要`tenant:create`权限）
- `PUT /internal/tenant` - 更新租户（需要`tenant:update`权限）
- `PUT /internal/tenant/{id}/disable` - 禁用租户（需要`tenant:disable`权限）
- `PUT /internal/tenant/{id}/enable` - 启用租户（需要`tenant:enable`权限）
- `GET /internal/tenant` - 分页查询租户（需要`tenant:query`权限）
- `GET /internal/tenant/{id}` - 获取租户详情（需要`tenant:query`权限）

### 用户管理接口 (`/internal/user`)
- 用户管理功能（基于租户）

### 角色管理接口 (`/internal/role`)
- 角色管理功能（基于租户）

### 权限管理接口 (`/internal/permission`)
- 权限管理功能（平台级）

### 部门管理接口 (`/internal/dept`)
- 部门管理功能（基于租户）

### 工作空间接口 (`/internal/workspace`)
- 工作空间管理功能（基于租户）

## 项目结构

```
src/main/java/com/nova/authorized/
├── AuthorizedApplication.java          # 应用启动类
├── auth/                              # 认证相关
│   ├── AuthController.java            # 认证控制器
│   ├── AuthUser.java                  # 认证用户实体
│   ├── JwtProvider.java               # JWT工具类
│   ├── SecurityConfig.java            # 安全配置
│   ├── JwtAuthenticationFilter.java   # JWT过滤器
│   └── ...
├── config/                            # 配置类
│   ├── GlobalExceptionHandler.java    # 全局异常处理
│   ├── GlobalResponseHandler.java     # 全局响应处理
│   └── MybatisPlusConfig.java         # MyBatis-Plus配置
├── controller/                        # 控制器层
│   ├── TenantController.java          # 租户控制器
│   ├── UserController.java            # 用户控制器
│   ├── RoleController.java            # 角色控制器
│   └── ...
├── service/                           # 服务层接口
│   ├── TenantService.java
│   ├── UserService.java
│   ├── RoleService.java
│   └── ...
├── service/impl/                      # 服务层实现
│   ├── TenantServiceImpl.java
│   ├── UserServiceImpl.java
│   └── ...
├── dao/                               # 数据访问层
│   ├── TenantDao.java
│   ├── UserDao.java
│   └── ...
├── entity/                            # 实体类
│   ├── po/                            # 持久化对象
│   │   ├── Tenant.java
│   │   ├── User.java
│   │   └── ...
│   ├── dto/                           # 数据传输对象
│   │   ├── tenant/
│   │   ├── user/
│   │   └── ...
│   └── vo/                            # 视图对象
│       ├── TenantVO.java
│       ├── UserVO.java
│       └── ...
├── converter/                         # 对象转换器
│   ├── TenantConverter.java
│   ├── UserConverter.java
│   └── ...
├── enums/                             # 枚举类
│   ├── TenantStatus.java
│   ├── UserStatus.java
│   └── ...
├── common/                            # 通用类
│   ├── ApiResponse.java               # 统一响应格式
│   ├── ApiPageParam.java              # 分页参数
│   └── ...
└── exception/                         # 异常类
    └── BusinessException.java         # 业务异常
```

## 配置说明

### 数据库配置 (`application.yml`)
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/levon
    username: root
    password: root
  flyway:
    enabled: true
    locations: classpath:db/migration
mybatis-plus:
  mapper-locations: classpath*:mapper/**/*.xml
```

### 安全配置
- 端口: 8080
- Session策略: STATELESS（无状态）
- CSRF: 禁用
- 密码加密: BCrypt

## 初始数据

系统初始化时通过 Flyway 迁移脚本插入以下数据：

1. **超级租户** (`id=0, code='admin'`)
2. **超级用户** (`id=0, email='admin@123.com'`)
3. **系统角色**:
   - `Platform-Administrator` - 平台级超管
   - `Tenant-Administrator` - 租户级超管
4. **权限数据**:
   - 租户管理权限 (1001-1006)
   - 用户管理权限 (2001-2006)
   - 权限管理权限 (3001-3006)
   - 租户用户管理权限 (4001-4009)
   - 角色管理权限 (5001-5008)
5. **关联关系**:
   - 超级用户关联到超级租户
   - 超级用户拥有两个系统角色
   - 角色绑定相应权限

## 开发指南

### 环境准备
1. 安装 Java 17
2. 安装 MySQL 8.0+
3. 创建数据库 `levon`（或修改配置）
4. 配置 Maven

### 启动应用
```bash
mvn spring-boot:run
```

### 访问接口
- 应用地址: http://localhost:8080
- API文档: http://localhost:8080/swagger-ui.html

### 测试登录
1. 使用临时登录获取租户列表和临时Token
2. 选择租户获取正式Token
3. 使用正式Token访问其他接口

## 扩展性设计

### 多租户支持
- 数据层面通过 `tenant_id` 字段隔离
- 认证层面通过 Token 中的租户信息识别
- 权限层面支持租户级权限控制

### 权限作用域
- 支持四级作用域：平台、租户、部门、项目
- 权限可以限定在特定作用域内生效
- 角色可以绑定不同作用域的权限

### 工作空间
- 支持在租户下创建工作空间
- 为未来多项目/多环境场景预留扩展

## 注意事项

1. **安全配置**：生产环境需要修改 JWT 密钥和数据库密码
2. **权限设计**：新功能需要先在权限表中定义权限编码
3. **租户隔离**：所有查询必须包含租户ID条件
4. **Token管理**：临时Token有效期较短，正式Token可配置刷新机制

## 后续规划

1. **权限缓存**：实现权限查询缓存，提高性能
2. **审计日志**：记录用户操作日志
3. **多因素认证**：支持短信/邮箱验证码
4. **OAuth2.0集成**：支持第三方登录
5. **前端管理界面**：提供可视化管理系统

---

*文档生成时间：2026-03-21*
*项目版本：0.0.1*