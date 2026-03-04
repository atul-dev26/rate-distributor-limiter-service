local tokens_key = KEYS[1]
local timestamp_key = KEYS[2]

local replenish_rate = tonumber(ARGV[1])
local burst_capacity = tonumber(ARGV[2])
local now_millis = tonumber(ARGV[3])
local requested_tokens = tonumber(ARGV[4])
local ttl_millis = tonumber(ARGV[5])

local last_tokens = tonumber(redis.call("GET", tokens_key))
if last_tokens == nil then
    last_tokens = burst_capacity
end

local last_refreshed = tonumber(redis.call("GET", timestamp_key))
if last_refreshed == nil then
    last_refreshed = now_millis
end

local delta = math.max(0, now_millis - last_refreshed)
local replenished_tokens = delta * replenish_rate / 1000
local filled_tokens = math.min(burst_capacity, last_tokens + replenished_tokens)

local allowed = filled_tokens >= requested_tokens
local new_tokens = filled_tokens
local retry_millis = 0

if allowed then
    new_tokens = filled_tokens - requested_tokens
else
    retry_millis = math.ceil(((requested_tokens - filled_tokens) / replenish_rate) * 1000)
end

redis.call("PSETEX", tokens_key, ttl_millis, new_tokens)
redis.call("PSETEX", timestamp_key, ttl_millis, now_millis)

return {allowed and 1 or 0, math.floor(new_tokens), retry_millis}

