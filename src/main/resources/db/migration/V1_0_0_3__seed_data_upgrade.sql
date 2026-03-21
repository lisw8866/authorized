-- ============================================================
-- V1_0_0_2 种子数据升级：权限编码、角色模板、模板权限关联
-- 对齐 doc/requirement/ 下的需求文档
-- ============================================================

-- 1. 更新现有权限编码：tenant-user:* → member:*
UPDATE sys_permission SET code = 'member:create', resource = 'member', `action` = 'create', description = '用户添加' WHERE id = 4001;
UPDATE sys_permission SET code = 'member:update', resource = 'member', `action` = 'update', description = '用户修改' WHERE id = 4002;
UPDATE sys_permission SET code = 'member:query', resource = 'member', `action` = 'query', description = '用户查询' WHERE id = 4003;
UPDATE sys_permission SET code = 'member:view', resource = 'member', `action` = 'view', description = '用户视图' WHERE id = 4004;
UPDATE sys_permission SET code = 'member:disable', resource = 'member', `action` = 'disable', description = '用户禁用' WHERE id = 4005;
UPDATE sys_permission SET code = 'member:enable', resource = 'member', `action` = 'enable', description = '用户启用' WHERE id = 4006;
UPDATE sys_permission SET code = 'member:role-bind', resource = 'member', `action` = 'role-bind', description = '角色绑定' WHERE id = 4007;
UPDATE sys_permission SET code = 'member:role-unbind', resource = 'member', `action` = 'role-unbind', description = '角色解绑' WHERE id = 4008;
UPDATE sys_permission SET code = 'member:role-query', resource = 'member', `action` = 'role-query', description = '用户角色查询' WHERE id = 4009;

-- 2. 新增部门管理权限 (TENANT 作用域)
INSERT INTO sys_permission (code, resource, `action`, scope_type, status, description) VALUES
    ('dept:create', 'dept', 'create', 'TENANT', 1, '创建部门'),
    ('dept:update', 'dept', 'update', 'TENANT', 1, '更新部门'),
    ('dept:query', 'dept', 'query', 'TENANT', 1, '查询部门'),
    ('dept:enable', 'dept', 'enable', 'TENANT', 1, '启用部门'),
    ('dept:disable', 'dept', 'disable', 'TENANT', 1, '禁用部门');

-- 3. 新增工作空间管理权限 (TENANT 作用域)
INSERT INTO sys_permission (code, resource, `action`, scope_type, status, description) VALUES
    ('workspace:create', 'workspace', 'create', 'TENANT', 1, '创建工作空间'),
    ('workspace:update', 'workspace', 'update', 'TENANT', 1, '更新工作空间'),
    ('workspace:query', 'workspace', 'query', 'TENANT', 1, '查询工作空间'),
    ('workspace:enable', 'workspace', 'enable', 'TENANT', 1, '启用工作空间'),
    ('workspace:disable', 'workspace', 'disable', 'TENANT', 1, '禁用工作空间'),
    ('workspace:archive', 'workspace', 'archive', 'TENANT', 1, '归档工作空间');

-- 4. 新增部门成员管理权限 (DEPARTMENT 作用域)
INSERT INTO sys_permission (code, resource, `action`, scope_type, status, description) VALUES
    ('dept-member:query', 'dept-member', 'query', 'DEPARTMENT', 1, '查询部门成员'),
    ('dept-member:add', 'dept-member', 'add', 'DEPARTMENT', 1, '添加部门成员'),
    ('dept-member:remove', 'dept-member', 'remove', 'DEPARTMENT', 1, '移除部门成员'),
    ('dept-member:role-bind', 'dept-member', 'role-bind', 'DEPARTMENT', 1, '绑定部门成员角色'),
    ('dept-member:role-unbind', 'dept-member', 'role-unbind', 'DEPARTMENT', 1, '解绑部门成员角色');

-- 5. 新增工作空间成员管理权限 (PROJECT 作用域)
INSERT INTO sys_permission (code, resource, `action`, scope_type, status, description) VALUES
    ('workspace-member:query', 'workspace-member', 'query', 'PROJECT', 1, '查询工作空间成员'),
    ('workspace-member:add', 'workspace-member', 'add', 'PROJECT', 1, '添加工作空间成员'),
    ('workspace-member:remove', 'workspace-member', 'remove', 'PROJECT', 1, '移除工作空间成员'),
    ('workspace-member:role-bind', 'workspace-member', 'role-bind', 'PROJECT', 1, '绑定工作空间成员角色'),
    ('workspace-member:role-unbind', 'workspace-member', 'role-unbind', 'PROJECT', 1, '解绑工作空间成员角色');

-- 6. 新增内置角色模板
INSERT INTO sys_role_template (code, name, scope_type, description) VALUES
    ('PLATFORM_ADMIN', '平台管理员', 'PLATFORM', '拥有所有 PLATFORM 作用域权限'),
    ('TENANT_ADMIN', '租户管理员', 'TENANT', '拥有所有 TENANT 作用域权限（含 dept/workspace 管理权限）'),
    ('MEMBER', '租户成员', 'TENANT', '租户内默认角色，拥有基础 TENANT 权限'),
    ('DEPT_MANAGER', '部门经理', 'DEPARTMENT', '拥有 dept-member:* 部门成员管理权限'),
    ('DEPT_MEMBER', '部门成员', 'DEPARTMENT', '部门内基础角色，拥有 dept-member:query'),
    ('PROJECT_MANAGER', '工作空间管理员', 'PROJECT', '拥有 workspace-member:* 工作空间成员管理权限'),
    ('PROJECT_MEMBER', '工作空间成员', 'PROJECT', '工作空间内基础角色，拥有 workspace-member:query');

-- 7. 为已有平台角色补充 scope_type（id=1 为 PLATFORM_ADMIN，id=2 为 Tenant-Administrator）
UPDATE sys_role SET scope_type = 'PLATFORM', template_id = (SELECT id FROM sys_role_template WHERE code = 'PLATFORM_ADMIN') WHERE id = 1;
UPDATE sys_role SET scope_type = 'TENANT', template_id = (SELECT id FROM sys_role_template WHERE code = 'TENANT_ADMIN') WHERE id = 2;

-- 8. 为租户管理员角色补充部门和权限绑定的直接权限（ dept/workspace 权限，因为旧角色无模板机制）
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 2, id FROM sys_permission WHERE code IN ('dept:create','dept:update','dept:query','dept:enable','dept:disable',
    'workspace:create','workspace:update','workspace:query','workspace:enable','workspace:disable','workspace:archive')
ON DUPLICATE KEY UPDATE role_id = role_id;
