const ORG_ID = "bmp-main";
const encoder = new TextEncoder();
const json = (data, status = 200) => new Response(JSON.stringify(data), {
  status, headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store", "access-control-allow-origin": "*", "access-control-allow-headers": "authorization,content-type,x-bootstrap-secret", "access-control-allow-methods": "GET,POST,PATCH,DELETE,OPTIONS" }
});
const fail = (message, status = 400) => json({ error: message }, status);
const hex = bytes => [...new Uint8Array(bytes)].map(x => x.toString(16).padStart(2,"0")).join("");
async function digest(value) { return hex(await crypto.subtle.digest("SHA-256", encoder.encode(value))); }
async function passwordHash(password, salt) {
  const material = await crypto.subtle.importKey("raw", encoder.encode(password), "PBKDF2", false, ["deriveBits"]);
  return hex(await crypto.subtle.deriveBits({ name:"PBKDF2", salt:encoder.encode(salt), iterations:310000, hash:"SHA-256" }, material, 256));
}
function token() { return crypto.randomUUID() + crypto.randomUUID().replaceAll("-",""); }
async function body(req) { try { return await req.json(); } catch { return null; } }
async function audit(db, user, action, targetType, targetId, metadata = {}) {
  await db.prepare("INSERT INTO audit_logs (id,organization_id,actor_user_id,target_type,target_id,action,metadata_json) VALUES (?,?,?,?,?,?,?)")
    .bind(crypto.randomUUID(), ORG_ID, user.id, targetType, targetId, action, JSON.stringify(metadata)).run();
}
async function auth(req, env) {
  const raw = (req.headers.get("authorization") || "").replace(/^Bearer\s+/i,"");
  if (!raw) return null;
  const row = await env.DB.prepare("SELECT s.id AS session_id,s.expires_at,u.id,u.email,u.display_name,u.role,u.status FROM sessions s JOIN users u ON u.id=s.user_id WHERE s.token_hash=? AND s.revoked_at IS NULL AND s.expires_at>? AND u.status='ACTIVE' AND u.organization_id=?")
    .bind(await digest(raw), new Date().toISOString(), ORG_ID).first();
  return row || null;
}
function admin(user) { return user?.role === "ADMIN"; }
async function route(req, env) {
  if (req.method === "OPTIONS") return new Response(null,{status:204,headers:{"access-control-allow-origin":"*","access-control-allow-headers":"authorization,content-type,x-bootstrap-secret","access-control-allow-methods":"GET,POST,PATCH,DELETE,OPTIONS"}});
  const url = new URL(req.url), path = url.pathname;
  if (req.method === "GET" && path === "/health") return json({ok:true,service:"business-manager-pro-api",version:"0.1.0"});
  if (req.method === "POST" && path === "/auth/signup") {
    const b=await body(req); if(!b || typeof b.email!=="string" || typeof b.password!=="string" || typeof b.name!=="string") return fail("Invalid signup details");
    const email=b.email.trim().toLowerCase(), name=b.name.trim();
    if(email.length>254 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || name.length<2 || name.length>100 || b.password.length<10 || b.password.length>128) return fail("Check email, name, and password (10–128 characters)");
    const exists=await env.DB.prepare("SELECT id FROM users WHERE organization_id=? AND email=?").bind(ORG_ID,email).first();
    if(exists) return fail("Unable to create account. Check details or contact the administrator.",409);
    const salt=token(), id=crypto.randomUUID(), hash=await passwordHash(b.password,salt);
    await env.DB.prepare("INSERT INTO users (id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status) VALUES (?,?,?,?,?,?, 'password','EMPLOYEE','PENDING')")
      .bind(id,ORG_ID,email,name,hash,salt).run();
    return json({ok:true,status:"PENDING",message:"Account request submitted. An administrator must approve it before login."},201);
  }
  if (req.method === "POST" && path === "/auth/login") {
    const b=await body(req); if(!b || typeof b.email!=="string" || typeof b.password!=="string") return fail("Invalid credentials",401);
    const email=b.email.trim().toLowerCase();
    const u=await env.DB.prepare("SELECT * FROM users WHERE organization_id=? AND email=?").bind(ORG_ID,email).first();
    if(!u || !u.password_hash || (await passwordHash(b.password,u.password_salt)) !== u.password_hash) return fail("Invalid email or password",401);
    if(u.status!=="ACTIVE") return fail("Account is awaiting approval or has been disabled",403);
    const raw=token(), sid=crypto.randomUUID(), expires=new Date(Date.now()+7*86400000).toISOString();
    await env.DB.prepare("INSERT INTO sessions (id,user_id,token_hash,expires_at) VALUES (?,?,?,?)").bind(sid,u.id,await digest(raw),expires).run();
    await audit(env.DB,u,"login","session",sid);
    return json({token:raw,expiresAt:expires,user:{id:u.id,email:u.email,name:u.display_name,role:u.role}});
  }
  const user=await auth(req,env);
  if (!user && !["/health","/auth/signup","/auth/login","/admin/bootstrap"].includes(path)) return fail("Authentication required",401);
  if (req.method==="POST" && path==="/auth/logout") {
    if(!user) return fail("Authentication required",401);
    await env.DB.prepare("UPDATE sessions SET revoked_at=? WHERE id=?").bind(new Date().toISOString(),user.session_id).run();
    await audit(env.DB,user,"logout","session",user.session_id);
    return json({ok:true});
  }
  if (req.method==="GET" && path==="/me") return user?json({user:{id:user.id,email:user.email,name:user.display_name,role:user.role}}):fail("Authentication required",401);
  if (req.method==="POST" && path==="/admin/bootstrap") {
    if(!env.BOOTSTRAP_SECRET || req.headers.get("x-bootstrap-secret")!==env.BOOTSTRAP_SECRET) return fail("Not found",404);
    const b=await body(req); if(!b || typeof b.email!=="string") return fail("Email required");
    const count=await env.DB.prepare("SELECT COUNT(*) AS n FROM users WHERE organization_id=? AND role='ADMIN'").bind(ORG_ID).first();
    if(count.n>0) return fail("Admin bootstrap has already been completed",409);
    const result=await env.DB.prepare("UPDATE users SET role='ADMIN',status='ACTIVE',updated_at=CURRENT_TIMESTAMP WHERE organization_id=? AND email=? AND status='PENDING'")
      .bind(ORG_ID,b.email.trim().toLowerCase()).run();
    if(!result.meta.changes) return fail("Sign up with the intended admin email first, then retry bootstrap",404);
    return json({ok:true,message:"Initial administrator activated. Remove/rotate bootstrap secret immediately."});
  }
  if (path.startsWith("/admin/") && path!=="/admin/bootstrap" && !admin(user)) return fail("Administrator access required",403);
  if (req.method==="GET" && path==="/admin/employees") {
    const rows=await env.DB.prepare("SELECT id,email,display_name,role,status,created_at FROM users WHERE organization_id=? ORDER BY created_at DESC").bind(ORG_ID).all();
    return json({employees:rows.results});
  }
  if (req.method==="PATCH" && path.startsWith("/admin/employees/")) {
    const id=decodeURIComponent(path.split("/").pop()), b=await body(req);
    if(!b || !["ACTIVE","DISABLED"].includes(b.status)) return fail("Invalid status");
    await env.DB.prepare("UPDATE users SET status=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND role='EMPLOYEE'").bind(b.status,id,ORG_ID).run();
    await audit(env.DB,user,"employee_"+b.status.toLowerCase(),"user",id);
    return json({ok:true});
  }
  if (req.method==="GET" && path==="/admin/overview") {
    const rows=await env.DB.prepare("SELECT u.id,u.email,u.display_name,u.status,(SELECT COUNT(*) FROM customers c WHERE c.owner_user_id=u.id AND c.deleted_at IS NULL) AS customers FROM users u WHERE u.organization_id=? ORDER BY u.created_at").bind(ORG_ID).all();
    return json({employees:rows.results});
  }
  if (path==="/customers" && req.method==="GET") {
    const rows=admin(user)
      ? await env.DB.prepare("SELECT * FROM customers WHERE organization_id=? AND deleted_at IS NULL ORDER BY updated_at DESC").bind(ORG_ID).all()
      : await env.DB.prepare("SELECT * FROM customers WHERE organization_id=? AND owner_user_id=? AND deleted_at IS NULL ORDER BY updated_at DESC").bind(ORG_ID,user.id).all();
    return json({customers:rows.results});
  }
  if (path==="/customers" && req.method==="POST") {
    const b=await body(req); if(!b || typeof b.name!=="string" || !b.name.trim()) return fail("Customer name is required");
    const id=crypto.randomUUID();
    await env.DB.prepare("INSERT INTO customers (id,organization_id,owner_user_id,name,phone,address,payload_json) VALUES (?,?,?,?,?,?,?)")
      .bind(id,ORG_ID,user.id,b.name.trim().slice(0,160),String(b.phone||"").slice(0,40),String(b.address||"").slice(0,500),JSON.stringify(b.extra||{})).run();
    await audit(env.DB,user,"create","customer",id);
    return json({ok:true,id},201);
  }
  if (path.startsWith("/customers/") && req.method==="PATCH") {
    const id=decodeURIComponent(path.split("/").pop()), b=await body(req);
    const result=admin(user)
      ? await env.DB.prepare("UPDATE customers SET name=?,phone=?,address=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND deleted_at IS NULL").bind(String(b?.name||"").slice(0,160),String(b?.phone||"").slice(0,40),String(b?.address||"").slice(0,500),id,ORG_ID).run()
      : await env.DB.prepare("UPDATE customers SET name=?,phone=?,address=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND owner_user_id=? AND deleted_at IS NULL").bind(String(b?.name||"").slice(0,160),String(b?.phone||"").slice(0,40),String(b?.address||"").slice(0,500),id,ORG_ID,user.id).run();
    if(!result.meta.changes) return fail("Record not found or not permitted",404);
    await audit(env.DB,user,"update","customer",id);
    return json({ok:true});
  }
  if (path.startsWith("/customers/") && req.method==="DELETE") {
    const id=decodeURIComponent(path.split("/").pop());
    const result=admin(user)
      ? await env.DB.prepare("UPDATE customers SET deleted_at=CURRENT_TIMESTAMP,version=version+1 WHERE id=? AND organization_id=? AND deleted_at IS NULL").bind(id,ORG_ID).run()
      : await env.DB.prepare("UPDATE customers SET deleted_at=CURRENT_TIMESTAMP,version=version+1 WHERE id=? AND organization_id=? AND owner_user_id=? AND deleted_at IS NULL").bind(id,ORG_ID,user.id).run();
    if(!result.meta.changes) return fail("Record not found or not permitted",404);
    await audit(env.DB,user,"delete","customer",id);
    return json({ok:true});
  }
  if (req.method==="GET" && path==="/admin/audit") {
    const rows=await env.DB.prepare("SELECT a.*,u.email AS actor_email FROM audit_logs a JOIN users u ON u.id=a.actor_user_id WHERE a.organization_id=? ORDER BY a.created_at DESC LIMIT 500").bind(ORG_ID).all();
    return json({events:rows.results});
  }
  return fail("Route not found",404);
}
export default { async fetch(req,env) { try { return await route(req,env); } catch(e) { return json({error:"Internal server error"},500); } } };
