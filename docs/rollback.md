# Deploy and rollback

## Before deploying

Record the running backend commit or image digest, Cloudflare Worker deployment, active configuration versions, latest verified backup, and applied Flyway versions. Test the candidate against a staging copy of the database. For each new migration, also test the previous app against the migrated schema with representative reads and writes. Schedule storage or credential cutovers separately from routine code releases.

## Roll back code

1. Pause automatic deploys and decide whether the problem is in the backend, Worker, or a dependency. Check the intended older release against the current database schema, data formats, storage settings and active credentials. If the old artifact cannot run safely against the new schema, prefer a forward fix while isolating the failing operation.
2. On Render, pick a successful deployment under **Deploys** and use **Rollback** when its artifact and configuration are safe to reuse. Render can restore the previous deployment's environment values, so after a rotation use a deployment of the known-good commit with the current secrets. Check the [Render rollback behavior](https://render.com/docs/rollbacks).
3. For Docker Compose, restore the known-good application source or image and current env file. Bring up the same Compose project with the same volume mounts. From the known-good source, run `docker compose -p <existing-project> -f docker-compose.prod.yml up -d --build --no-deps app`, then reload the nginx service if route or proxy configuration changed. Replace the placeholder with the running project name.
4. For a Worker regression, select the previous Cloudflare deployment that is compatible with the active backend API and origin secret. Verify `/exams`, `/api/plans`, and media proxying through the public hostname. See [Worker rollback](https://developers.cloudflare.com/workers/configuration/versions-and-deployments/rollbacks/).
5. Check readiness, test login and refresh, then test the affected workflow and monitor errors. Re-enable automatic deploys after fixing the release or protecting against redeployment of the bad commit.

## Restore data separately

Application rollback leaves current PostgreSQL data, Flyway history and media in place. For suspected data loss or corruption, halt affected writes, restore to an isolated database, and follow the [recovery procedure](runbook.md#backup-and-restore-rehearsal). If the release enabled Redis or object storage, follow the corresponding [data-store rollback steps](scaling.md) before changing the mode.
