-- ============================================================
-- V1_0_0_1_1 升级：表结构调整 + 新表
-- 对齐 doc/requirement/ 下的需求文档
-- ============================================================

-- 1. sys_user 表：状态值对齐（0=INIT,1=ACTIVE,2=DISABLED）
ALTER TABLE sys_user MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=INIT,1=ACTIVE,2=DISABLED';
UPDATE sys_user SET status = 1 WHERE status IN (1, 2);
ALTER TABLE sys_user ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER status;
ALTER TABLE sys_user ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER created_at;

-- 2. sys_role 表：启用 scope_type 和 template_id
ALTER TABLE sys_role ADD COLUMN scope_type VARCHAR(32) NOT NULL DEFAULT 'TENANT' COMMENT '作用域: PLATFORM/TENANT/DEPARTMENT/PROJECT' AFTER name;
ALTER TABLE sys_role ADD COLUMN template_id BIGINT DEFAULT NULL COMMENT '引用的角色模板ID' AFTER scope_type;
ALTER TABLE sys_role ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER is_built_in;
ALTER TABLE sys_role ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER updated_at;
ALTER TABLE sys_role ADD INDEX idx_template (template_id);

-- 3. sys_dept 表：移除 path/level，新增 sort_order/description/审计字段，parent_id 默认值
ALTER TABLE sys_dept DROP COLUMN path;
ALTER TABLE sys_dept DROP COLUMN level;
ALTER TABLE sys_dept MODIFY COLUMN parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '父部门ID（0表示根部门）';
ALTER TABLE sys_dept CHANGE COLUMN sort sort_order INT NOT NULL DEFAULT 0 COMMENT '同级排序号（升序）';
ALTER TABLE sys_dept MODIFY COLUMN description VARCHAR(255) DEFAULT NULL COMMENT '部门描述';
ALTER TABLE sys_dept ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER description;
ALTER TABLE sys_dept ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER created_at;
-- 名称同级唯一约束
ALTER TABLE sys_dept ADD UNIQUE KEY uk_dept_name (tenant_id, parent_id, name);

-- 4. sys_workspace 表：新增 visibility/status/description/审计字段
ALTER TABLE sys_workspace MODIFY COLUMN name VARCHAR(128) NOT NULL COMMENT '工作空间名称（租户内唯一）';
ALTER TABLE sys_workspace ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'PUBLIC' COMMENT '可见性: PUBLIC=公开,PRIVATE=私有' AFTER name;
ALTER TABLE sys_workspace ADD COLUMN status TINYINT NOT NULL DEFAULT 1 COMMENT '状态: 0=DISABLED,1=ACTIVE,2=ARCHIVED' AFTER visibility;
ALTER TABLE sys_workspace ADD COLUMN description VARCHAR(255) DEFAULT NULL COMMENT '工作空间描述' AFTER status;
ALTER TABLE sys_workspace ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER description;
ALTER TABLE sys_workspace ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER created_at;
ALTER TABLE sys_workspace ADD UNIQUE KEY uk_workspace_name (tenant_id, name);
ALTER TABLE sys_workspace ADD KEY idx_status (status);

-- 5. sys_user_tenant 表：新增登录锁定字段 + 审计字段，状态值对齐
ALTER TABLE sys_user_tenant ADD COLUMN login_fail_count INT NOT NULL DEFAULT 0 COMMENT '连续登录失败次数' AFTER status;
ALTER TABLE sys_user_tenant ADD COLUMN login_fail_at TIMESTAMP DEFAULT NULL COMMENT '最近一次登录失败时间' AFTER login_fail_count;
ALTER TABLE sys_user_tenant ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER login_fail_at;
ALTER TABLE sys_user_tenant ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER created_at;
-- 状态值调整：0=INACTIVE,1=ACTIVE,2=LOCKED,3=DISABLED,4=EXPIRED
-- 现有 1=ACTIVE 保持不变，0=DISABLED 变为 INACTIVE，需要新增 LOCKED(2)
-- 注意：不会改变现有数据的 status 值（都是1=ACTIVE），仅修改 COMMENT
ALTER TABLE sys_user_tenant MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0 COMMENT '状态: 0=INACTIVE,1=ACTIVE,2=LOCKED,3=DISABLED,4=EXPIRED';

-- 6. 新建角色模板表 sys_role_template
CREATE TABLE IF NOT EXISTS sys_role_template (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code        VARCHAR(64)  NOT NULL COMMENT '模板编码（全局唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '模板名称',
    scope_type  VARCHAR(32)  NOT NULL COMMENT '作用域: PLATFORM/TENANT/DEPARTMENT/PROJECT',
    description VARCHAR(255) DEFAULT NULL COMMENT '模板描述',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_template_code (code),
    KEY idx_scope (scope_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色模板表';

-- 7. 新建模板-权限关联表 sys_role_template_permission
CREATE TABLE IF NOT EXISTS sys_role_template_permission (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    template_id   BIGINT NOT NULL COMMENT '角色模板ID',
    permission_id BIGINT NOT NULL COMMENT '权限ID',
    UNIQUE KEY uq_template_permission (template_id, permission_id),
    KEY idx_template (template_id),
    KEY idx_permission (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色模板权限关联表';

-- 8. sys_user_dept 已在初始脚本中创建，补充审计字段和时间字段
ALTER TABLE sys_user_dept ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间' FIRST;
ALTER TABLE sys_user_dept ADD COLUMN created_by BIGINT DEFAULT NULL COMMENT '创建人ID' AFTER dept_id;
ALTER TABLE sys_user_dept ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间' AFTER created_by;
ALTER TABLE sys_user_dept ADD COLUMN updated_by BIGINT DEFAULT NULL COMMENT '修改人ID' AFTER updated_at;
-- 修正索引名
ALTER TABLE sys_user_dept DROP INDEX idx_role;
ALTER TABLE sys_user_dept ADD KEY idx_dept (dept_id);

-- 9. 新建用户-工作空间关联表 sys_user_workspace
CREATE TABLE IF NOT EXISTS sys_user_workspace (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-工作空间关联表';

-- 10. 新建工作空间邀请表 sys_workspace_invite
CREATE TABLE IF NOT EXISTS sys_workspace_invite (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作空间邀请表';

-- 11. 新建密码历史表 sys_user_password_history
CREATE TABLE IF NOT EXISTS sys_user_password_history (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT      NOT NULL COMMENT '租户ID',
    user_id     BIGINT      NOT NULL COMMENT '平台用户ID',
    password    VARCHAR(255) NOT NULL COMMENT 'BCrypt加密后的密码哈希',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    KEY idx_user_tenant (tenant_id, user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户密码历史表';

-- 12. 新建验证码表 sys_captcha
CREATE TABLE IF NOT EXISTS sys_captcha (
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='验证码表';
