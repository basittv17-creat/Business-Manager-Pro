#!/usr/bin/env python3
"""Run only on the owner's trusted computer with authenticated Wrangler.
The password is entered without echo; no plaintext or verifier is printed.
"""
import getpass, hashlib, os, pathlib, secrets, subprocess, tempfile, uuid, sys
EMAIL = "basittv01@gmail.com"
DB = "business-manager-pro-prod"
ORG = "bmp-main"
if not sys.stdin.isatty():
    sys.exit("A private interactive terminal is required.")
password = getpass.getpass("Initial Business Manager Pro app password: ")
confirm = getpass.getpass("Confirm app password: ")
if password != confirm or not 10 <= len(password) <= 128:
    sys.exit("Passwords must match and contain 10–128 characters.")
proof = hashlib.pbkdf2_hmac("sha256", password.encode(), ("BusinessManagerPro/v1/"+EMAIL).encode(), 600000).hex()
salt = secrets.token_hex(32)
digest = hashlib.pbkdf2_hmac("sha256", proof.encode(), salt.encode(), 12000).hex()
del password, confirm, proof
uid = str(uuid.uuid4())
# Fixed identifiers and generated hex values only; no arbitrary user SQL.
sql = ("INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status,must_change) "
       f"VALUES('{uid}','{ORG}','{EMAIL}','Owner','{digest}','{salt}','owner-provisioned','ADMIN','ACTIVE',1);")
fd, path = tempfile.mkstemp(prefix="bmp-owner-", suffix=".sql")
try:
    with os.fdopen(fd, "w") as handle:
        handle.write(sql)
    result = subprocess.run(["npx", "--no-install", "wrangler", "d1", "execute", DB, "--remote", "--file", path],
        cwd=pathlib.Path(__file__).resolve().parent, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    if result.returncode:
        sys.exit("Provisioning failed. Check authorized Wrangler access and whether Admin already exists. No existing account was overwritten.")
    print("Admin provisioned. Log in with your app password and change it on first login.")
finally:
    os.unlink(path)
