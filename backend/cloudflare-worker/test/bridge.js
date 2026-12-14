import {createInterface} from 'node:readline'
import {DB} from './database.js'
import api from '../src/index.js'
import {googleClient,googleToken} from './google.js'
const env={DB,ADMIN_EMAIL:"owner@gmail.com",BOOTSTRAP_SECRET:crypto.randomUUID(),GOOGLE_CLIENT_ID:googleClient}
for await(const line of createInterface({input:process.stdin})){
  const {path,data,token}=JSON.parse(line)
  if(data.googleToken==="test-fixture")data.googleToken=await googleToken(data.email)
  const body=JSON.stringify(data)
  const request=new Request('https://example.test'+path,{method:'POST',body,
    headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token}})
  const result=await api.fetch(request,env)
  process.stdout.write(JSON.stringify({status:result.status,data:await result.json()})+'\n')
}
