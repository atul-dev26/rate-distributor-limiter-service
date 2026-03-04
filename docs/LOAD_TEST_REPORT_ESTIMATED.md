# Estimated Load Test Report

This report is an engineering estimate based on the implemented design and default policies.
It is not a measured benchmark run.

## Scope
- Endpoint: `GET /api/v1/limited/messages`
- Rate limiting algorithm: Redis Lua token bucket
- Token cost: `1` per request
- Profiles:
  - `default`: `replenishRate=5`, `burstCapacity=10`
  - `admin`: `replenishRate=20`, `burstCapacity=40`

## Assumptions
- Deployment shape: single Spring Boot instance + single Redis + single MySQL
- Host size baseline: ~2 vCPU, ~4 GB RAM
- Redis is reachable with low network latency (same VPC / same machine in local Docker)
- Policy lookup served from in-memory cache in steady state (DB not hit per request)

## Scenario Estimates

### Scenario A: Single Client Burst
- Profile: `default`
- Traffic: `100` requests in `2` seconds from one API key
- Capacity formula: `burst + replenishRate * time = 10 + 5*2 = 20`
- Estimated result:
  - Allowed: `~20`
  - Rejected (`429`): `~80`
  - Allow ratio: `~20%`

### Scenario B: Many Clients, Within Limits
- Profile: `default`
- Traffic: `200` clients * `2 RPS` each for `60s`
- Total requests: `24,000`
- Since each client is under `5 RPS`, steady allowance is near full.
- Estimated result:
  - Allowed: `~23,800 to 24,000`
  - Rejected (`429`): `~0 to 200`
  - Allow ratio: `~99%+`

### Scenario C: Many Clients, Above Limits
- Profile: `default`
- Traffic: `200` clients * `10 RPS` each for `60s`
- Per-client generated: `600`
- Per-client capacity: `10 + 5*60 = 310`
- Estimated result:
  - Allowed: `~62,000` (200*310)
  - Rejected (`429`): `~58,000`
  - Allow ratio: `~51.7%`

### Scenario D: Admin Workload
- Profile: `admin`
- Traffic: `50` clients * `25 RPS` each for `60s`
- Per-client generated: `1,500`
- Per-client capacity: `40 + 20*60 = 1,240`
- Estimated result:
  - Allowed: `~62,000` (50*1,240)
  - Rejected (`429`): `~13,000`
  - Allow ratio: `~82.7%`

## Estimated Latency / Throughput Envelope
- At global load up to `~400-600 RPS`: expected stable, low latency (`p95` often under ~40ms)
- Around `~1,000+ RPS` on small host: higher queuing risk; `p95` can rise significantly
- At very high concurrency, most non-2xx responses should be controlled `429`s, not `5xx`, because limiter is deterministic

## Risk Notes
- Redis is a single point for limiter state in this setup.
- API keys are currently in config (good for demo, not for production secrets handling).
- Fail-open behavior on Redis errors favors availability over strict throttling.

## Conclusion
- For resume/demo workloads: **design is strong and credible**.
- For production: run real benchmark + soak tests, add Redis HA, externalized secrets, and CI quality gates before launch.

