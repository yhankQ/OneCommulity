ALTER TABLE oc_user
  ADD COLUMN password_hash VARCHAR(128) NULL AFTER status,
  ADD COLUMN wechat_open_id VARCHAR(128) NULL AFTER password_hash,
  ADD COLUMN last_login_at DATETIME(3) NULL AFTER wechat_open_id;

CREATE UNIQUE INDEX uk_oc_user_wechat_open_id ON oc_user (wechat_open_id);
