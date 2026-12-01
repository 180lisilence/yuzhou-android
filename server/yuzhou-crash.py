import http.server, socketserver, time, os, json

LOG = "/var/log/yuzhou-crash.log"

class H(http.server.BaseHTTPRequestHandler):
    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0") or 0)
        body = self.rfile.read(min(n, 200000)).decode("utf-8", "replace")
        try:
            with open(LOG, "a", encoding="utf-8") as f:
                f.write(json.dumps({"t": time.strftime("%Y-%m-%d %H:%M:%S"), "ip": self.client_address[0],
                                    "body": body[:8000]}, ensure_ascii=False) + "\n")
        except Exception:
            pass
        self.send_response(200)
        self.send_header("Content-Type", "text/plain")
        self.end_headers()
        self.wfile.write(b"ok")
    def log_message(self, *a):
        pass

class S(socketserver.ThreadingTCPServer):
    allow_reuse_address = True

S(("127.0.0.1", 9091), H).serve_forever()