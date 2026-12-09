# Incident response

## First response

1. Record start time in UTC, user-visible symptoms, affected routes, last known good release, and any recent deploy, migration, or credential change. Assign one person to coordinate and keep a timeline.
2. Check both the public Worker path and origin health. `/actuator/health/liveness` reports process state. `/actuator/health/readiness` checks PostgreSQL and Redis when enabled. Scrape metrics internally for the nginx deployment and review the [Prometheus alerts](../ops/prometheus/mathweb-alerts.yml). In authenticated Worker origin mode, public and direct requests to `/actuator/prometheus` are blocked. Use Render health and logs unless a private metrics path has been configured.
3. Preserve timestamps, request IDs, deployment IDs and sanitized error messages. Keep credentials, payment payloads, OTPs and session tokens out of incident notes.
4. Freeze changes related to the incident. For a recent release regression, use [Deploy and rollback](rollback.md). For suspected credential exposure, use [Credential rotation](secret-rotation.md) and review provider audit logs.

| Symptom | Checks and actions |
| --- | --- |
| Worker returns 503 or origin returns 403 | Check Worker and Render deployments and the origin secret pairing. Confirm a public `/api/plans` request, then confirm direct origin access still follows the [proxy rules](rate-limit-proxy.md). |
| Readiness fails or API latency spikes | Check database connection limits, pool use, TLS and recent migrations. With Redis enabled, check provider health, latency, persistence and eviction. Restore connectivity to the same security store. If Redis lost revocation data, follow [security store recovery](scaling.md#switching-the-security-store). |
| Throttling affects unrelated users | Check the trusted edge's client-IP forwarding and compare results from two independent networks using a staging account. Keep the shared limiter active. |
| Uploads fail, images disappear, or video seeking fails | Check free space on the upload or multipart scratch filesystem, object store permissions, and recent storage changes. Test an existing image and an authenticated video request with `Range: bytes=0-1023`. Pause media writes if storage is inconsistent. |
| OTP or reset email delayed | Check SMTP credentials and outbox pending, retry and failed counts. Allow retries after restoring SMTP. For an expired code, ask the affected user to request a fresh code. |
| Paddle delivery fails or an event is dead-lettered | Check Paddle delivery logs, signature configuration, and processor errors. Reconcile the transaction against Paddle before retrying. Verify the inbox event state before asking Paddle to redeliver, since duplicate event IDs are deduplicated. |

## Recovery verification

Confirm readiness and `/api/plans` through the user-facing path. With a test account, verify login, refresh, logout, and the affected workflow. For media incidents verify an image, an authorized `206` video response, and that direct `/uploads/videos/...` is denied. For database recovery, compare representative records and confirm Flyway history before restoring traffic. Watch error rates and queue backlog after recovery and record the timeline and follow-up owner.

## Backup and restore rehearsal

- Verify the last successful [PostgreSQL backup](../ops/backup-postgres.sh), its object timestamp, and whether the provider's point-in-time recovery is available. The repository contains the backup command. Run it through the deployment's scheduler and monitor freshness.
- Restore a known backup to an isolated, empty database with [restore-postgres.sh](../ops/restore-postgres.sh). The script uses `pg_restore --clean`, so verify the host and database in `RESTORE_DATABASE_URL` before running it with `RESTORE_CONFIRM=RESTORE_NON_PRODUCTION_DATABASE`. Disable mail and billing delivery in the recovery environment.
- Confirm schema validation and sample data, including exams and referenced media. Recover media from its own backup or version history. Record the measured restore time and point of recovery. For a production restore, approve a cutover and reconciliation plan after this rehearsal, especially for payments and writes since the recovery point.
