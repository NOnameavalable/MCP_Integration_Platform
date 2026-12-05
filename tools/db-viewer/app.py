"""Read-only live viewer for the gateway's SQLite database.

Serves a single page plus a tiny JSON API. The database is always opened with
SQLite's read-only URI mode, so this process can never modify gateway data.
"""

import base64
import hmac
import json
import os
import sqlite3
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

DB_PATH = os.environ.get("DB_PATH", "/data/mcp-relay.db")
PORT = int(os.environ.get("PORT", "8080"))
INDEX_HTML = (Path(__file__).parent / "index.html").read_bytes()
MAX_LIMIT = 500
VIEWER_USER = os.environ.get("DB_VIEWER_USER", "admin")
VIEWER_PASSWORD = os.environ.get("DB_VIEWER_PASSWORD", "")
if not VIEWER_PASSWORD:
    raise SystemExit("DB_VIEWER_PASSWORD must be set")
EXPECTED_AUTH = "Basic " + base64.b64encode(
    f"{VIEWER_USER}:{VIEWER_PASSWORD}".encode()
).decode()


def connect():
    conn = sqlite3.connect(f"file:{DB_PATH}?mode=ro", uri=True, timeout=5)
    conn.row_factory = sqlite3.Row
    return conn


def quote(identifier):
    return '"' + identifier.replace('"', '""') + '"'


def table_names(conn):
    rows = conn.execute(
        "SELECT name FROM sqlite_master WHERE type = 'table' "
        "AND name NOT LIKE 'sqlite_%' ORDER BY name"
    )
    return [row["name"] for row in rows]


def list_tables():
    with connect() as conn:
        tables = []
        for name in table_names(conn):
            columns = [
                {"name": c["name"], "type": c["type"], "pk": c["pk"] > 0}
                for c in conn.execute(f"PRAGMA table_info({quote(name)})")
            ]
            count = conn.execute(f"SELECT count(*) FROM {quote(name)}").fetchone()[0]
            tables.append({"name": name, "count": count, "columns": columns})
        return {"database": DB_PATH, "tables": tables}


def table_rows(name, limit, offset, query):
    with connect() as conn:
        if name not in table_names(conn):
            raise LookupError(f"unknown table: {name}")
        columns = [c["name"] for c in conn.execute(f"PRAGMA table_info({quote(name)})")]
        where, params = "", []
        if query:
            where = " WHERE " + " OR ".join(
                f"CAST({quote(c)} AS TEXT) LIKE ?" for c in columns
            )
            params = [f"%{query}%"] * len(columns)
        total = conn.execute(
            f"SELECT count(*) FROM {quote(name)}{where}", params
        ).fetchone()[0]
        rows = conn.execute(
            f"SELECT * FROM {quote(name)}{where} LIMIT ? OFFSET ?",
            [*params, limit, offset],
        ).fetchall()
        return {
            "table": name,
            "columns": columns,
            "rows": [list(row) for row in rows],
            "total": total,
            "limit": limit,
            "offset": offset,
        }


class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        url = urlparse(self.path)
        args = parse_qs(url.query)
        if url.path == "/healthz":
            self.send(200, b"ok", "text/plain")
            return
        supplied = self.headers.get("Authorization", "")
        if not hmac.compare_digest(supplied.encode(), EXPECTED_AUTH.encode()):
            self.send_response(401)
            self.send_header("WWW-Authenticate", 'Basic realm="MCP Relay DB", charset="UTF-8"')
            self.send_header("Content-Length", "0")
            self.end_headers()
            return
        try:
            if url.path == "/":
                self.send(200, INDEX_HTML, "text/html; charset=utf-8")
            elif url.path == "/api/tables":
                self.send_json(200, list_tables())
            elif url.path == "/api/rows":
                limit = min(max(int(args.get("limit", ["100"])[0]), 1), MAX_LIMIT)
                offset = max(int(args.get("offset", ["0"])[0]), 0)
                self.send_json(200, table_rows(
                    args.get("table", [""])[0], limit, offset, args.get("q", [""])[0].strip()
                ))
            else:
                self.send_json(404, {"error": "not found"})
        except LookupError as error:
            self.send_json(404, {"error": str(error)})
        except ValueError:
            self.send_json(400, {"error": "invalid limit or offset"})
        except sqlite3.Error as error:
            self.send_json(503, {"error": f"database unavailable: {error}"})

    def send_json(self, status, payload):
        self.send(status, json.dumps(payload).encode(), "application/json")

    def send(self, status, body, content_type):
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        pass


if __name__ == "__main__":
    print(f"db-viewer serving {DB_PATH} on :{PORT}", flush=True)
    ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
