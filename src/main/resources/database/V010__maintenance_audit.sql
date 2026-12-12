ALTER TABLE admin_logs ADD COLUMN operation_result TEXT CHECK(operation_result IS NULL OR operation_result IN ('DENIED','FAILED'));
-- @next
CREATE INDEX transaction_admin_time ON transactions(created_at);
-- @next
CREATE INDEX usage_admin_time ON item_usage_logs(created_at);
-- @next
CREATE INDEX reward_admin_time ON reward_claims(created_at);
