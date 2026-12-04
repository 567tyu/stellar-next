"""Module community backend: the review queue and the module list, in stdlib only.

Runs with a plain `python3` - no pip install, no database server, no framework. Everything lives
in one SQLite file next to the script, so copying the directory somewhere else moves the whole
server with it.

Endpoints
    GET  /api/modules                     approved modules, in the shape the app already parses
    POST /api/modules                     {repo, name, description} -> pending, for review
    GET  /api/admin?token=...             review page, approve or reject in the browser
    GET  /admin/approve?id=..&token=..    approve one submission (the review page's buttons)
    GET  /admin/reject?id=..&token=..     reject one submission
"""

import json
import os
import sqlite3
import time
import urllib.parse
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HERE = os.path.dirname(os.path.abspath(__file__))
DATA_DIR = os.path.join(HERE, "data")
DB_PATH = os.path.join(DATA_DIR, "community.db")
TOKEN_PATH = os.path.join(DATA_DIR, "admin_token.txt")

SCHEMA = """
CREATE TABLE IF NOT EXISTS submissions (
    id          TEXT PRIMARY KEY,
    repo        TEXT NOT NULL,
    name        TEXT NOT NULL,
    description TEXT NOT NULL,
    status      TEXT NOT NULL,          -- pending | approved | rejected
    created_at  TEXT NOT NULL,
    reviewed_at TEXT
);
CREATE UNIQUE INDEX IF NOT EXISTS submissions_repo ON submissions (repo);
"""


def connect():
    os.makedirs(DATA_DIR, exist_ok=True)
    connection = sqlite3.connect(DB_PATH)
    connection.row_factory = sqlite3.Row
    connection.executescript(SCHEMA)
    return connection


def admin_token():
    """The password the review page asks for; created on first run and kept in data/."""
    if os.path.exists(TOKEN_PATH):
        with open(TOKEN_PATH, encoding="utf-8") as handle:
            token = handle.read().strip()
        if token:
            return token

    os.makedirs(DATA_DIR, exist_ok=True)
    token = uuid.uuid4().hex
    with open(TOKEN_PATH, "w", encoding="utf-8") as handle:
        handle.write(token)
    return token


def module_json(row):
    """One approved module, in the shape a ModuleRepo already deserialises into."""
    owner, _, name = row["repo"].partition("/")
    return {
        "full_name": row["repo"],
        "html_url": "https://github.com/" + row["repo"],
        "description": row["description"],
        "name": row["name"],
        "owner": {"login": owner},
        "default_branch": "main",
        "category": "community",
        "added_at": row["created_at"],
        "topics": ["shizuku-modules", "shevery-modules"],
    }


class Handler(BaseHTTPRequestHandler):
    server_version = "stellar-community"
    protocol_version = "HTTP/1.1"

    # --- helpers ---------------------------------------------------------
    def _send(self, status, body, content_type="application/json; charset=utf-8"):
        payload = body if isinstance(body, bytes) else body.encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(payload)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.end_headers()
        self.wfile.write(payload)

    def _json_body(self):
        length = int(self.headers.get("Content-Length") or 0)
        if length <= 0:
            return {}
        try:
            return json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception:
            return {}

    def _token_ok(self, params):
        supplied = params.get("token", [""])[0]
        return supplied == admin_token()

    # --- routes ----------------------------------------------------------
    def do_OPTIONS(self):
        self._send(204, b"")

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        query = urllib.parse.parse_qs(parsed.query)

        if parsed.path in ("/api/modules", "/api/modules/"):
            with connect() as connection:
                rows = connection.execute(
                    "SELECT * FROM submissions WHERE status = 'approved' ORDER BY created_at"
                ).fetchall()
            self._send(200, json.dumps([module_json(row) for row in rows]))
            return

        if parsed.path in ("/admin", "/admin/"):
            if not self._token_ok(query):
                self._send(403, "token required: /admin?token=...", "text/plain; charset=utf-8")
                return
            self._send(200, self._review_page("", query.get("token", [""])[0]), "text/html; charset=utf-8")
            return

        if parsed.path == "/admin/approve" or parsed.path == "/admin/reject":
            if not self._token_ok(query):
                self._send(403, "token required", "text/plain; charset=utf-8")
                return
            status = "approved" if parsed.path.endswith("approve") else "rejected"
            self._review(query.get("id", [""])[0], status)
            self.send_response(303)
            self.send_header("Location", "/admin?token=" + query.get("token", [""])[0])
            self.send_header("Content-Length", "0")
            self.end_headers()
            return

        self._send(404, json.dumps({"error": "not found"}))

    def do_POST(self):
        parsed = urllib.parse.urlparse(self.path)
        body = self._json_body()

        if parsed.path in ("/api/modules", "/api/modules/"):
            repo = str(body.get("repo", "")).strip()
            name = str(body.get("name", "")).strip() or repo.partition("/")[2]
            description = str(body.get("description", "")).strip()

            if repo.count("/") != 1 or not all(repo.split("/")):
                self._send(400, json.dumps({"error": "repo must be owner/name"}))
                return
            if len(name) > 80 or len(description) > 600:
                self._send(400, json.dumps({"error": "name or description too long"}))
                return

            with connect() as connection:
                existing = connection.execute(
                    "SELECT status FROM submissions WHERE repo = ?", (repo,)
                ).fetchone()
                if existing is None:
                    connection.execute(
                        "INSERT INTO submissions (id, repo, name, description, status, created_at)"
                        " VALUES (?, ?, ?, ?, 'pending', ?)",
                        (uuid.uuid4().hex, repo, name, description, time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())),
                    )
            status = "pending" if existing is None else existing["status"]
            self._send(201, json.dumps({"status": status}))
            return

        if parsed.path in ("/admin/approve", "/admin/reject"):
            if not self._token_ok(urllib.parse.parse_qs(parsed.query)):
                self._send(403, json.dumps({"error": "token required"}))
                return
            self._review(str(body.get("id", "")), "approved" if parsed.path.endswith("approve") else "rejected")
            self._send(200, json.dumps({"ok": True}))
            return

        self._send(404, json.dumps({"error": "not found"}))

    # --- review ----------------------------------------------------------
    def _review(self, submission_id, status):
        if not submission_id:
            return
        with connect() as connection:
            connection.execute(
                "UPDATE submissions SET status = ?, reviewed_at = ? WHERE id = ?",
                (status, time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()), submission_id),
            )

    def _review_page(self, message, token):
        with connect() as connection:
            rows = connection.execute(
                "SELECT * FROM submissions ORDER BY status = 'pending' DESC, created_at DESC"
            ).fetchall()

        def row_html(row):
            actions = ""
            if row["status"] == "pending":
                actions = (
                    f'<a class="ok" href="/admin/approve?id={row["id"]}&token={token}">通过</a>'
                    f'<a class="no" href="/admin/reject?id={row["id"]}&token={token}">拒绝</a>'
                )
            return (
                "<tr>"
                f"<td><code>{row['repo']}</code><br><span class='muted'>{row['name']}</span>"
                f"<br><span class='muted'>{row['description']}</span></td>"
                f"<td>{row['status']}</td><td>{row['created_at']}</td><td>{actions}</td>"
                "</tr>"
            )

        body = "".join(row_html(row) for row in rows) or (
            "<tr><td colspan='4' class='muted'>还没有提交</td></tr>"
        )
        return f"""<!doctype html><html><head><meta charset="utf-8">
<title>stellar 模块社区 · 审核</title>
<style>
body{{font-family:system-ui,sans-serif;margin:24px;background:#fffbfe;color:#1c1b1f}}
table{{border-collapse:collapse;width:100%}}
th,td{{text-align:left;padding:10px;border-bottom:1px solid #e7e0ec;vertical-align:top}}
th{{color:#6750a4}}
.muted{{color:#6b6b6b;font-size:12px}}
.ok,.no{{display:inline-block;padding:6px 12px;margin-right:8px;border-radius:999px;
text-decoration:none;font-size:13px}}
.ok{{background:#6750a4;color:#fff}} .no{{border:1px solid #6750a4;color:#6750a4}}
h1{{font-size:20px}}
</style></head><body>
<h1>模块提交审核</h1>
<p class="muted">通过后会出现在应用“发现模块”的列表里。当前地址：<code>/api/modules</code></p>
{message}
<table><thead><tr><th>模块</th><th>状态</th><th>提交时间</th><th></th></tr></thead>
<tbody>{body}</tbody></table>
</body></html>"""


def make_server(host="0.0.0.0", port=8000):
    return ThreadingHTTPServer((host, port), Handler)


if __name__ == "__main__":
    server = make_server(
        os.environ.get("STELLAR_HOST", "0.0.0.0"),
        int(os.environ.get("STELLAR_PORT", "8000")),
    )
    print(f"listening on http://{server.server_address[0]}:{server.server_address[1]}")
    print(f"review page: /admin?token={admin_token()}")
    server.serve_forever()
