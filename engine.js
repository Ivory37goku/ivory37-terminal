import {initBashkit,Bash} from './index.js'
await initBashkit()
const bash=new Bash()
self.onmessage=e=>{
 try{const result=bash.executeSync(e.data);postMessage({text:result.stdout+result.stderr,ready:true});result.free?.()}
 catch(error){postMessage({text:String(error)+'\n',ready:true})}
}
postMessage({ready:true})
