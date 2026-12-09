# Rate limiting and reverse proxies

The endpoint limiter uses the remote address from the servlet request. In the
Docker production configuration, Spring's forwarded-header filter must run
before the endpoint limiter, nginx must be the trusted edge, and the app port
must not be publicly reachable. Nginx replaces `X-Forwarded-For` and removes
other forwarding headers accepted by Spring.

If another proxy or CDN is placed in front of nginx, nginx's `$remote_addr`
will identify that proxy instead of the visitor. Configure nginx real-IP
handling only for the actual trusted proxy ranges before using this setup.
Never accept client-supplied forwarding headers without a trusted boundary.

The Cloudflare Worker / Render deployment is a different proxy path. The
optional Worker origin filter authenticates a shared secret before using the
Worker's dedicated client-IP header. Set `APP_WORKER_ORIGIN_ENABLED=true`,
`APP_WORKER_ORIGIN_SECRET` to the Worker secret, and
`SERVER_REQUEST_HEADER_FORWARDED_STRATEGY=none` (the existing
`SERVER_FORWARD_HEADERS_STRATEGY=none` also works). The secret must be 64 lowercase hex
characters. Deploy and configure the Worker first. Until the backend mode is
enabled, direct Render access is not restricted by this filter. See the
frontend's `CLOUDFLARE_DEPLOYMENT.md` for rollout and exceptions.

Before deploying, test through the actual public proxy with two clients:
exhaust one client's limit and confirm the other still succeeds. Also verify
that a client-supplied `Forwarded` or `X-Forwarded-For` header cannot change
the rate-limit identity. Reload nginx as well as restarting the application.
