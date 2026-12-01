import http.server, socketserver, time, os, json, html

LOG = "/var/log/yuzhou-crash.log"

PAGE = """<!doctype html><meta charset=utf-8>
<title>语舟 · 崩溃面板</title>
<style>body{background:#0B0E14;color:#EDF1F5;font:13px/1.6 -apple-system,system-ui,sans-serif;padding:18px}
h1{font-size:18px;color:#10B6A0;margin:0 0 12px}
table{border-collapse:collapse;width:100%%}
td,th{border-bottom:1px solid #212734;padding:8px;vertical-align:top}
th{color:#9AA5B1;text-align:left;font-weight:400}
pre{white-space:pre-wrap;color:#C9D3DE;margin:0;font-size:12px}
.k{color:#9AA5B1}</style>
<h1>语舟 · 崩溃面板（最近 %d 条 / 共 %d 条）</h1><table>
<tr><th>时间</th><th>IP</th><th>内容</th></tr>%s</table>"""


def tail(n=50):
    if not os.path.exists(LOG):
        return [], 0
    with open(LOG, "r", encoding="utf-8", errors="replace") as f:
        lines = [l for l in f.read().splitlines() if l.strip()]
    rows = []
    for l in lines[-n:][::-1]:
        try:
            o = json.loads(l)
            rows.append((o.get("t", ""), o.get("ip", ""), o.get("body", "")))
        except Exception:
            rows.append(("", "", l))
    return rows, len(lines)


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

    def do_GET(self):
        rows, total = tail()
        body = "".join("<tr><td class=k>%s</td><td class=k>%s</td><td><pre>%s</pre></td></tr>"
                       % (html.escape(t), html.escape(ip), html.escape(b)) for t, ip, b in rows)
        page = PAGE % (len(rows), total, body)
        data = page.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "text/html; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *a):
        pass


class S(socketserver.ThreadingTCPServer):
    allow_reuse_address = True


S(("127.0.0.1", 9091), H).serve_forever()
