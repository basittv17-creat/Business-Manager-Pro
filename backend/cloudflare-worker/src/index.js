const org="bmp-main", enc=new TextEncoder(), uuid=()=>crypto.randomUUID()
const hex=b=>Array.from(new Uint8Array(b),x=>x.toString(16).padStart(2,"0")).join("")
const random=()=>hex(crypto.getRandomValues(new Uint8Array(32)))
const hash=async s=>hex(await crypto.subtle.digest("SHA-256",enc.encode(s)))
function check(v,status=400){if(!v)throw new Fault(status)}
class Fault extends Error { constructor(status){super();this.status=status} }
function equal(a,b){
  if(typeof a!=="string"||typeof b!=="string"||a.length!==b.length)return false
  let diff=0
  for(let i=0;i<a.length;i++)diff|=a.charCodeAt(i)^b.charCodeAt(i)
  return diff===0
}
function text(v,max,min=1){check(typeof v==="string"&&v.length>=min&&v.length<=max&&!v.includes("\0"));return v}
function address(v){
  const email=text(v,254).trim().toLowerCase()
  check(/^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,63}$/.test(email));return email
}
function id(v){check(typeof v==="string"&&/^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$/.test(v));return v}
function number(n,min=0,max=Number.MAX_SAFE_INTEGER){check(Number.isSafeInteger(n)&&n>=min&&n<=max);return n}
function credential(v){check(typeof v==="string"&&/^[a-f0-9]{64}$/.test(v));return v}
// Android first stretches the password with 600k iterations. Only that proof crosses TLS.
async function derive(proof,salt){
  const key=await crypto.subtle.importKey("raw",enc.encode(credential(proof)),"PBKDF2",false,["deriveBits"])
  return hex(await crypto.subtle.deriveBits({name:"PBKDF2",salt:enc.encode(salt),iterations:12000,hash:"SHA-256"},key,256))
}
let googleKeys
function googleAudience(env){
  const audience=env.GOOGLE_CLIENT_ID
  check(typeof audience==="string"&&/^[a-z0-9-]+\.apps\.googleusercontent\.com$/i.test(audience),503)
  return audience
}
function base64url(part){
  check(/^[A-Za-z0-9_-]+$/.test(part),401)
  try{return Uint8Array.from(atob(part.replaceAll("-","+").replaceAll("_","/")),c=>c.charCodeAt(0))}
  catch{throw new Fault(401)}
}
function jwtPart(part){
  try{return JSON.parse(new TextDecoder().decode(base64url(part)))}
  catch{throw new Fault(401)}
}
async function verifiedGoogle(token,email,env,now){
  const audience=googleAudience(env)
  const parts=text(token,8192).split(".")
  check(parts.length===3,401)
  const header=jwtPart(parts[0]), claims=jwtPart(parts[1])
  check(header?.alg==="RS256"&&typeof header.kid==="string",401)
  const seconds=Math.floor(now/1000)
  check(claims?.aud===audience&&["accounts.google.com","https://accounts.google.com"].includes(claims.iss)&&
    claims.email_verified===true&&typeof claims.email==="string"&&claims.email.toLowerCase()===email&&email.endsWith("@gmail.com")&&
    typeof claims.sub==="string"&&claims.sub.length>0&&claims.sub.length<=255&&
    Number.isSafeInteger(claims.exp)&&claims.exp>seconds&&Number.isSafeInteger(claims.iat)&&claims.iat>=seconds-600&&claims.iat<=seconds+30,401)
  if(!googleKeys||googleKeys.expires<=now){
    const response=await fetch("https://www.googleapis.com/oauth2/v3/certs",{redirect:"error",signal:AbortSignal.timeout(5000)})
    check(response.ok,503)
    const {keys}=await response.json()
    check(Array.isArray(keys),503)
    const age=Number(/max-age=(\d+)/i.exec(response.headers.get("cache-control")||"")?.[1]||60)
    googleKeys={keys,expires:now+Math.min(age,3600)*1000}
  }
  const jwk=googleKeys.keys.find(key=>key.kid===header.kid&&key.kty==="RSA"&&key.alg==="RS256"&&key.use==="sig")
  check(jwk,401)
  const algorithm={name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"}
  const key=await crypto.subtle.importKey("jwk",jwk,algorithm,false,["verify"])
  const signedClaims=parts.slice(0,2).join(".")
  check(await crypto.subtle.verify(algorithm,key,base64url(parts[2]),enc.encode(signedClaims)),401)
  return {subject:claims.sub,hash:await hash(signedClaims),expires:claims.exp*1000}
}
const recordKeys="id kind name phone date party stock bill qty cost price paid start expiry method ref notes vendor created updated address".split(" ")
const kinds=["Customer","Vendor","Stock","Sale","Expense","Payment","Receipt"]
function reviewRecord(payload){
  const row=JSON.parse(payload)
  const keys=row.kind==="Settings"?["kind","currency","days"]:recordKeys
  return Object.fromEntries(keys.filter(key=>Object.hasOwn(row,key)).map(key=>[key,row[key]]))
}
async function route(req,env){
  const url=new URL(req.url),path=url.pathname,now=Date.now(),db=env.DB
  check(url.protocol==="https:"&&!req.headers.has("Origin"),403)
  if(path==="/health"&&req.method==="GET"){
    const ready=await db.prepare("SELECT 1 AS ok FROM organizations WHERE id=?").bind(org).first()
    check(ready?.ok,503)
    return {ok:true,version:"1.0.0",service:"business-manager-pro-api"}
  }
  check(req.method==="POST",405)
  check(req.headers.get("content-type")?.split(";")[0]==="application/json",415)
  const length=Number(req.headers.get("content-length"))
  check(length>0&&length<=65536,413)
  const raw=await req.arrayBuffer()
  check(raw.byteLength===length,413)
  let b
  try{ b=JSON.parse(new TextDecoder().decode(raw)) }catch{throw new Fault(400)}
  check(b&&typeof b==="object"&&!Array.isArray(b))
  const q=(sql,...args)=>db.prepare(sql).bind(...args)
  const one=(...args)=>q(...args).first()
  const all=async(...args)=>(await q(...args).all()).results
  const audit=(actor,action,type,target)=>q("INSERT INTO audit_logs(id,organization_id,actor_user_id,action,target_type,target_id) VALUES(?,?,?,?,?,?)",uuid(),org,actor,action,type,target)
  const guard=()=>q("INSERT INTO assertions(n) VALUES(changes())")
  async function atomic(...list){
    try{await db.batch([...list,q("DELETE FROM assertions")])}
    catch(e){if(/CHECK constraint|UNIQUE constraint/i.test(e.message))throw new Fault(409);throw e}
  }
  const account=email=>one("SELECT * FROM users WHERE organization_id=? AND email=?",org,email)
  async function limit(key,max,until=now+900000){
    const row=await one("INSERT INTO throttle VALUES(?,?,1) ON CONFLICT(bucket) DO UPDATE SET hits=CASE WHEN until_ms<=? THEN 1 ELSE hits+1 END,until_ms=CASE WHEN until_ms<=? THEN excluded.until_ms ELSE until_ms END RETURNING hits",await hash(key),until,now,now)
    check(row.hits<=max,429)
    if(crypto.getRandomValues(new Uint8Array(1))[0]<4)await q("DELETE FROM throttle WHERE bucket IN(SELECT bucket FROM throttle WHERE until_ms<? LIMIT 100)",now).run()
  }
  if(path==="/auth/config"){
    return {googleClientId:googleAudience(env)}
  }
  const publicPaths=["/auth/signup","/admin/bootstrap","/auth/reset","/auth/login","/admin/login"]
  const root=env.ADMIN_EMAIL?.toLowerCase()
  if(publicPaths.includes(path)){
    await limit("ip:"+(req.headers.get("cf-connecting-ip")||"local"),60)
    const email=address(b.email)
    await limit(path+":"+email,10)
    const u=await account(email)
    if(path.endsWith("/login")){
      const actual=await derive(b.proof,u?.password_salt||random())
      check(equal(actual,u?.password_hash)&&u.status==="ACTIVE"&&u.verified_at&&
        (u.role==="ADMIN")===(path==="/admin/login"),401)
      return issue(u)
    }
    const purpose=path==="/admin/bootstrap"?"bootstrap":path==="/auth/reset"?"reset":"signup"
    check(root&&(purpose!=="bootstrap"||env.BOOTSTRAP_SECRET?.length>=32),503)
    const admin=purpose==="bootstrap"
    const name=purpose==="reset"?null:text(b.name,100,2).trim()
    if(purpose!=="reset")check(name.length>=2)
    credential(b.proof)
    const google=await verifiedGoogle(b.googleToken,email,env,now)
    if(purpose!=="reset")check((email===root)===admin,403)
    if(purpose==="reset")check(u?.verified_at&&u.status==="ACTIVE"&&!u.must_change&&(!u.google_subject||u.google_subject===google.subject),401)
    else check(!u,409)
    const consumed=q("INSERT INTO google_verifications(token_hash,expires) VALUES(?,?)",google.hash,google.expires)
    const cleanup=q("DELETE FROM google_verifications WHERE expires<=?",now)
    const salt=random(),digest=await derive(b.proof,salt)
    if(purpose==="reset"){
      await updatePassword(u,digest,salt,"reset",google.subject,[consumed,cleanup])
      return {ok:true}
    }
    const invited=!admin&&await one("SELECT id FROM invitations WHERE organization_id=? AND email=? AND status='PENDING' AND expires_at>? LIMIT 1",org,email,new Date().toISOString())
    const uid=uuid()
    await atomic(consumed,cleanup,q("INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,role,status,verified_at,must_change,google_subject) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
      uid,org,email,name,digest,salt,admin?"ADMIN":"EMPLOYEE",admin||invited?"ACTIVE":"PENDING",now,admin?1:0,google.subject),
      q("UPDATE invitations SET status='USED' WHERE organization_id=? AND email=? AND status='PENDING'",org,email),audit(uid,purpose,"user",uid))
    return {ok:true,pending:!admin&&!invited}
  }
  async function updatePassword(u,digest,salt,action,subject=null,first=[]){
    await atomic(...first,q("UPDATE users SET password_hash=?,password_salt=?,google_subject=coalesce(google_subject,?),must_change=0,generation=generation+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND generation=? AND status='ACTIVE'",digest,salt,subject,u.id,org,u.generation),guard(),
      q("UPDATE sessions SET revoked_at=CURRENT_TIMESTAMP WHERE user_id=? AND revoked_at IS NULL",u.id),audit(u.id,action,"user",u.id))
  }
  async function issue(u,previous){
    const token=random(),refresh=random(),sid=uuid()
    const list=previous?[q("UPDATE sessions SET revoked_at=CURRENT_TIMESTAMP WHERE id=? AND revoked_at IS NULL",previous),guard()]:[]
    await atomic(...list,q("INSERT INTO sessions(id,user_id,token_hash,expires_at,refresh_hash,refresh_until,generation) SELECT ?,id,?,?,?,?,generation FROM users WHERE id=? AND status='ACTIVE' AND generation=?",
      sid,await hash(token),new Date(now+600000).toISOString(),await hash(refresh),now+7*86400000,u.id,u.generation),guard(),audit(u.id,previous?"refresh":"login","session",sid))
    return {token,refresh,email:u.email,admin:u.role==="ADMIN",change:!!u.must_change}
  }
  const rotating=path==="/auth/refresh"
  if(rotating)await limit("refresh:"+(req.headers.get("cf-connecting-ip")||"local"),150)
  const key=rotating?b.refresh:req.headers.get("Authorization")?.match(/^Bearer ([a-f0-9]{64})$/)?.[1]
  check(typeof key==="string"&&key.length===64,401)
  const u=await one("SELECT u.*,s.id sid FROM sessions s JOIN users u ON u.id=s.user_id WHERE u.organization_id=? AND u.status='ACTIVE' AND u.verified_at IS NOT NULL AND s.revoked_at IS NULL AND s.generation=u.generation AND "+
      (rotating?"s.refresh_hash=? AND s.refresh_until>?":"s.token_hash=? AND s.expires_at>?"),org,await hash(key),rotating?now:new Date(now).toISOString())
  check(u,401)
  if(rotating)return issue(u,u.sid)
  if(path==="/auth/logout"){
    await atomic(q("UPDATE sessions SET revoked_at=CURRENT_TIMESTAMP WHERE id=?",u.sid),audit(u.id,"logout","session",u.sid))
    return {ok:true}
  }
  if(path==="/auth/change"){
    await limit("change:"+u.id,8)
    check(equal(await derive(b.current,u.password_salt),u.password_hash)&&!equal(b.current,b.proof),400)
    const salt=random()
    await updatePassword(u,await derive(b.proof,salt),salt,"change-password")
    return {ok:true}
  }
  if(path==="/me")return {email:u.email,admin:u.role==="ADMIN",change:!!u.must_change}
  check(!u.must_change,403)
  const admin=u.role==="ADMIN"
  if(path.startsWith("/admin/"))check(admin,403)
  if(path.startsWith("/owner/"))check(admin&&u.email===root,403)
  const offset=number(b.offset??0,0,1000000)
  if(path==="/admin/overview"){
    if(offset===0)await audit(u.id,"review-employees","organization",org).run()
    return {employees:await all("SELECT u.email,u.role,u.status,u.display_name,u.created_at,count(r.uuid) records,coalesce(sum(r.kind='Customer'),0) customers,coalesce(sum(r.kind='Sale'),0) sales,(SELECT max(updated) FROM records WHERE org=u.organization_id AND owner=u.id) last_sync FROM users u LEFT JOIN records r ON r.org=u.organization_id AND r.owner=u.id AND r.deleted=0 WHERE u.organization_id=? AND u.role='EMPLOYEE' GROUP BY u.id ORDER BY u.id LIMIT 100 OFFSET ?",org,offset)}
  }
  if(path==="/admin/records"){
    const employee=await account(address(b.employee))
    check(employee?.role==="EMPLOYEE"&&employee.verified_at,403)
    const kind=b.kind??""
    check(["","Settings",...kinds].includes(kind))
    const search=text(b.search??"",120,0).toLowerCase()
    const from=b.from??"",to=b.to??""
    for(const date of [from,to])check(typeof date==="string"&&(date===""||/^\d{4}-\d\d-\d\d$/.test(date)&&Number.isFinite(Date.parse(date))&&new Date(date).toISOString().slice(0,10)===date))
    check(!from||!to||from<=to)
    const rows=await all(`SELECT payload FROM records WHERE org=? AND owner=? AND deleted=0
      AND (?='' OR kind=?)
      AND (?='' OR instr(lower(coalesce(json_extract(payload,'$.name'),'')||' '||coalesce(json_extract(payload,'$.phone'),'')||' '||
        coalesce(json_extract(payload,'$.address'),'')||' '||coalesce(json_extract(payload,'$.ref'),'')||' '||local_id),?)>0)
      AND (?='' OR json_extract(payload,'$.date')>=?) AND (?='' OR json_extract(payload,'$.date')<=?)
      ORDER BY local_id DESC LIMIT 51 OFFSET ?`,org,employee.id,kind,kind,search,search,from,from,to,to,offset)
    await audit(u.id,"review-records","employee",employee.id).run()
    return {rows:rows.slice(0,50).map(r=>reviewRecord(r.payload)),more:rows.length>50}
  }
  if(path==="/owner/status"){
    const target=await account(address(b.email))
    check(target?.role==="EMPLOYEE"&&target.verified_at&&["ACTIVE","DISABLED"].includes(b.status))
    await atomic(q("UPDATE users SET status=?,generation=generation+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND role='EMPLOYEE'",b.status,target.id,org),guard(),
      q("UPDATE sessions SET revoked_at=CURRENT_TIMESTAMP WHERE user_id=? AND revoked_at IS NULL",target.id),audit(u.id,b.status,"user",target.id))
    return {ok:true}
  }
  if(path==="/export"){
    check(address(b.owner)===u.email&&["sheets","drive"].includes(b.format),403)
    await audit(u.id,"export-"+b.format,"user",u.id).run()
    return {ok:true}
  }
  check(["/sync/push","/sync/pull","/customers"].includes(path),404)
  check(address(b.owner)===u.email,403)
  const owner=u
  const scope=[org,owner.id]
  const rev=(await one("SELECT revision FROM cursors WHERE org=? AND owner=?",...scope))?.revision||0
  if(path==="/sync/pull"||path==="/customers"){
    const rows=await all("SELECT r.uuid,r.local_id,r.version,r.deleted,r.payload,r.updated,c.email creator,a.email actor FROM records r JOIN users c ON c.id=r.created_by JOIN users a ON a.id=r.updated_by WHERE r.org=? AND r.owner=? "+(path==="/customers"?"AND r.kind='Customer' AND r.deleted=0 ":"")+"ORDER BY r.local_id LIMIT 50 OFFSET ?",...scope,offset)
    return {revision:rev,rows}
  }
  check(path==="/sync/push",404)
  const op=id(b.op),record=id(b.uuid),local=number(b.local,0),base=number(b.version),cursor=number(b.cursor)
  const fingerprint=await hash(JSON.stringify([record,local,base,cursor,b.data]))
  const seen=await one("SELECT revision,fingerprint FROM operations WHERE org=? AND owner=? AND op=?",...scope,op)
  if(seen){check(seen.fingerprint===fingerprint,409);return {revision:seen.revision}}
  check(rev===cursor,409)
  const prev=await one("SELECT * FROM records WHERE org=? AND owner=? AND uuid=?",...scope,record)
  check((prev?.version||0)===base&&(!prev||(!prev.deleted&&prev.local_id===local)),409)
  const deleted=b.data===null
  check(!deleted||prev)
  const row=deleted?JSON.parse(prev.payload):b.data
  if(local===0){
    check(!deleted && row?.kind==="Settings" && Object.keys(row).length===3)
    text(row.currency,8)
    number(row.days,0,3650)
  }else validate(row,local)
  check(!prev||prev.kind===row.kind)
  const linked=await all("SELECT payload FROM records WHERE org=? AND owner=? AND deleted=0 AND local_id!=? AND (local_id IN(?,?,?,?) OR json_extract(payload,'$.party')=? OR json_extract(payload,'$.bill')=? OR json_extract(payload,'$.vendor')=? OR json_extract(payload,'$.stock')=? OR json_extract(payload,'$.bill')=? OR json_extract(payload,'$.stock')=?)",...scope,local,...["party","bill","vendor","stock"].map(k=>String(row[k]||0)),...Array(4).fill(String(local)),row.bill||"0",row.stock||"0")
  if(local!==0)validateLinks(row,deleted,linked.map(r=>JSON.parse(r.payload)))
  const payload=JSON.stringify(row)
  const status=deleted?"delete":base?"update":"create"
  await atomic(q("INSERT INTO cursors(org,owner,revision) SELECT ?,?,? WHERE EXISTS(SELECT 1 FROM users WHERE id=? AND status='ACTIVE' AND generation=?) ON CONFLICT(org,owner) DO UPDATE SET revision=excluded.revision WHERE revision=?",...scope,rev+1,u.id,u.generation,rev),guard(),
    q("INSERT INTO records VALUES(?,?,?,?,?,?,?,?,?,?,?,?) ON CONFLICT(org,owner,uuid) DO UPDATE SET version=excluded.version,deleted=excluded.deleted,payload=excluded.payload,updated=excluded.updated,updated_by=excluded.updated_by WHERE records.version=?",...scope,record,local,row.kind,payload,base+1,deleted?1:0,u.id,u.id,now,now,base),guard(),
    q("INSERT INTO operations VALUES(?,?,?,?,?)",...scope,op,fingerprint,rev+1),audit(u.id,status,row.kind,record))
  return {revision:rev+1}
}
function validate(r,local){
  check(r&&Object.keys(r).every(k=>recordKeys.includes(k)&&typeof r[k]==="string"))
  check(r.id===String(local)&&["Customer","Vendor","Stock","Sale","Expense","Payment","Receipt","Settings"].includes(r.kind))
  for(const k of ["party","bill","vendor","stock","created","updated","qty","cost","price","paid"]){
    if(["party","bill","vendor","stock"].includes(k)&&r[k]===undefined)continue
    check(/^(0|[1-9]\d{0,15})$/.test(r[k]))
    number(+r[k],k==="qty"?1:0,k==="qty"?100000:["price","paid","cost"].includes(k)?999999999999:undefined)
  }
  for(const k of ["date","start","expiry"]){
    if(k!=="date"&&r[k]==="")continue
    check(/^\d{4}-\d\d-\d\d$/.test(r[k])&&Number.isFinite(Date.parse(r[k]))&&new Date(r[k]).toISOString().slice(0,10)===r[k])
  }
  check(!r.expiry||(r.expiry>=r.start&&r.expiry>=r.date))
  text(r.method,80)
  text(r.name,160,0)
  if(!["Payment","Receipt"].includes(r.kind))check(r.name.trim())
  for(const [k,n] of Object.entries({phone:60,notes:3000,ref:150,address:500}))text(r[k],n,0)
  if(r.kind!=="Sale")check(!r.vendor&&!r.stock)
  if(!["Stock","Sale"].includes(r.kind))check(!r.party)
  check(!!r.bill===["Payment","Receipt"].includes(r.kind))
  if(["Payment","Receipt","Expense"].includes(r.kind))check(+r.price>0)
}
function validateLinks(r,deleted,others){
  const find=key=>others.find(t=>t.id===key)
  const children=others.filter(t=>[t.bill,t.vendor,t.stock,t.party].includes(r.id))
  if(deleted){check(!children.length,409);return}
  const total=x=>x.kind==="Stock"?x.qty*x.cost:+x.price
  const paid=x=>others.filter(y=>y.bill===x.id).reduce((n,y)=>n+Number(y.price),Number(x.paid))
  if(r.vendor)check(find(r.vendor)?.kind==="Vendor")
  if(r.kind==="Sale"){
    check(find(r.party)?.kind==="Customer")
    if(r.stock){
      const s=find(r.stock)
      check(s?.kind==="Stock"&&s.date<=r.date&&(!s.expiry||r.date<=s.expiry))
      check(others.filter(t=>t.stock===r.stock).length<+s.qty,409)
    }
  }
  if(r.kind==="Stock"){
    check(r.party?find(r.party)?.kind==="Vendor":+r.paid===total(r))
    check(children.filter(t=>t.stock===r.id).length<=+r.qty)
    check(children.every(t=>t.date>=r.date&&(!t.stock||!r.expiry||t.date<=r.expiry)))
  }
  if(["Sale","Stock"].includes(r.kind))check(total(r)<=999999999999&&paid(r)<=total(r)&&children.every(t=>t.date>=r.date))
  if(r.bill){
    const parent=find(r.bill)
    check(parent?.kind===(r.kind==="Receipt"?"Sale":"Stock")&&parent.party&&r.date>=parent.date)
    check(paid(parent)+Number(r.price)<=total(parent),409)
    check(!others.some(t=>t.bill===r.bill&&t.price===r.price&&t.date===r.date&&t.method===r.method&&t.ref===r.ref),409)
  }
}
export default {async fetch(req,env){
  let status=200,data
  try{data=await route(req,env)}
  catch(e){
    status=e instanceof Fault?e.status:/quota|limit exceeded/i.test(e.message)?429:503
    data={error:status===409?"Conflict":status===429?"Retry later":"Request unavailable"}
  }
  return Response.json(data,{status,headers:{"cache-control":"no-store","x-content-type-options":"nosniff"}})
}}
