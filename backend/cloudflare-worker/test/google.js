import {Buffer} from 'node:buffer'
const algorithm={name:'RSASSA-PKCS1-v1_5',modulusLength:2048,publicExponent:new Uint8Array([1,0,1]),hash:'SHA-256'}
const key=await crypto.subtle.generateKey(algorithm,true,['sign','verify'])
const jwk={...await crypto.subtle.exportKey('jwk',key.publicKey),kid:'test-key',use:'sig',alg:'RS256'}
export const googleClient='private-test-client.apps.googleusercontent.com'
const encode=value=>Buffer.from(JSON.stringify(value)).toString('base64url')
export async function googleToken(email,overrides={}){
  const now=Math.floor(Date.now()/1000)
  const body=encode({alg:'RS256',kid:jwk.kid})+'.'+encode({
    aud:googleClient,iss:'https://accounts.google.com',iat:now,exp:now+600,
    email,email_verified:true,sub:email,jti:crypto.randomUUID(),...overrides
  })
  const signature=await crypto.subtle.sign(algorithm,key.privateKey,new TextEncoder().encode(body))
  return body+'.'+Buffer.from(signature).toString('base64url')
}
const fetchOther=globalThis.fetch
globalThis.fetch=(url,options)=>url==='https://www.googleapis.com/oauth2/v3/certs'
  ?Promise.resolve(Response.json({keys:[jwk]},{headers:{'Cache-Control':'max-age=60'}}))
  :fetchOther(url,options)
