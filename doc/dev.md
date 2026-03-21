# 开发指引

## 角色定义

你是一个代码能力非常出众的 Java 架构师，熟悉 Spring Boot 3、MyBatis-Plus、Spring Security。

## 任务优先级

根据 `doc/requirement/` 下的需求文档，按以下优先级排定开发顺序：

1. **🔴 高优** — user_manager（注册、改密）、role_manager（角色模板）、dept_manager、workspace_manager 的核心 CRUD 接口
2. **🟡 中优** — auth（密码重置、验证码）、成员管理、角色绑定接口
3. **🔵 基础设施依赖** — Redis 集成、短信/邮件服务、Flyway 迁移脚本
4. **🟢 低优** — 唯一性校验、预留接口（OAuth/LDAP）

> 编码前先查阅对应的需求文档，确保实现与文档一致。如果需求文档与现有代码不一致，以需求文档为准。

## 技术栈

| 层级 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.2.5 |
| ORM | MyBatis-Plus | 3.5.12 |
| 数据库 | MySQL | 8.0 |
| 数据迁移 | Flyway | 9.22.3 |
| 安全 | Spring Security + JWT (jjwt 0.11.5) | — |
| API 文档 | SpringDoc OpenAPI | 2.5.0 |
| 对象映射 | MapStruct | 1.5.5.Final |
| 工具 | Lombok, Guava | — |
| 构建 | Maven | — |

## 代码结构

```
com.nova.authorized
├── auth/           # 认证相关（登录、Token、Security 配置）
│                    # 注意：认证代码暂放此目录，未来可能整包迁移
├── common/         # 通用 API 响应、分页封装
├── config/         # Spring 配置、全局异常处理、全局响应包装
├── controller/     # REST 控制器
├── converter/      # MapStruct 转换器
├── dao/            # MyBatis-Plus Mapper 接口
├── entity/
│   ├── dto/        # 请求 DTO（按实体分子包：user/、tenant/、dept/ 等）
│   ├── po/         # 持久化对象（数据库实体）
│   └── vo/         # 响应 VO
├── enums/          # 业务枚举
├── exception/      # 业务异常
└── service/
    └── impl/       # Service 实现
```

## 编码规范

### 分层职责

| 层级 | 类 | 职责 |
|------|-----|------|
| Controller | `XxxController` | 接收请求、参数校验、权限注解、调用 Service，**不包含业务逻辑** |
| Service | `XxxService` / `XxxServiceImpl` | 业务逻辑、事务控制、调用 DAO 和 Converter |
| DAO | `XxxDao` | 数据访问，简单查询用 `@Select`/`QueryWrapper`，复杂查询写 Mapper XML |
| Converter | `XxxConverter` | PO ↔ DTO ↔ VO 转换，使用 MapStruct |

### 命名规范

| 类型 | 规范 | 示例 |
|------|------|------|
| 表名 | `sys_` 前缀 | `sys_user`、`sys_dept` |
| PO 类 | PascalCase | `User`、`UserRole` |
| DTO 类 | `{Entity}{Action}Request` | `UserCreateRequest`、`DeptQueryRequest` |
| VO 类 | `{Entity}VO` | `UserVO`、`TenantUserDetailVO` |
| DAO | `{Entity}Dao` | `UserDao` |
| Service | `{Entity}Service` | `UserService` |
| Controller | `{Entity}Controller` | `UserController` |
| Converter | `{Entity}Converter` | `UserConverter` |
| Enum | `{Concept}Status`/`Type`/`Scope` | `UserStatus`、`TenantType` |
| Mapper XML | `resources/mapper/{entity}Mapper.xml` | `userMapper.xml` |
| 权限编码 | `{entity}:{action}` | `dept:create`、`workspace-member:add` |

### Controller 模式

```java
@RestController
@RequestMapping("/dept")
@RequiredArgsConstructor
public class DeptController {
    private final DeptService deptService;

    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('dept:create')")
    public void create(@AuthenticationPrincipal AuthUser principal,
                       @RequestBody @Valid DeptCreateRequest request) {
        deptService.create(principal.getTenantId(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('dept:update')")
    public void update(@AuthenticationPrincipal AuthUser principal,
                       @PathVariable Long id,
                       @RequestBody @Valid DeptUpdateRequest request) {
        deptService.updateById(principal.getTenantId(), id, request);
    }

    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('dept:query')")
    public IPage<DeptVO> pageList(DeptQueryRequest request, ApiPageParam apiPageParam) {
        return deptService.pageList(request, apiPageParam);
    }

    @PutMapping("/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('dept:disable')")
    public void disable(@AuthenticationPrincipal AuthUser principal,
                        @PathVariable Long id) {
        deptService.changeStatus(principal.getTenantId(), id, DeptStatus.DISABLED);
    }
}
```

**要点**：
- 构造器注入（`@RequiredArgsConstructor`），不使用 `@Autowired`
- `@PreAuthorize("@rbacService.hasPermission('...')")` 做权限校验
- `@AuthenticationPrincipal AuthUser principal` 获取当前用户
- 写操作返回 `void`（由 `GlobalResponseHandler` 自动包装为 `ApiResponse<Void>`）
- 分页查询返回 `IPage<XxxVO>`（自动转换为 `ApiPageResult`）
- `ApiPageParam` 作为独立参数，不嵌在 DTO 中

### Service 模式

```java
public interface DeptService {
    Long create(Long tenantId, DeptCreateRequest request);
    void updateById(Long tenantId, Long id, DeptUpdateRequest request);
    IPage<DeptVO> pageList(DeptQueryRequest request, ApiPageParam apiPageParam);
    DeptVO getDetailById(Long tenantId, Long id);
    boolean checkCodeExists(Long tenantId, Long id, String code);
    void changeStatus(Long tenantId, Long id, DeptStatus status);
}

@Service
@Transactional(rollbackFor = Exception.class)
@RequiredArgsConstructor
public class DeptServiceImpl implements DeptService {
    private final DeptDao deptDao;
    private final DeptConverter deptConverter;

    @Override
    public Long create(Long tenantId, DeptCreateRequest request) {
        // 业务校验 → 转换 → 插入 → 返回ID
        if (deptDao.exists(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId)
                .eq(Dept::getCode, request.getCode()))) {
            throw new BusinessException(3001, "部门编码已存在");
        }
        Dept dept = deptConverter.toDept(request);
        dept.setTenantId(tenantId);
        deptDao.insert(dept);
        return dept.getId();
    }
}
```

**要点**：
- 接口定义在 `service/`，实现在 `service/impl/`
- `@Transactional(rollbackFor = Exception.class)` 放在实现类上
- 使用 `ApiPageAdapter.toPage(apiPageParam)` 做分页转换
- 业务错误抛 `BusinessException(code, message)`，错误码对应需求文档中的定义

### PO / DTO / VO 模式

**PO**：`@TableName`、`@TableId(type = IdType.AUTO)`、`@TableField`、`@Schema`、实现 `Serializable`

**DTO**：`@Data`、`@Schema`、按实体分子包（`entity/dto/dept/`）

**VO**：`@Data`、`@Schema`、`@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")` 处理时间字段

### Converter 模式

```java
@Mapper(componentModel = "spring")
public interface DeptConverter {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Dept toDept(DeptCreateRequest dto);

    DeptVO toDeptVO(Dept po);

    default List<DeptVO> toDeptVOList(List<Dept> entities) {
        return entities.stream().map(this::toDeptVO).collect(Collectors.toList());
    }
}
```

### Enum 模式

```java
@Getter
public enum DeptStatus {
    DISABLED(0, "禁用"),
    ACTIVE(1, "启用");

    private final int code;
    private final String description;

    DeptStatus(int code, String description) { ... }

    public static DeptStatus of(int code) {
        return Arrays.stream(values())
            .filter(s -> s.code == code)
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown code: " + code));
    }
}
```

### Mapper XML 模式

放在 `resources/mapper/` 下，复杂 join 查询用 XML：

```xml
<select id="pageList" resultType="com.nova.authorized.entity.vo.DeptVO">
    SELECT <include refid="BaseList"/>
    FROM sys_dept d
    <include refid="BaseWhere"/>
    ORDER BY d.created_at DESC
</select>
```

简单查询直接在 DAO 接口用 `@Select` 或 `QueryWrapper`。

## 关键设计决策

### 1. 多租户架构
- `tenantId` 从 Token 中获取（`principal.getTenantId()`），不在 URL 路径中传递
- 所有租户级资源查询必须带上 `tenantId` 条件，防止越权

### 2. 权限校验
- 使用 `@PreAuthorize("@rbacService.hasPermission('entity:action')")`
- 权限编码从数据库实时查询，**不缓存在 JWT 中**
- DEPARTMENT / PROJECT 作用域的管理操作需额外校验操作者是否持有对应的管理员角色（详见 dept_manager.md / workspace_manager.md）

### 3. 认证代码位置
- 登录、认证、Security 配置相关代码放在 `com.nova.authorized.auth` 包
- 该包未来可能整包迁移，编写时注意不要与其他包产生循环依赖

### 4. 状态管理
- 系统不提供"删除"操作，通过状态管理生命周期
- 状态转换接口：`PUT /{resource}/{id}/enable`、`PUT /{resource}/{id}/disable`
- 禁用后不可执行写操作，仅查询和启用可用

### 5. API 响应
- 统一结构：`{ "code": 200, "message": "success", "data": ... }`
- 自动包装：`GlobalResponseHandler` 通过 `ResponseBodyAdvice` 自动将返回值包装为 `ApiResponse`
- 业务错误：抛 `BusinessException(code, message)`，由 `GlobalExceptionHandler` 统一处理

### 6. 分页
- 输入：`ApiPageParam`（current, size, sorts）
- Service 层用 `ApiPageAdapter.toPage()` 转为 MyBatis-Plus 的 `Page<T>`
- Controller 返回 `IPage<XxxVO>`，自动转换为 `ApiPageResult<XxxVO>`

## 注释规范

- **业务逻辑**：复杂业务判断、状态转换、多步操作必须写清注释说明原因
- **TODO 标记**：使用 `// TODO:` 标记待完善项，简要说明待做什么
- **API 注释**：Controller 方法用 `@Operation(summary = "...")` 描述接口用途
- **不要**注释显而易见的代码（如 `// 获取用户名` `user.getName()`）

## 需求文档索引

| 文档 | 路径 | 涵盖内容 |
|------|------|---------|
| 总览 | `doc/project.md` | 系统架构、数据表概览、枚举定义 |
| 认证 | `doc/requirement/auth.md` | 登录、注册、密码、Token、验证码 |
| 用户管理 | `doc/requirement/user_manager.md` | 用户 CRUD、租户用户关联 |
| 角色权限 | `doc/requirement/role_manager.md` | 角色、权限、模板、RBAC |
| 部门管理 | `doc/requirement/dept_manager.md` | 部门 CRUD、部门成员、树形结构 |
| 工作空间 | `doc/requirement/workspace_manager.md` | 工作空间 CRUD、成员、邀请、PUBLIC/PRIVATE |

> 实现接口前务必查阅对应需求文档中的**API 设计**、**业务规则**、**错误码**和**权限要求**章节。
