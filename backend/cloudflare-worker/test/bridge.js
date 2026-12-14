import {createInterface} from 'node:readline'
import {DB} from './database.js'
import api from '../src/index.js'
const env={DB,ADMIN_EMAIL:"owner@gmail.com",BOOTSTRAP_SECRET:crypto.randomUUID()}
const code="11111111111111111111111111111111"
const digest=Buffer.from(await crypto.subtle.digest("SHA-256",new TextEncoder().encode("bmp-admin-setup:v1:"+env.ADMIN_EMAIL+":"+code))).toString("hex")
await DB.prepare("INSERT INTO challenges VALUES(?,'bootstrap',?,?)").bind(env.ADMIN_EMAIL,digest,Date.now()+3600000).run()
for await(const line of createInterface({input:process.stdin})){
  const {path,data,token}=JSON.parse(line)
  const body=JSON.stringify(data)
  const request=new Request('https://example.test'+path,{method:'POST',body,
    headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token}})
  const result=await api.fetch(request,env)
  process.stdout.write(JSON.stringify({status:result.status,data:await result.json()})+'\n')
}
