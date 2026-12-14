#!/usr/bin/env python3
"""Privately provision the single Business Manager Pro Admin on the owner's PC.
The temporary app password is entered without echo and is never passed to Wrangler.
Only a salted verifier is written to the dedicated D1 database.
"""
import getpass
import hashlib
import os
import pathlib
import secrets
import shutil
import subprocess
import sys
import tempfile
import uuid

EMAIL = "basittv01@gmail.com"
DB = "business-manager-pro-prod"
WORKER = "business-manager-pro-api"
ORG = "bmp-main"
HERE = pathlib.Path(__file__).resolve().parent

def run(args, *, input_text=None):
    return subprocess.run(
        args, cwd=HERE, input=input_text, text=True,
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
    )

if not sys.stdin.isatty():
    sys.exit("A private interactive terminal is required; do not pass a password as an argument or environment variable.")

wrangler = shutil.which("wrangler")
if not wrangler:
    sys.exit("Install Wrangler v4, run 'wrangler login', then run this script again.")

if run([wrangler, "whoami"]).returncode:
    sys.exit("Wrangler is not authenticated. Run 'wrangler login' with the Cloudflare account that owns the dedicated Business Manager Pro resources.")

password = getpass.getpass("Initial Business Manager Pro temporary app password: ")
confirm = getpass.getpass("Confirm temporary app password: ")
if password != confirm or not 6 <= len(password.encode("utf-16-le")) // 2 <= 128 or not password.strip() or any(ord(c) < 32 or 127 <= ord(c) <= 159 for c in password):
    sys.exit("The temporary passwords must match and contain 6–128 characters, without control characters.")

# This is the exact two-stage KDF used by Android and the Worker.
proof = hashlib.pbkdf2_hmac(
    "sha256", password.encode("utf-8"),
    ("BusinessManagerPro/v1/" + EMAIL).encode("utf-8"), 600000
).hex()
salt = secrets.token_hex(32)
digest = hashlib.pbkdf2_hmac("sha256", proof.encode("ascii"), salt.encode("ascii"), 12000).hex()
del password, confirm, proof

# The reserved Admin email must match the Worker-side ADMIN_EMAIL allowlist.
secret = run([wrangler, "secret", "put", "ADMIN_EMAIL", "--name", WORKER], input_text=EMAIL + "\n")
if secret.returncode:
    sys.exit("Could not configure the reserved Admin email on the dedicated Worker. No Admin account was created.")

uid = str(uuid.uuid4())
sql = (
    "INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status,must_change) "
    f"VALUES('{uid}','{ORG}','{EMAIL}','Owner','{digest}','{salt}','owner-provisioned','ADMIN','ACTIVE',1);"
)
fd, path = tempfile.mkstemp(prefix="bmp-owner-", suffix=".sql")
try:
    with os.fdopen(fd, "w", encoding="utf-8") as handle:
        handle.write(sql)
    result = run([wrangler, "d1", "execute", DB, "--remote", "--file", path])
    if result.returncode:
        sys.exit("Admin provisioning failed. Check the dedicated D1 access and whether an Admin already exists; no existing account was overwritten.")
finally:
    pathlib.Path(path).unlink(missing_ok=True)

print("Admin provisioned. Sign in once, then immediately choose a strong new app password (6–128 characters; a longer, unique password is recommended).")
