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

The Cloudflare Worker / Render deployment is a different proxy path. Do not
assume this nginx configuration protects it: verify the hosting provider's
actual client-IP headers, trusted proxy boundary, and direct origin access
before relying on per-IP rate limits there.

Before deploying, test through the actual public proxy with two clients:
exhaust one client's limit and confirm the other still succeeds. Also verify
that a client-supplied `Forwarded` or `X-Forwarded-For` header cannot change
the rate-limit identity. Reload nginx as well as restarting the application.
