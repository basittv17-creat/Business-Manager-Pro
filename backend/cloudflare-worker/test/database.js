import {DatabaseSync} from 'node:sqlite'
import {readFileSync} from 'node:fs'


export const sqlite=new DatabaseSync(':memory:')
for(const file of ['0001_initial','0002_security','0003_google_verification','0004_sync_status'])sqlite.exec(readFileSync('migrations/'+file+'.sql','utf8'))
export const DB={
  prepare(sql){return {bind(...args){
    const st=sqlite.prepare(sql)
    return {run:()=>({meta:st.run(...args)}),first:()=>st.get(...args),all:()=>({results:st.all(...args)})}
  }}},
  batch(statements){
    sqlite.exec('BEGIN')
    try{statements.forEach(s=>s.run());sqlite.exec('COMMIT')}
    catch(e){sqlite.exec('ROLLBACK');throw e}
  }
}
