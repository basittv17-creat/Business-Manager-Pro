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
const email='owner@example.test',a='a@example.test',b='b@example.test'
const proof=()=>crypto.randomUUID().replaceAll('-','')+crypto.randomUUID().replaceAll('-','')
const old=proof(),newProof=proof(),messages=new Map()
const env={DB,ADMIN_EMAIL:email,BOOTSTRAP_SECRET:proof(),SENDER:'sender@example.test',EMAIL:{send:({to,text})=>messages.set(to,text.split('\n').at(-1))}}
async function call(path,data,token,expected=200){
  const body=JSON.stringify(data)
  const resp=await api.fetch(new Request('https://example.test'+path,{method:'POST',headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token,'cf-connecting-ip':crypto.randomUUID()},body}),env)
  assert.equal(resp.status,expected,path)
  return resp.json()
}
async function signup(addr,purpose='signup'){
  await call('/auth/code',{email:addr,purpose})
  const payload={email:addr,code:messages.get(addr),name:'User',proof:old}
  const path=purpose==='bootstrap'?'/admin/bootstrap':'/auth/signup'
  await call(path,payload)
  await call(path,payload,null,401)
}
let admin,user
test('verified bootstrap, password gate, change and revocation',async()=>{
  await call('/admin/bootstrap',{email,proof:old,name:'Owner',code:proof().slice(0,24)},null,401)
  assert.equal((await DB.prepare('select count(*) n from users').bind().first()).n,0)
  await call('/auth/code',{email:a,purpose:'bootstrap'})
  assert.equal(messages.has(a),false)
  await signup(email,'bootstrap')
  messages.delete(email)
  await call('/auth/code',{email,purpose:'bootstrap'})
  await call('/auth/code',{email,purpose:'reset'})
  assert.equal(messages.has(email),false)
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
test('pending, invite, approval and employee isolation',async()=>{
  await signup(a)
  await call('/auth/login',{email:a,proof:old},null,401)
  await call('/admin/status',{email:a,status:'ACTIVE'},admin.token)
  await call('/admin/invite',{email:b},admin.token)
  await signup(b)
  await call('/auth/login',{email:b,proof:old})
  user=await call('/auth/login',{email:a,proof:old})
  await call('/admin/overview',{},user.token,403)
  await call('/sync/pull',{owner:b},user.token,403)
  await call('/sync/push',{owner:b},user.token,403)
  assert.equal((await call('/admin/overview',{},admin.token)).employees.length,3)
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
  await call('/sync/push',update,admin.token)
  assert.equal((await call('/customers',{owner:a},user.token)).rows.length,1)
  const sale={...change,uuid:crypto.randomUUID(),op:crypto.randomUUID(),local:2,cursor:2,data:{...data,id:'2',kind:'Sale',party:'1',price:'500'}}
  await push(sale)
  await push({...change,cursor:3,version:2,op:crypto.randomUUID(),data:null},409)
  const pay={...sale,uuid:crypto.randomUUID(),op:crypto.randomUUID(),local:3,cursor:3,data:{...data,id:'3',kind:'Receipt',bill:'2',price:'400'}}
  await push(pay)
  await push({...pay,local:4,cursor:4,uuid:crypto.randomUUID(),op:crypto.randomUUID(),data:{...pay.data,id:'4',price:'101'}},409)
  assert.equal((await call('/sync/pull',{owner:a},admin.token)).revision,4)
  await assert.rejects(async()=>DB.prepare('delete from audit_logs').bind().run())
  assert.ok((await call('/admin/audit',{},admin.token)).events.length>0)
})
test('reset, disable, logout and rate limits',async()=>{
  await call('/auth/code',{email:b,purpose:'reset'})
  await call('/auth/reset',{email:b,code:messages.get(b),proof:newProof})
  await call('/auth/login',{email:b,proof:newProof})
  await call('/admin/status',{email:a,status:'DISABLED'},admin.token)
  await call('/me',{},user.token,401)
  await call('/auth/logout',{},admin.token)
  await call('/me',{},admin.token,401)
  for(let i=0;i<5;i++)await call('/auth/code',{email:'test@example.test',purpose:'signup'},null,i===4?429:200)
})
test('undelivered verification code cannot be redeemed',async()=>{
  const recipient='undelivered@example.test'
  const send=env.EMAIL.send
  let attemptedCode
  env.EMAIL.send=({text})=>{
    attemptedCode=text.split('\n').at(-1)
    throw Error('Delivery unavailable')
  }
  try{
    await call('/auth/code',{email:recipient,purpose:'signup'})
    assert.equal(attemptedCode.length,24)
    await call('/auth/signup',{email:recipient,code:attemptedCode,name:'User',proof:old},null,401)
  }finally{
    env.EMAIL.send=send
  }
})
test('Gmail delivery sends a private verification message with the configured OAuth client',async t=>{
  const {EMAIL,SENDER}=env
  const realFetch=globalThis.fetch
  const credentials={GMAIL_CLIENT_ID:'test-client',GMAIL_CLIENT_SECRET:'test-secret',GMAIL_REFRESH_TOKEN:'test-refresh'}
  const recipient='gmail-test@example.test'
  let receivedCode
  let tokenRequests=0
  t.mock.method(globalThis,'fetch',async (url,options)=>{
    if(url==='https://oauth2.googleapis.com/token'){
      tokenRequests++
      assert.equal(options.body.get('grant_type'),'refresh_token')
      assert.equal(options.body.get('client_id'),credentials.GMAIL_CLIENT_ID)
      assert.equal(options.body.get('client_secret'),credentials.GMAIL_CLIENT_SECRET)
      assert.equal(options.body.get('refresh_token'),credentials.GMAIL_REFRESH_TOKEN)
      return Response.json({access_token:'test-access'})
    }
    if(url==='https://gmail.googleapis.com/gmail/v1/users/me/messages/send'){
      assert.equal(options.headers.Authorization,'Bearer test-access')
      assert.equal(options.redirect,'error')
      const raw=JSON.parse(options.body).raw
      const [headers,message]=Buffer.from(raw,'base64url').toString('utf8').split('\r\n\r\n')
      assert.ok(headers.includes('From: '+env.SENDER+'\r\nTo: '+recipient+'\r\n'))
      receivedCode=Buffer.from(message,'base64').toString('utf8').split('\n').at(-1)
      return Response.json({id:'test-message'})
    }
    return realFetch(url,options)
  })
  try{
    delete env.EMAIL
    Object.assign(env,credentials,{SENDER:'sender@example.test'})
    await call('/auth/code',{email:recipient,purpose:'signup'})
    assert.equal(tokenRequests,1)
    assert.match(receivedCode,/^[a-f0-9]{24}$/)
    await call('/auth/signup',{email:recipient,code:receivedCode,name:'Example',proof:old})
  }finally{
    Object.assign(env,{EMAIL,SENDER})
    Object.keys(credentials).forEach(k=>delete env[k])
  }
})
