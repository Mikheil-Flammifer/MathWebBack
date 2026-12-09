# Credential rotation

For a planned rotation, inventory the services that read the credential, create the replacement in the provider's secret manager, and choose a test and rollback point. For suspected exposure, restrict traffic or revoke the exposed credential as soon as possible. Record credential identifiers or version numbers only. Use a new credential during recovery from compromise.

| Credential | Rotation and verification |
| --- | --- |
| `DB_USERNAME` / `DB_PASSWORD` | Prefer a second database role with the same required access. Check application queries, the backup job, and Flyway permissions with the replacement. Redeploy all consumers with `sslmode=verify-full`, check readiness and confirm a backup succeeds, then revoke the old login. |
| `JWT_SECRET` | Generate a new Base64 signing key from at least 32 random bytes. All current access and refresh JWTs stop working after the switch. Schedule reauthentication, replace the key across all replicas in one cutover, then test a new login and refresh and verify old sessions are rejected. |
| `OTP_PEPPER` | Rotate across all app replicas together. Any previously issued OTPs are invalid. Test a fresh registration or password-reset code delivered after the switch. |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | Create the replacement SMTP credential, redeploy, verify delivery and queue recovery, then revoke the old credential. |
| `MAIL_OUTBOX_ENCRYPTION_KEY` | The app uses one AES key. For a planned rotation pause operations that enqueue mail, let pending and retryable messages finish with the old key, and inspect failed mail before switching. After switching, abandoned old payloads require fresh OTP or reset requests. Check that new payloads encrypt, decrypt and deliver. Treat historical backups containing encrypted payloads and their recovery keys as sensitive. |
| `PADDLE_API_KEY` | Generate a replacement with the necessary access, redeploy and check checkout against the intended Paddle environment before revoking the old key. |
| `PADDLE_WEBHOOK_SECRET` | Coordinate notification destination and backend changes. The verifier accepts one signing secret. Inspect Paddle delivery during the cutover and reconcile any failed events before retrying. |
| Worker `WORKER_ORIGIN_SECRET` and backend `APP_WORKER_ORIGIN_SECRET` | Generate one lower-case 64-character hex value. Schedule a short maintenance window for these two deployments, then verify public API, allowed webhook and health routes and direct-origin denial. The two services must use the same secret. |
| `SPRING_DATA_REDIS_URL` | Rotate the Redis login while keeping the same datastore, database and key prefix. Test readiness, shared counters and logout on staging. Switch every replica, confirm healthy requests, then revoke the old login. Use the [security store cutover](scaling.md#switching-the-security-store) if the datastore changes. |
| Object store credentials | Grant the replacement access to the same private bucket. Deploy it, then verify existing reads, a new image or video upload and video range playback. Revoke the previous key once all replicas and migration or backup jobs use the replacement. |

For any rollback after rotation, deploy the known-good code with the current credentials. Check which versions the deploy will actually use before allowing traffic.
