const fs=require('node:fs');
const path=require('node:path');
const out=path.join(__dirname,'ui');
fs.rmSync(out,{force:true,recursive:true});
fs.cpSync(path.join(__dirname,'..','portable'),out,{recursive:true});
fs.appendFileSync(path.join(out,'app.css'),'\n#install{display:none!important}\n');
