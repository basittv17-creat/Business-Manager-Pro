import {createInterface} from 'node:readline'
import {DB} from './database.js'
import api from '../src/index.js'
let mail
const env={DB,ADMIN_EMAIL:"owner@example.test",BOOTSTRAP_SECRET:crypto.randomUUID(),
  SENDER:"sender@example.test",EMAIL:{send:({text})=>{mail=text.split("\n").at(-1)}}}
for await(const line of createInterface({input:process.stdin})){
  const {path,data,token}=JSON.parse(line)
  const body=JSON.stringify(data)
  mail=undefined
  const request=new Request('https://example.test'+path,{method:'POST',body,
    headers:{'Content-Type':'application/json','Content-Length':String(Buffer.byteLength(body)),Authorization:'Bearer '+token}})
  const result=await api.fetch(request,env)
  process.stdout.write(JSON.stringify({status:result.status,data:await result.json(),mail})+'\n')
}
