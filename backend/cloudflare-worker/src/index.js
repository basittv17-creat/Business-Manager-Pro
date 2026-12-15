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
const validAccount=u=>u&&u.status==="ACTIVE"&&(u.verified_at||(u.role==="EMPLOYEE"&&["private-enrollment","open-registration"].includes(u.auth_provider))||(u.role==="ADMIN"&&u.auth_provider==="owner-provisioned"))
const recordKeys="id kind name phone date party stock bill qty cost price paid start expiry method ref notes vendor created updated address purchaseTime".split(" ")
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
  const root=env.ADMIN_EMAIL?.toLowerCase()
  if(path==="/auth/config"){
    const owner=root?await account(root):null
    return {method:"private-password",registration:"open",configured:!!root,adminExists:owner?.role==="ADMIN"}
  }
  const publicPaths=["/auth/signup","/auth/login","/admin/login","/admin/bootstrap"]
  if(publicPaths.includes(path)){
    await limit("ip:"+(req.headers.get("cf-connecting-ip")||"local"),60)
    const email=address(b.email)
    await limit(path+":"+email,10)
    const u=await account(email)
    if(path==="/admin/bootstrap"){
      check(root&&email===root,403)
      check(!(await one("SELECT id FROM users WHERE organization_id=? AND role='ADMIN'",org))&&!u,409)
      const code=text(b.bootstrapCode,64,64)
      check(/^[a-f0-9]{64}$/.test(code),400)
      const challengeHash=await hash(code)
      const challenge=await one("SELECT proof,expires FROM challenges WHERE email=? AND purpose='admin-bootstrap'",email)
      check(challenge&&challenge.expires>now&&equal(challenge.proof,challengeHash),401)
      check(typeof env.BOOTSTRAP_SECRET==="string"&&env.BOOTSTRAP_SECRET.length===64&&equal(code,env.BOOTSTRAP_SECRET),401)
      const name=text(b.name??"Owner",100,2).trim()
      credential(b.proof)
      const salt=random(),digest=await derive(b.proof,salt),uid=uuid()
      await atomic(
        q("INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status,verified_at,must_change) SELECT ?,?,?,?, ?,?,'owner-provisioned','ADMIN','ACTIVE',NULL,1 WHERE NOT EXISTS(SELECT 1 FROM users WHERE organization_id=? AND role='ADMIN') AND NOT EXISTS(SELECT 1 FROM users WHERE organization_id=? AND email=?)",uid,org,email,name,digest,salt,org,org,email),guard(),
        q("DELETE FROM challenges WHERE email=? AND purpose='admin-bootstrap' AND proof=? AND expires>?",email,challengeHash,now),guard(),
        audit(uid,"bootstrap","user",uid))
      return issue(await account(email))
    }
    if(path.endsWith("/login")){
      const actual=await derive(b.proof,u?.password_salt||random())
      const adminLogin=path==="/admin/login"
      check(validAccount(u)&&equal(actual,u.password_hash)&&(u.role==="ADMIN")===adminLogin&&(!adminLogin||email===root),401)
      return issue(u)
    }
    check(root,503)
    // The reserved owner email can never be claimed through public registration.
    check(email!==root,403)
    const name=text(b.name,100,2).trim()
    check(name.length>=2)
    credential(b.proof)
    if(u){
      check(u.role==="EMPLOYEE"&&u.status==="PENDING"&&equal(await derive(b.proof,u.password_salt),u.password_hash),409)
      await atomic(q("UPDATE users SET status='ACTIVE',auth_provider='open-registration',updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='PENDING'",u.id),guard(),audit(u.id,"signup","user",u.id))
      return {ok:true}
    }
    await limit("new-accounts-daily",100,(Math.floor(now/86400000)+1)*86400000)
    const salt=random(),digest=await derive(b.proof,salt),uid=uuid()
    await atomic(q("INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status,verified_at,must_change) VALUES(?,?,?,?,?,?,'open-registration','EMPLOYEE','ACTIVE',NULL,0)",uid,org,email,name,digest,salt),
      audit(uid,"signup","user",uid))
    return {ok:true}
  }
  async function updatePassword(u,digest,salt,action){
    await atomic(q("UPDATE users SET password_hash=?,password_salt=?,must_change=0,generation=generation+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND generation=? AND status='ACTIVE'",digest,salt,u.id,org,u.generation),guard(),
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
  const u=await one("SELECT u.*,s.id sid FROM sessions s JOIN users u ON u.id=s.user_id WHERE u.organization_id=? AND u.status='ACTIVE' AND (u.verified_at IS NOT NULL OR (u.role='EMPLOYEE' AND u.auth_provider IN ('private-enrollment','open-registration')) OR (u.role='ADMIN' AND u.auth_provider='owner-provisioned')) AND s.revoked_at IS NULL AND s.generation=u.generation AND "+
      (rotating?"s.refresh_hash=? AND s.refresh_until>?":"s.token_hash=? AND s.expires_at>?"),org,await hash(key),rotating?now:new Date(now).toISOString())
  check(u&&(u.role!=="ADMIN"||u.email===root),401)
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
    // Business day and login/work activity use Pakistan local time (UTC+05:00).
    const today=new Date(now+5*60*60*1000).toISOString().slice(0,10)
    const employees=await all(`SELECT u.email,u.role,u.status,u.display_name,u.created_at,
      count(r.uuid) records,coalesce(sum(r.kind='Customer'),0) customers,coalesce(sum(r.kind='Sale'),0) sales,
      (SELECT max(updated) FROM records WHERE org=u.organization_id AND owner=u.id) last_sync,
      coalesce((SELECT sum(s.pending_count) FROM sync_status s WHERE s.org=u.organization_id AND s.owner=u.id),0) pending_changes,
      coalesce((SELECT max(s.updated_at) FROM sync_status s WHERE s.org=u.organization_id AND s.owner=u.id),0) sync_status_at,
      CASE WHEN NOT EXISTS(SELECT 1 FROM sync_status s WHERE s.org=u.organization_id AND s.owner=u.id) THEN 'UNKNOWN'
        WHEN EXISTS(SELECT 1 FROM sync_status s WHERE s.org=u.organization_id AND s.owner=u.id AND s.pending_count>0) THEN 'PENDING'
        ELSE 'SYNCED' END sync_state,
      (SELECT count(*) FROM audit_logs a WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action='login' AND date(a.created_at,'+5 hours')=?) today_login_count,
      coalesce((SELECT CAST(strftime('%s',max(a.created_at))*1000 AS INTEGER) FROM audit_logs a
        WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id AND a.action='login'
        AND date(a.created_at,'+5 hours')=?),0) today_login_at,
      (SELECT count(*) FROM audit_logs a WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action IN ('create','update','delete') AND date(a.created_at,'+5 hours')=?) today_record_changes,
      (SELECT count(*) FROM audit_logs a WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action='create' AND date(a.created_at,'+5 hours')=?) today_created,
      (SELECT count(*) FROM audit_logs a WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action='update' AND date(a.created_at,'+5 hours')=?) today_updated,
      (SELECT count(*) FROM audit_logs a WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action='delete' AND date(a.created_at,'+5 hours')=?) today_deleted,
      coalesce((SELECT CAST(strftime('%s',max(a.created_at))*1000 AS INTEGER) FROM audit_logs a
        WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id
        AND a.action IN ('create','update','delete') AND date(a.created_at,'+5 hours')=?),0) today_activity_at,
      (SELECT count(*) FROM records s WHERE s.org=u.organization_id AND s.owner=u.id AND s.kind='Sale'
        AND s.deleted=0 AND json_extract(s.payload,'$.date')=?) today_sales_count,
      coalesce((SELECT sum(CAST(json_extract(s.payload,'$.price') AS INTEGER)) FROM records s
        WHERE s.org=u.organization_id AND s.owner=u.id AND s.kind='Sale' AND s.deleted=0
        AND json_extract(s.payload,'$.date')=?),0) today_sales_total,
      (SELECT count(*) FROM sessions s WHERE s.user_id=u.id AND s.revoked_at IS NULL
        AND s.refresh_until>? AND s.generation=u.generation) active_sessions
      FROM users u LEFT JOIN records r ON r.org=u.organization_id AND r.owner=u.id AND r.deleted=0
      WHERE u.organization_id=? AND u.role='EMPLOYEE'
      GROUP BY u.id ORDER BY u.id LIMIT 100 OFFSET ?`,
      today,today,today,today,today,today,today,today,today,now,org,offset)
    const summary=await one(`SELECT count(*) total_employees,
      coalesce(sum(CASE WHEN u.status='ACTIVE' THEN 1 ELSE 0 END),0) active_employees,
      coalesce(sum(CASE WHEN EXISTS(SELECT 1 FROM audit_logs a WHERE a.organization_id=u.organization_id
        AND a.actor_user_id=u.id AND a.action='login' AND date(a.created_at,'+5 hours')=?) THEN 1 ELSE 0 END),0) logged_in_today,
      coalesce(sum(CASE WHEN EXISTS(SELECT 1 FROM audit_logs a WHERE a.organization_id=u.organization_id
        AND a.actor_user_id=u.id AND a.action IN ('create','update','delete')
        AND date(a.created_at,'+5 hours')=?) THEN 1 ELSE 0 END),0) worked_today,
      coalesce(sum(CASE WHEN u.status='ACTIVE' AND NOT EXISTS(SELECT 1 FROM audit_logs a
        WHERE a.organization_id=u.organization_id AND a.actor_user_id=u.id AND a.action='login'
        AND date(a.created_at,'+5 hours')=?) THEN 1 ELSE 0 END),0) not_logged_in_today,
      coalesce((SELECT sum(s.pending_count) FROM sync_status s JOIN users x ON x.id=s.owner
        WHERE x.organization_id=? AND x.role='EMPLOYEE'),0) pending_sync
      FROM users u WHERE u.organization_id=? AND u.role='EMPLOYEE'`,
      today,today,today,org,org)
    return {employees,summary,today}
  }
  if(path==="/admin/records"){
    const employee=await account(address(b.employee))
    check(employee?.role==="EMPLOYEE"&&(employee.verified_at||["private-enrollment","open-registration"].includes(employee.auth_provider)),403)
    const kind=b.kind??""
    check(["","Settings",...kinds].includes(kind))
    const search=text(b.search??"",120,0).toLowerCase()
    const from=b.from??"",to=b.to??""
    for(const date of [from,to])check(typeof date==="string"&&(date===""||/^\d{4}-\d\d-\d\d$/.test(date)&&Number.isFinite(Date.parse(date))&&new Date(date).toISOString().slice(0,10)===date))
    check(!from||!to||from<=to)
    const rows=await all(`SELECT r.payload,c.payload customer,
      CASE WHEN r.kind='Customer' THEN (SELECT count(*) FROM records s WHERE s.org=r.org AND s.owner=r.owner AND s.kind='Sale' AND s.deleted=0 AND json_extract(s.payload,'$.party')=CAST(r.local_id AS TEXT)) ELSE NULL END sale_count
      FROM records r LEFT JOIN records c ON c.org=r.org AND c.owner=r.owner AND c.kind='Customer' AND c.deleted=0 AND r.kind='Sale' AND c.local_id=CAST(json_extract(r.payload,'$.party') AS INTEGER)
      WHERE r.org=? AND r.owner=? AND r.deleted=0 AND (?='' OR r.kind=?)
      AND (?='' OR instr(lower(coalesce(json_extract(r.payload,'$.name'),'')||' '||coalesce(json_extract(r.payload,'$.phone'),'')||' '||
        coalesce(json_extract(r.payload,'$.address'),'')||' '||coalesce(json_extract(r.payload,'$.ref'),'')||' '||r.local_id||' '||
        coalesce(json_extract(c.payload,'$.name'),'')||' '||coalesce(json_extract(c.payload,'$.phone'),'')||' '||coalesce(json_extract(c.payload,'$.address'),'')),?)>0)
      AND (?='' OR json_extract(r.payload,'$.date')>=?) AND (?='' OR json_extract(r.payload,'$.date')<=?)
      ORDER BY r.local_id DESC LIMIT 51 OFFSET ?`,org,employee.id,kind,kind,search,search,from,from,to,to,offset)
    await audit(u.id,"review-records","employee",employee.id).run()
    return {rows:rows.slice(0,50).map(r=>{
      const record=reviewRecord(r.payload)
      if(r.customer){const c=reviewRecord(r.customer);record.customer_name=c.name;record.customer_phone=c.phone;record.customer_address=c.address}
      if(r.sale_count!=null)record.sale_count=r.sale_count
      return record
    }),more:rows.length>50}
  }
  if(path==="/owner/status"){
    const target=await account(address(b.email))
    check(target?.role==="EMPLOYEE"&&(target.verified_at||["private-enrollment","open-registration"].includes(target.auth_provider))&&["ACTIVE","DISABLED"].includes(b.status))
    await atomic(q("UPDATE users SET status=?,generation=generation+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND organization_id=? AND role='EMPLOYEE'",b.status,target.id,org),guard(),
      q("UPDATE sessions SET revoked_at=CURRENT_TIMESTAMP WHERE user_id=? AND revoked_at IS NULL",target.id),audit(u.id,b.status,"user",target.id))
    return {ok:true}
  }
  if(path==="/export"){
    check(address(b.owner)===u.email&&["sheets","drive"].includes(b.format),403)
    await audit(u.id,"export-"+b.format,"user",u.id).run()
    return {ok:true}
  }
  check(["/sync/push","/sync/pull","/customers","/sync/status"].includes(path),404)
  check(address(b.owner)===u.email,403)
  const owner=u
  const scope=[org,owner.id]
  if(path==="/sync/status"){
    const device=id(b.device),pending=number(b.pendingCount,0,1000000)
    const localRevision=number(b.localRevision,0),state=text(b.state,8)
    check(["PENDING","SYNCED"].includes(state)&&(pending>0)===(state==="PENDING"))
    await q("INSERT INTO sync_status(org,owner,device,pending_count,local_revision,state,updated_at) VALUES(?,?,?,?,?,?,?) ON CONFLICT(org,owner,device) DO UPDATE SET pending_count=excluded.pending_count,local_revision=excluded.local_revision,state=excluded.state,updated_at=excluded.updated_at",
      org,owner.id,device,pending,localRevision,state,now).run()
    return {ok:true}
  }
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
  if(r.purchaseTime!==undefined && r.purchaseTime!=="")check(r.kind==="Sale" && /^([01]\d|2[0-3]):[0-5]\d$/.test(r.purchaseTime))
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
      check(others.filter(t=>t.stock===r.stock).reduce((n,t)=>n+Number(t.qty??1),+r.qty)<=+s.qty,409)
    }
  }
  if(r.kind==="Stock"){
    check(r.party?find(r.party)?.kind==="Vendor":+r.paid===total(r))
    check(children.filter(t=>t.stock===r.id).reduce((n,t)=>n+Number(t.qty??1),0)<=+r.qty)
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
