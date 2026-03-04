# Architecture Notes

## Problem Solved
In multi-instance deployments, in-memory limiters are inconsistent.  
This service keeps shared request state in Redis so limits are enforced uniformly.

## Flow
1. Client sends request with `X-API-KEY`.
2. `ApiKeyAuthenticationFilter` validates key and sets principal/role/profile.
3. `RateLimitingFilter` resolves policy for the profile.
4. `RedisTokenBucketService` executes Lua script atomically.
5. If denied, service returns `429` with `Retry-After`; else request reaches controller.

## Rate Limit Policy Model
- `policyKey` (unique profile name)
- `replenishRate` (tokens/second)
- `burstCapacity` (max bucket size)
- `requestedTokens` (cost per request)
- `enabled` (on/off switch)

## Security Model
- API key auth in stateless security filter chain
- RBAC:
  - `ROLE_ADMIN` for `/api/v1/admin/**`
  - authenticated users for `/api/v1/**`

## Production Considerations
- Redis failure mode is fail-open (availability-first).
- Policy reads are cached in-memory with short TTL.
- Policy writes invalidate cache immediately.
- DB-backed policy changes are durable and auditable.

