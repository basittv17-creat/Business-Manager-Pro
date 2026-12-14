import {createInterface} from 'node:readline'
import {DB} from './database.js'
import api from '../src/index.js'
const env={DB,ADMIN_EMAIL:"owner@gmail.com",BOOTSTRAP_SECRET:crypto.randomUUID()}
const fixturePassword="test-admin-fixture-password"
const enc=new TextEncoder()
const hash=async (password,salt,iterations)=>{
 const key=await crypto.subtle.importKey("raw",enc.encode(password),"PBKDF2",false,["deriveBits"])
 return Buffer.from(await crypto.subtle.deriveBits({name:"PBKDF2",salt:enc.encode(salt),iterations,hash:"SHA-256"},key,256)).toString("hex")
}
const salt=crypto.randomUUID(),proof=await hash(fixturePassword,"BusinessManagerPro/v1/"+env.ADMIN_EMAIL,600000)
await DB.prepare("INSERT INTO users(id,organization_id,email,display_name,password_hash,password_salt,auth_provider,role,status,must_change) VALUES(?,'bmp-main',?,'Owner',?,?,'owner-provisioned','ADMIN','ACTIVE',1)").bind(crypto.randomUUID(),env.ADMIN_EMAIL,await hash(proof,salt,12000),salt).run()
for await(const line of createInterface({input:process.stdin})){
  const {path,data,token}=JSON.parse(line)
  const body=JSON.stringify(data)
  const request=new Request('https://example.test'+path,{method:'POST',body,
    headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token}})
  const result=await api.fetch(request,env)
  process.stdout.write(JSON.stringify({status:result.status,data:await result.json()})+'\n')
}
