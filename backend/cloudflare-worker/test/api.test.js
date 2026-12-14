import {readFileSync} from "node:fs"
import test from 'node:test'
import assert from 'node:assert/strict'
import api from '../src/index.js'
import {DB,sqlite} from './database.js'
if(process.env.D1_TEST){
  const {Miniflare}=await import('miniflare')
  const mf=new Miniflare({modules:true,script:readFileSync('src/index.js','utf8'),compatibilityDate:'2025-12-01',d1Databases:['DB']})
  test.after(async()=>await mf.dispose())
  const db=await mf.getD1Database('DB')
  const statements=sqlite.prepare("SELECT sql FROM sqlite_master WHERE sql IS NOT NULL AND name NOT LIKE 'sqlite_%' ORDER BY rowid").all()
  await db.batch(statements.map(({sql})=>db.prepare(sql)))
  await db.prepare("INSERT INTO organizations(id,name) VALUES('bmp-main','Test')").run()
  DB.prepare=db.prepare.bind(db)
  DB.batch=db.batch.bind(db)
}
const email='owner@gmail.com',a='a@gmail.com',b='b@gmail.com'
const proof=()=>crypto.randomUUID().replaceAll('-','')+crypto.randomUUID().replaceAll('-','')
const old=proof(),newProof=proof()
const env={DB,ADMIN_EMAIL:email,BOOTSTRAP_SECRET:proof()}
const setupCode=proof().slice(0,32)
const setupDigest=Buffer.from(await crypto.subtle.digest("SHA-256",new TextEncoder().encode("bmp-admin-setup:v1:"+email+":"+setupCode))).toString("hex")
await DB.prepare("INSERT INTO challenges VALUES(?,'bootstrap',?,?)").bind(email,setupDigest,Date.now()+3600000).run()
async function call(path,data,token,expected=200){
  const body=JSON.stringify(data)
  const resp=await api.fetch(new Request('https://example.test'+path,{method:'POST',headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token,'cf-connecting-ip':crypto.randomUUID()},body}),env)
  assert.equal(resp.status,expected,path)
  return resp.json()
}
let admin,user,companyCode
async function signup(addr,code=companyCode,expected=200){
  return call('/auth/signup',{email:addr,accessCode:code,name:'User',proof:old},null,expected)
}
test('mailbox bootstrap, password gate, change and revocation',async()=>{
  await call('/admin/bootstrap',{email,proof:old,name:'Owner',accessCode:proof().slice(0,32)},null,401)
  await call('/admin/bootstrap',{email:a,proof:old,name:'Employee',accessCode:setupCode},null,403)
  assert.equal((await DB.prepare('select count(*) n from users').bind().first()).n,0)
  await call('/admin/bootstrap',{email,proof:old,name:'Owner',accessCode:setupCode})
  await call('/admin/bootstrap',{email,proof:old,name:'Owner',accessCode:setupCode},null,401)
  await call('/auth/reset',{email,proof:newProof},null,401)
  const s=await call('/admin/login',{email,proof:old})
  assert.equal(s.change,true)
  assert.equal((await call('/me',{},s.token)).change,true)
  await call('/admin/overview',{},s.token,403)
  await call('/auth/change',{current:old,proof:newProof},s.token)
  await call('/me',{},s.token,401)
  await call('/auth/refresh',{refresh:s.refresh},null,401)
  const fresh=await call('/admin/login',{email,proof:newProof})
  admin=await call('/auth/refresh',{refresh:fresh.refresh})
  await call('/auth/refresh',{refresh:fresh.refresh},null,401)
  assert.equal(admin.change,false)
  assert.ok(!JSON.stringify(await DB.prepare('select * from users').bind().all()).includes(old))
})
test('automatic private enrollment and employee isolation',async()=>{
  await signup(a,proof().slice(0,32),401)
  companyCode=(await call('/owner/enrollment',{},admin.token)).code
  assert.match(companyCode,/^[0-9a-f]{32}$/)
  await signup(email,companyCode,403)
  await signup(a)
  await call('/auth/login',{email:a,proof:old})
  const previousCode=companyCode
  companyCode=(await call('/owner/enrollment',{},admin.token)).code
  await signup(b,previousCode,401)
  await signup(b)
  await call('/auth/login',{email:b,proof:old})
  user=await call('/auth/login',{email:a,proof:old})
  await call('/owner/enrollment',{},user.token,403)
  await call('/admin/overview',{},user.token,403)
  await call('/sync/pull',{owner:b},user.token,403)
  await call('/sync/push',{owner:b},user.token,403)
  assert.equal((await call('/admin/overview',{},admin.token)).employees.length,2)
})
test('idempotent record writes, validation, conflict and audit',async()=>{
  const data={id:'1',kind:'Customer',name:'Customer',phone:'',date:'2026-12-14',qty:'1',cost:'0',price:'0',paid:'0',start:'',expiry:'',method:'Cash',ref:'',notes:'',created:'1',updated:'1',address:''}
  const change={owner:a,data,uuid:crypto.randomUUID(),op:crypto.randomUUID(),local:1,cursor:0,version:0}
  await call('/sync/push',{...change,data:{...data,secret:'not-allowed'}},user.token,400)
  const push=(c,n=200)=>call('/sync/push',c,user.token,n)
  await push(change)
  await push(change)
  await push({...change,op:crypto.randomUUID()},409)
  const update={...change,version:1,cursor:1,op:crypto.randomUUID(),data:{...data,name:'Changed'}}
  await call('/sync/push',update,admin.token,403)
  await call('/sync/push',{...update,data:null},admin.token,403)
  await call('/export',{owner:a,format:'sheets'},admin.token,403)
  await push(update)
  assert.equal((await call('/customers',{owner:a},user.token)).rows.length,1)
  const sale={...change,uuid:crypto.randomUUID(),op:crypto.randomUUID(),local:2,cursor:2,data:{...data,id:'2',kind:'Sale',party:'1',price:'500'}}
  await push(sale)
  await push({...change,cursor:3,version:2,op:crypto.randomUUID(),data:null},409)
  const pay={...sale,uuid:crypto.randomUUID(),op:crypto.randomUUID(),local:3,cursor:3,data:{...data,id:'3',kind:'Receipt',bill:'2',price:'400'}}
  await push(pay)
  await push({...pay,local:4,cursor:4,uuid:crypto.randomUUID(),op:crypto.randomUUID(),data:{...pay.data,id:'4',price:'101'}},409)
  await call('/sync/pull',{owner:a},admin.token,403)
  await call('/admin/records',{employee:a},user.token,403)
  const review=await call('/admin/records',{employee:a,kind:'Customer',search:'changed',from:'2026-12-14'},admin.token)
  assert.equal(review.rows.length,1)
  assert.equal(review.rows[0].name,'Changed')
  assert.equal(review.rows[0].sale_count,1)
  const saleReview=await call('/admin/records',{employee:a,kind:'Sale',search:'changed'},admin.token)
  assert.equal(saleReview.rows.length,1)
  assert.equal(saleReview.rows[0].customer_name,'Changed')
  assert.deepEqual((await call('/admin/records',{employee:a,to:'2026-12-13'},admin.token)).rows,[])
  assert.ok((await call('/admin/overview',{},admin.token)).employees.find(r=>r.email===a).last_sync>0)
  const audit=await DB.prepare("select target_type from audit_logs where action='review-records'").bind().all()
  assert.equal(audit.results.length,3)
  assert.ok(audit.results.every(r=>r.target_type==='employee'))
  await assert.rejects(async()=>DB.prepare('delete from audit_logs').bind().run())
  await call('/owner/status',{email:b,status:'DISABLED'},user.token,403)
})
test('password change, disable, logout and rate limits',async()=>{
  const staff=await call('/auth/login',{email:b,proof:old})
  await call('/auth/change',{current:old,proof:newProof},staff.token)
  await call('/me',{},staff.token,401)
  await call('/auth/login',{email:b,proof:newProof})
  await call('/owner/status',{email:a,status:'DISABLED'},admin.token)
  await call('/me',{},user.token,401)
  await call('/auth/logout',{},admin.token)
  await call('/me',{},admin.token,401)
  for(let i=0;i<11;i++)await call('/auth/login',{email:'test@gmail.com',proof:old},null,i===10?429:401)
})
