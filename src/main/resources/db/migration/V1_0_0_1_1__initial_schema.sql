CREATE TABLE sys_tenant (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code        VARCHAR(64)  NOT NULL UNIQUE COMMENT '租户编码',
    name        VARCHAR(128) NOT NULL COMMENT '名称',
    type        TINYINT NOT NULL COMMENT '类型(0=PLATFORM,1=PERSONAL,2=ORGANIZATION)',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态(0=INACTIVE,1=ACTIVE,2=SUSPENDED,3=EXPIRED,9=BANNED)',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租户表';

CREATE TABLE sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    password    VARCHAR(255) NOT NULL COMMENT '密码',
    email       VARCHAR(128) UNIQUE COMMENT '邮箱',
    phone       VARCHAR(20) UNIQUE COMMENT '手机号',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态(0=INIT,1=ACTIVE,2=LOCKED,3=DISABLED,9=DELETED)',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    CONSTRAINT chk_email_or_phone CHECK (email IS NOT NULL OR phone IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE sys_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT NOT NULL COMMENT '所属租户ID（平台角色为平台租户ID）',
    code        VARCHAR(64) NOT NULL COMMENT '角色编码（租户 + 作用域内唯一）',
    name        VARCHAR(128) NOT NULL COMMENT '角色名称',
--     scope_type  VARCHAR(32) NOT NULL COMMENT '作用域类型：PLATFORM / TENANT / DEPARTMENT / PROJECT',
--     scope_id    BIGINT NOT NULL COMMENT '作用域ID（如租户ID、部门ID、项目ID 等）',
    status      TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1=启用 0=禁用',
    is_built_in TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否系统内置角色',
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_role_code (tenant_id, code),
    INDEX idx_tenant (tenant_id)
--     INDEX idx_scope (scope_type, scope_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE sys_permission (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    code        VARCHAR(128) NOT NULL UNIQUE COMMENT '权限编码',
    resource    VARCHAR(64)  NOT NULL,
    action      VARCHAR(64)  NOT NULL,
    scope_type  VARCHAR(32)  NOT NULL COMMENT '权限适用作用域（PLATFORM / TENANT / DEPARTMENT / PROJECT）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '权限状态（0=DEPRECATED 弃用 / 1=ACTIVE 正常）',
    description VARCHAR(255) COMMENT '描述',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

CREATE TABLE sys_dept (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    tenant_id     BIGINT NOT NULL COMMENT '租户ID',
    parent_id     BIGINT DEFAULT NULL COMMENT '父部门ID',
    path          VARCHAR(255),
    level         INT,
    code          VARCHAR(64) NOT NULL COMMENT '部门编码',
    name          VARCHAR(128) NOT NULL COMMENT '部门名称',
    status        TINYINT DEFAULT 1 COMMENT '状态(0=禁用,1=启用)',
    sort          INT DEFAULT 0,
    description VARCHAR(255) COMMENT '描述',
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_tenant_code (tenant_id, code),
    INDEX idx_parent (tenant_id, parent_id)
);

CREATE TABLE sys_workspace (
     id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
     tenant_id   BIGINT        NOT NULL COMMENT '租户ID',
     code        VARCHAR(64)   NOT NULL COMMENT '工作空间编码',
     name        VARCHAR(128)           COMMENT '工作空间名称',
     created_at  TIMESTAMP     NOT NULL COMMENT '创建时间',
     updated_at  TIMESTAMP     NOT NULL COMMENT '更新时间',
     UNIQUE KEY uk_workspace (tenant_id, code),
     INDEX idx_tenant (tenant_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='工作空间表';

CREATE TABLE sys_user_tenant (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    user_id     BIGINT NOT NULL COMMENT '用户ID',
    tenant_id   BIGINT NOT NULL COMMENT '租户ID',
    username    VARCHAR(64) NOT NULL COMMENT '用户名',
    status      TINYINT NOT NULL DEFAULT 1 COMMENT '状态(1=ACTIVE,0=DISABLED)',
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_tenant (user_id, tenant_id),
    UNIQUE KEY uk_tenant_user (tenant_id, username),
    INDEX idx_user (user_id),
    INDEX idx_tenant (tenant_id),
    CONSTRAINT fk_ut_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_ut_tenant FOREIGN KEY (tenant_id) REFERENCES sys_tenant(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-租户关联表';

CREATE TABLE sys_user_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT NOT NULL COMMENT '租户ID',
    user_id     BIGINT NOT NULL COMMENT '用户ID',
    role_id     BIGINT NOT NULL COMMENT '角色ID',
    UNIQUE KEY uq_user_role (tenant_id, user_id, role_id),
    INDEX idx_user (tenant_id, user_id),
    INDEX idx_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关系表';

CREATE TABLE sys_role_permission (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    UNIQUE KEY uq_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关系表';

CREATE TABLE sys_user_dept (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
    tenant_id   BIGINT NOT NULL COMMENT '租户ID',
    user_id     BIGINT NOT NULL COMMENT '用户ID',
    dept_id     BIGINT NOT NULL COMMENT '部门ID',
    UNIQUE KEY uq_user_dept (tenant_id, user_id, dept_id),
    INDEX idx_user (tenant_id, user_id),
    INDEX idx_role (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户部门关系表';

-- CREATE TABLE policy (
--     id            BIGINT PRIMARY KEY AUTO_INCREMENT,
--     tenant_id     BIGINT,
--     subject_type  VARCHAR(32),   -- USER / ROLE
--     subject_id    BIGINT,
--     permission_id BIGINT,
--     effect        VARCHAR(16),   -- ALLOW / DENY
--     condition     JSON,
--     created_at    DATETIME
-- );

