const {initializeTestEnvironment,assertFails,assertSucceeds}=require('@firebase/rules-unit-testing')
const {doc,setDoc,getDoc,getDocs,collection,writeBatch,serverTimestamp}=require('firebase/firestore')
async function run(){
 const env=await initializeTestEnvironment({projectId:'demo-business',firestore:{rules:require('fs').readFileSync('firestore.rules','utf8')}})
 try {
  const employee='a@example.test', other='b@example.test', admin='owner@example.test'
  const db=email=>env.authenticatedContext(email.split('@')[0],{email,email_verified:true,firebase:{sign_in_provider:'google.com'}}).firestore()
  await env.withSecurityRulesDisabled(async ctx=>{
    const f=ctx.firestore()
    for(const email of [employee,other,admin]) await setDoc(doc(f,'members',email),{email,active:true,role:email==admin?'ADMIN':'EMPLOYEE'})
    await setDoc(doc(f,'ledgers',other),{owner:other})
  })
  const user=db(employee),manager=db(admin)
  await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(),'members',employee)))
  await assertSucceeds(getDoc(doc(user,'members',employee)))
  await assertFails(getDocs(collection(user,'members')))
  await assertFails(getDoc(doc(user,'ledgers',other)))
  await assertFails(setDoc(doc(user,'members',employee),{role:'ADMIN'},{merge:true}))
  await assertFails(setDoc(doc(user,'ledgers',other),{owner:employee}))
  await assertSucceeds(getDoc(doc(manager,'ledgers',other)))
  await assertSucceeds(getDocs(collection(manager,'members')))
  function commit(client,actor,target,event,version){
    const batch=writeBatch(client)
    batch.set(doc(client,'audit',event),{actor,target,kind:'ledger',action:'sync',at:serverTimestamp()})
    batch.set(doc(client,'ledgers',target),{owner:target,actor,event,version,customers:0,sales:0,data:'{}'})
    return batch.commit()
  }
  await assertSucceeds(commit(user,employee,employee,'initial',1))
  await assertFails(commit(user,employee,employee,'stale',1))
  await assertFails(commit(user,employee,other,'foreign',1))
  await assertSucceeds(commit(manager,admin,employee,'amend',2))
  await assertFails(commit(user,employee,employee,'initial',3))
  await assertFails(getDocs(collection(user,'audit')))
  await env.withSecurityRulesDisabled(ctx=>setDoc(doc(ctx.firestore(),'members',employee),{active:false},{merge:true}))
  await assertFails(getDoc(doc(user,'ledgers',employee)))
  console.log("Role isolation and revocation passed")
 } finally {await env.cleanup()}
}
run().catch(e=>{console.error(e);process.exitCode=1})
