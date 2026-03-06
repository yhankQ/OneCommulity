SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE oc_user ADD COLUMN is_blacklisted TINYINT(1) NOT NULL DEFAULT 0 AFTER deleted',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'oc_user'
    AND COLUMN_NAME = 'is_blacklisted'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE oc_user ADD COLUMN is_favorite TINYINT(1) NOT NULL DEFAULT 0 AFTER is_blacklisted',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'oc_user'
    AND COLUMN_NAME = 'is_favorite'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE oc_user ADD COLUMN admin_remark VARCHAR(256) NULL AFTER is_favorite',
    'SELECT 1'
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'oc_user'
    AND COLUMN_NAME = 'admin_remark'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'CREATE INDEX idx_oc_user_role_deleted ON oc_user (role, deleted)',
    'SELECT 1'
  )
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'oc_user'
    AND INDEX_NAME = 'idx_oc_user_role_deleted'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
  SELECT IF(
    COUNT(*) = 0,
    'CREATE INDEX idx_oc_user_owner_tags ON oc_user (role, is_blacklisted, is_favorite)',
    'SELECT 1'
  )
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'oc_user'
    AND INDEX_NAME = 'idx_oc_user_owner_tags'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
