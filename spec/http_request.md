# HTTP request

- For proxied requests, a port present in both `X-Forwarded-Host` and `X-Forwarded-Port` must appear only once in `Request.requestURL()`.
- `Request.hostname()` never contains port, port in `X-Forwarded-Host` is stripped; port is determined by `X-Forwarded-Port` or `Host` header.

## internal sys controllers (`/_sys/`)

- Only for human troubleshooting, via `kubectl port-forward` or on the same host.
- Allowed only when `Request.remoteIP()` is loopback and no `X-Forwarded-For` / `Forwarded` / `X-Real-IP` header is present.
    - site local ip is not trusted, LB / ingress / proxy-only subnet / SNAT node ip can be private ip.
    - forwarded headers mean request went through a proxy on the same host/pod (e.g. sidecar, local nginx).
- Known limitation: an L4 proxy on the same host/pod forwarding from loopback without headers can't be detected.

## multipart upload

- Request body is read without holding a worker thread, except multipart over HTTP/2, which is parsed with blocking read on a worker (virtual) thread.
    - undertow non-blocking multipart parser busy loops over HTTP/2 while waiting for data, creating a virtual thread and leaking a direct buffer per loop, slow upload leads to direct memory OOM.
    - HTTP/1.1 and url-encoded form are not affected and stay non-blocking.
