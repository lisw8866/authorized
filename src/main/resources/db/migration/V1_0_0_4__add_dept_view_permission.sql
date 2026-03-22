-- ============================================================
-- V1_0_0_4 新增 dept:view 权限并授予租户管理员
-- ============================================================

-- 1. 新增部门视图权限
INSERT INTO sys_permission (code, resource, `action`, scope_type, status, description) VALUES
    ('dept:view', 'dept', 'view', 'TENANT', 1, '部门详情');

-- 2. 为租户管理员角色（id=2）绑定 dept:view 权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 2, id FROM sys_permission WHERE code = 'dept:view'
ON DUPLICATE KEY UPDATE role_id = role_id;
