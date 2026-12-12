"""Local account API for Mars Colony Manager. Run with Python 3.10 or newer."""

import argparse
from contextlib import contextmanager
from hashlib import pbkdf2_hmac, sha256
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from pathlib import Path
import re
import secrets
import sqlite3
import time
import uuid


SESSION_LIFETIME_MS = 30 * 24 * 60 * 60 * 1000
EMAIL = re.compile(r"[^\s@]+@[^\s@]+\.[^\s@]+", re.ASCII)
TOKEN = re.compile(r"[A-Za-z0-9_-]{43}")


class ApiError(Exception):
    def __init__(self, status, message):
        super().__init__(message)
        self.status = status


def now_ms():
    return time.time_ns() // 1_000_000


def password_hash(password, salt):
    return pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 600_000)


def token_digest(token):
    return sha256(token.encode("ascii")).digest()


class Accounts:
    def __init__(self, path):
        self.path = path
        self.path.parent.mkdir(parents=True, exist_ok=True)
        with self.connect() as db:
            db.executescript("""
                PRAGMA journal_mode = WAL;
                CREATE TABLE IF NOT EXISTS accounts (
                    id TEXT PRIMARY KEY,
                    display_name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    salt BLOB NOT NULL,
                    password_hash BLOB NOT NULL,
                    joined_at INTEGER NOT NULL
                );
                CREATE TABLE IF NOT EXISTS sessions (
                    token_hash BLOB PRIMARY KEY,
                    user_id TEXT NOT NULL REFERENCES accounts(id) ON DELETE CASCADE,
                    expires_at INTEGER NOT NULL
                );
                CREATE INDEX IF NOT EXISTS sessions_expiry ON sessions(expires_at);
            """)

    @contextmanager
    def connect(self):
        db = sqlite3.connect(self.path, timeout=5)
        db.row_factory = sqlite3.Row
        try:
            db.execute("PRAGMA foreign_keys = ON")
            with db:
                yield db
        finally:
            db.close()

    def register(self, body):
        email, password = self.credentials(body)
        name = body.get("display_name")
        if not isinstance(name, str) or not 2 <= len(name.strip()) <= 40:
            raise ApiError(400, "Enter a call sign with 2 to 40 characters.")
        if len(password) < 8:
            raise ApiError(400, "Use a password with at least 8 characters.")

        user_id = str(uuid.uuid4())
        salt = secrets.token_bytes(16)
        hashed = password_hash(password, salt)
        with self.connect() as db:
            try:
                db.execute(
                    "INSERT INTO accounts VALUES (?, ?, ?, ?, ?, ?)",
                    (user_id, name.strip(), email, salt, hashed, now_ms()),
                )
            except sqlite3.IntegrityError:
                raise ApiError(409, "An account already uses this email.") from None
            return self.new_session(db, user_id)

    def sign_in(self, body):
        email, password = self.credentials(body)
        with self.connect() as db:
            user = db.execute("SELECT * FROM accounts WHERE email = ?", (email,)).fetchone()

        # Use the same password calculation for a missing email.
        candidate = password_hash(password, user["salt"] if user else bytes(16))
        match = secrets.compare_digest(candidate, user["password_hash"] if user else bytes(32))
        if not user or not match:
            raise ApiError(401, "The email or password is incorrect.")

        with self.connect() as db:
            return self.new_session(db, user["id"])

    def profile(self, token):
        with self.connect() as db:
            user = db.execute("""
                SELECT accounts.id, accounts.display_name, accounts.email, accounts.joined_at
                FROM sessions JOIN accounts ON accounts.id = sessions.user_id
                WHERE sessions.token_hash = ? AND sessions.expires_at > ?
            """, (token_digest(token), now_ms())).fetchone()
            if user is None:
                raise ApiError(401, "Please sign in again.")
            return dict(user)

    def sign_out(self, token):
        with self.connect() as db:
            db.execute("DELETE FROM sessions WHERE token_hash = ?", (token_digest(token),))

    @staticmethod
    def credentials(body):
        email, password = body.get("email"), body.get("password")
        if not isinstance(email, str) or not 3 <= len(email.strip()) <= 254:
            raise ApiError(400, "Enter a valid email address.")
        email = email.strip().lower()
        if not email.isascii() or not EMAIL.fullmatch(email):
            raise ApiError(400, "Enter a valid email address.")
        if not isinstance(password, str) or not 1 <= len(password) <= 128:
            raise ApiError(400, "Enter a password up to 128 characters.")
        try:
            password.encode("utf-8")
        except UnicodeError:
            raise ApiError(400, "The password contains unsupported text.") from None
        return email, password

    @staticmethod
    def new_session(db, user_id):
        current = now_ms()
        expires_at = current + SESSION_LIFETIME_MS
        token = secrets.token_urlsafe(32)
        db.execute("DELETE FROM sessions WHERE expires_at <= ?", (current,))
        db.execute("INSERT INTO sessions VALUES (?, ?, ?)", (token_digest(token), user_id, expires_at))
        return {"user_id": user_id, "token": token, "expires_at": expires_at}


class AccountHandler(BaseHTTPRequestHandler):
    server_version = "MarsAccounts"
    sys_version = ""
    timeout = 10

    def do_GET(self):
        self.dispatch("GET")

    def do_POST(self):
        self.dispatch("POST")

    def do_DELETE(self):
        self.dispatch("DELETE")

    def dispatch(self, method):
        accounts = self.server.accounts
        try:
            route = (method, self.path)
            if route == ("GET", "/health"):
                self.respond(200, {"status": "ok"})
            elif route == ("POST", "/v1/register"):
                self.respond(201, accounts.register(self.json_body()))
            elif route == ("POST", "/v1/session"):
                self.respond(200, accounts.sign_in(self.json_body()))
            elif route == ("GET", "/v1/profile"):
                self.respond(200, accounts.profile(self.bearer_token()))
            elif route == ("DELETE", "/v1/session"):
                accounts.sign_out(self.bearer_token())
                self.respond(204)
            else:
                self.respond(404, {"error": "This endpoint does not exist."})
        except ApiError as error:
            self.respond(error.status, {"error": str(error)})
        except (sqlite3.Error, UnicodeError):
            self.respond(503, {"error": "The account service is unavailable. Try again."})

    def json_body(self):
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if not 1 <= size <= 16_384:
                raise ValueError
            body = json.loads(self.rfile.read(size).decode("utf-8"))
            if not isinstance(body, dict):
                raise ValueError
            return body
        except (ValueError, OSError):
            raise ApiError(400, "The account request is invalid.") from None

    def bearer_token(self):
        token = self.headers.get("Authorization", "").removeprefix("Bearer ")
        if not TOKEN.fullmatch(token):
            raise ApiError(401, "Please sign in again.")
        return token

    def respond(self, status, payload=None):
        body = json.dumps(payload).encode("utf-8") if payload is not None else b""
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            self.wfile.write(body)

    def log_request(self, code="-", size="-"):
        # Keep account requests out of server logs.
        pass


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8787)
    parser.add_argument("--database", type=Path, default=Path(__file__).parent / "data" / "accounts.sqlite3")
    args = parser.parse_args()

    with ThreadingHTTPServer(("127.0.0.1", args.port), AccountHandler) as server:
        server.accounts = Accounts(args.database)
        print(f"Mars account API listening on http://127.0.0.1:{server.server_port}", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass


if __name__ == "__main__":
    main()
