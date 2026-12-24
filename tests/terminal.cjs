const fs = require('node:fs')
const assert = require('node:assert/strict')
const vm = require('node:vm')
const html = fs.readFileSync('assets/index.html','utf8')
const source = html.slice(html.indexOf('function decodeBlock('),html.indexOf('function feed('))
for (const native of [true,false]) {
  const box = vm.createContext({atob})
  if (!native) vm.runInContext('Uint8Array.fromBase64=undefined',box)
  vm.runInContext(source,box)
  for(const size of [0,1,2,3,255,8192,24576,65536]){
    const input=Buffer.alloc(size)
    for(let i=0;i<size;i++)input[i]=i%256
    assert.deepEqual(Buffer.from(box.decodeBlock(input.toString('base64'))),input)
  }
}
console.log('Salida binaria de terminal verificada')

const commands=vm.createContext({})
vm.runInContext(html.slice(html.indexOf('function pythonCommand('),html.indexOf('function preview(')),commands)
const cmd=commands.pythonCommand
assert.equal(cmd('install','rich, requests Rich'),'python -Im pip install Rich requests')
assert.equal(cmd('upgrade','rich'),'python -Im pip install --upgrade rich')
assert.equal(cmd('uninstall','rich'),'python -Im pip uninstall rich')
assert.equal(cmd('outdated',''),'python -Im pip list --outdated')
assert.equal(cmd('run','mi código.py'),"python './mi código.py'")
assert.equal(cmd('find','datos.py'),"find . -maxdepth 1 -type f -iname '*datos*.py' -print | sort")
for(const bad of ['--user','a;id','$(id)','../a',"a'b",'']){
 assert.equal(cmd('install',bad),'')
}
for(const bad of ['../test.py',"a'b.py",'$(id).py','test.sh'])assert.equal(cmd('run',bad),'')
console.log('Comandos de Python y pip verificados')
assert.equal(cmd('activate','demo'),'source "$HOME/.venvs/demo"/bin/activate')
assert.equal(cmd('deactivate',''),'deactivate')
assert.equal(cmd('createEnv','../bad'),'')
assert.equal(cmd('pypi','data science'),'https://pypi.org/search/?q=data%20science')
assert.equal(cmd('pypi','$(id)'),'')
const remote=html.slice(html.indexOf('function remoteCommand('),html.indexOf("$('connectGo').onclick"))
vm.runInContext(remote,commands)
assert.equal(commands.remoteCommand('demo','example.org','22','ssh'),'ssh -p 22 demo@example.org')
assert.equal(commands.remoteCommand('demo','example.org','2222','sftp'),'sftp -P 2222 demo@example.org')
for(const host of ['foo;bar','-oProxyCommand','foo bar','$(echo test)'])assert.equal(commands.remoteCommand('demo',host,'22','ssh'),'')
assert.equal(commands.remoteCommand('demo','example.org','65536','ssh'),'')
