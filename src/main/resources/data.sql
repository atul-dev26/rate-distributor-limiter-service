INSERT INTO rate_limit_policies (policy_key, replenish_rate, burst_capacity, requested_tokens, enabled, description, updated_at)
VALUES ('default', 5, 10, 1, true, 'Default profile for regular clients', CURRENT_TIMESTAMP)
ON DUPLICATE KEY UPDATE policy_key = policy_key;

INSERT INTO rate_limit_policies (policy_key, replenish_rate, burst_capacity, requested_tokens, enabled, description, updated_at)
VALUES ('admin', 20, 40, 1, true, 'Higher limits for admin operations', CURRENT_TIMESTAMP)
ON DUPLICATE KEY UPDATE policy_key = policy_key;

