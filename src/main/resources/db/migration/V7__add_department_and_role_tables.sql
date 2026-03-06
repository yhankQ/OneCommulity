CREATE TABLE IF NOT EXISTS oc_department (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  dept_code VARCHAR(64) NOT NULL UNIQUE,
  dept_name VARCHAR(64) NOT NULL UNIQUE,
  parent_id BIGINT NULL,
  sort_no INT NOT NULL DEFAULT 0,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  remark VARCHAR(256) NULL,
  deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_oc_department_parent_status (parent_id, status)
);

CREATE TABLE IF NOT EXISTS oc_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  role_code VARCHAR(32) NOT NULL UNIQUE,
  role_name VARCHAR(64) NOT NULL UNIQUE,
  status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
  data_scope VARCHAR(32) NULL,
  remark VARCHAR(256) NULL,
  is_system TINYINT(1) NOT NULL DEFAULT 0,
  deleted TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  INDEX idx_oc_role_status (status)
);

INSERT INTO oc_role (role_code, role_name, status, data_scope, remark, is_system, deleted, created_at, updated_at)
SELECT 'ADMIN', '系统管理员', 'ENABLED', 'ALL', '系统默认角色', 1, 0, NOW(3), NOW(3)
WHERE NOT EXISTS (
  SELECT 1 FROM oc_role WHERE role_code = 'ADMIN'
);

INSERT INTO oc_role (role_code, role_name, status, data_scope, remark, is_system, deleted, created_at, updated_at)
SELECT 'MANAGER', '物业经理', 'ENABLED', 'DEPARTMENT', '系统默认角色', 1, 0, NOW(3), NOW(3)
WHERE NOT EXISTS (
  SELECT 1 FROM oc_role WHERE role_code = 'MANAGER'
);

INSERT INTO oc_role (role_code, role_name, status, data_scope, remark, is_system, deleted, created_at, updated_at)
SELECT 'STAFF', '物业员工', 'ENABLED', 'SELF', '系统默认角色', 1, 0, NOW(3), NOW(3)
WHERE NOT EXISTS (
  SELECT 1 FROM oc_role WHERE role_code = 'STAFF'
);

INSERT INTO oc_department (dept_code, dept_name, parent_id, sort_no, status, remark, deleted, created_at, updated_at)
SELECT 'PROPERTY', '物业中心', NULL, 0, 'ENABLED', '系统默认部门', 0, NOW(3), NOW(3)
WHERE NOT EXISTS (
  SELECT 1 FROM oc_department WHERE dept_code = 'PROPERTY'
);
