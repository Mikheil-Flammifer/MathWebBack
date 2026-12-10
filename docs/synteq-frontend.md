# Serving the frontend on Synteq

The backend Docker image builds the pinned MathWebFront revision and packages its
static output. The production deployment defaults to serving the frontend and
API at `mathable.synteq.app`. Set the Runtime variable `HOSTED_FRONTEND_HOST`
to an empty value to restore the Cloudflare redirect. Keep
`APP_WORKER_ORIGIN_ENABLED` and the existing Worker secret so the Cloudflare
hostname also works during cutover.

The direct site's API uses the normal Spring authorization and CSRF checks.
The Worker-origin header is verified whenever it is present. Direct requests
use the socket peer for IP limits. If Synteq uses a shared peer address, direct
users will share an IP-based rate limit until a trusted per-client address is
available from the ingress.

For Paddle checkout, supply the public `VITE_PADDLE_CLIENT_TOKEN` as a Synteq
Build-time variable and use the corresponding `VITE_PADDLE_ENV`. Add the new
hostname to the Paddle website settings and verify checkout before using the
new hostname for sales. The webhook URL can continue pointing at the existing
signed webhook endpoint.

Test readiness, login and session refresh, video playback, and uploads on the
new host. Once ready to switch public links, set `APP_BASE_URL` to
`https://mathable.synteq.app` for newly generated media URLs. Existing absolute
URLs can continue to use the Cloudflare Worker.
