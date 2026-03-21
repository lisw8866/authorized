
-- 保存原 sql_mode
SET @OLD_SQL_MODE = @@SESSION.sql_mode;

-- 开启 NO_AUTO_VALUE_ON_ZERO
SET SESSION sql_mode = 'NO_AUTO_VALUE_ON_ZERO';

-- 租户
INSERT INTO sys_tenant
    (id, code, name, type, status, created_at, updated_at)
VALUES
    (0, 'admin', '超级管理员', '', 1, null, null);

-- 用户
INSERT INTO sys_user
    (id, password, email, phone, status, created_at, updated_at)
VALUES
    ( 0, '$2a$10$AXmiJ4gxUO2ieGNmc4L4IOG2ZvrTBbMvYiD3jeOr28dpANdcpeuNm', 'admin@123.com', null,1,null, null);

-- 角色
INSERT INTO sys_role
    (id, tenant_id, code, name, status, is_built_in, created_at, updated_at)
VALUES
    (1, 0, 'Platform-Administrator', '平台级超管',  1, 1, null, null),
    (2, 0, 'Tenant-Administrator', '租户级超管', 1, 1, null, null);

-- 权限
INSERT INTO sys_permission
    (id, code, resource, `action`, scope_type, status, description, created_at, updated_at)
VALUES
--     租户
    (1001, 'tenant:create', 'tenant', 'create', 'PLATFORM', 1, '租户创建',null, null),
    (1002, 'tenant:update', 'tenant', 'update', 'PLATFORM', 1, '租户修改', null, null),
    (1003, 'tenant:query', 'tenant', 'query', 'PLATFORM', 1, '租户查询', null, null),
    (1004, 'tenant:view', 'tenant', 'view', 'PLATFORM', 1, '租户视图', null, null),
    (1005, 'tenant:disable', 'tenant', 'disable', 'PLATFORM', 1, '租户禁用', null, null),
    (1006, 'tenant:enable', 'tenant', 'enable', 'PLATFORM', 1, '租户启用', null, null),
--    平台用户
    (2001, 'user:create', 'user', 'create', 'PLATFORM', 1, '平台用户添加', null, null),
    (2002, 'user:update', 'user', 'update', 'PLATFORM', 1, '平台用户修改', null, null),
    (2003, 'user:query', 'user', 'query', 'PLATFORM', 1, '平台用户查询', null, null),
    (2004, 'user:view', 'user', 'view', 'PLATFORM', 1, '平台用户视图', null, null),
    (2005, 'user:disable', 'user', 'disable', 'PLATFORM', 1, '平台用户禁用', null, null),
    (2006, 'user:enable', 'user', 'enable', 'PLATFORM', 1, '平台用户启用', null, null),
--    权限
    (3001, 'permission:create', 'permission', 'create', 'PLATFORM', 1, '权限创建', null, null),
    (3002, 'permission:update', 'permission', 'update', 'PLATFORM', 1, '权限修改', null, null),
    (3003, 'permission:query', 'permission', 'query', 'PLATFORM', 1, '权限查询', null, null),
    (3004, 'permission:view', 'permission', 'view', 'PLATFORM', 1, '权限视图', null, null),
    (3005, 'permission:disable', 'permission', 'disable', 'PLATFORM', 1, '权限禁用', null, null),
    (3006, 'permission:enable', 'permission', 'enable', 'PLATFORM', 1, '权限启用', null, null),
--    租户用户
    (4001, 'tenant-user:create', 'tenant-user', 'create', 'TENANT', 1, '用户添加', null, null),
    (4002, 'tenant-user:update', 'tenant-user', 'delete', 'TENANT', 1, '用户修改', null, null),
    (4003, 'tenant-user:query', 'tenant-user', 'update', 'TENANT', 1, '用户查询', null, null),
    (4004, 'tenant-user:view', 'tenant-user', 'query', 'TENANT', 1, '用户视图', null, null),
    (4005, 'tenant-user:disable', 'tenant-user', 'disable', 'TENANT', 1, '用户禁用', null, null),
    (4006, 'tenant-user:enable', 'tenant-user', 'enable', 'TENANT', 1, '用户启用', null, null),
    (4007, 'tenant-user:role-bind', 'tenant-user', 'role-bind', 'TENANT', 1, '角色绑定', null, null),
    (4008, 'tenant-user:role-unbind', 'tenant-user', 'role-unbind', 'TENANT', 1, '角色解绑', null, null),
    (4009, 'tenant-user:role-query', 'tenant-user', 'role-query', 'TENANT', 1, '用户角色查询', null, null),
--    角色
    (5001, 'role:create', 'role', 'create', 'TENANT', 1, '角色创建', null, null),
    (5002, 'role:update', 'role', 'update', 'TENANT', 1, '角色修改', null, null),
    (5003, 'role:query', 'role', 'query', 'TENANT', 1, '角色查询', null, null),
    (5004, 'role:view', 'role', 'view', 'TENANT', 1, '角色视图', null, null),
    (5005, 'role:disable', 'role', 'disable', 'TENANT', 1, '角色禁用', null, null),
    (5006, 'role:enable', 'role', 'enable', 'TENANT', 1, '角色启用', null, null),
    (5007, 'role:permission-bind', 'role', 'permission-bind', 'TENANT', 1, '权限绑定', null, null),
    (5008, 'role:permission-unbind', 'role', 'permission-unbind', 'TENANT', 1, '权限解绑', null, null);


-- 用户租户关联表
INSERT INTO sys_user_tenant
    (id, tenant_id, user_id, username, status)
VALUES
    (null, 0, 0, 'admin',1);

-- 用户角色关联表
INSERT INTO sys_user_role
    (id, tenant_id, user_id, role_id)
VALUES
    (null, 0, 0, 1),
    (null, 0, 0, 2);

-- 角色权限关联表
INSERT INTO sys_role_permission
    (id, role_id, permission_id)
VALUES
--   租户
    (null, 1, 1001),
    (null, 1, 1002),
    (null, 1, 1003),
    (null, 1, 1004),
    (null, 1, 1005),
    (null, 1, 1006),
--   用户
    (null, 1, 2001),
    (null, 1, 2002),
    (null, 1, 2003),
    (null, 1, 2004),
    (null, 1, 2005),
    (null, 1, 2006),
--   权限
    (null, 1, 3001),
    (null, 1, 3002),
    (null, 1, 3003),
    (null, 1, 3004),
    (null, 1, 3005),
    (null, 1, 3006),
--   租户用户
    (null, 2, 4001),
    (null, 2, 4002),
    (null, 2, 4003),
    (null, 2, 4004),
    (null, 2, 4005),
    (null, 2, 4006),
    (null, 2, 4007),
    (null, 2, 4008),
    (null, 2, 4009),
--   角色
    (null, 2, 5001),
    (null, 2, 5002),
    (null, 2, 5003),
    (null, 2, 5004),
    (null, 2, 5005),
    (null, 2, 5006),
    (null, 2, 5007),
    (null, 2, 5008);



-- 恢复原 sql_mode
SET SESSION sql_mode = @OLD_SQL_MODE;