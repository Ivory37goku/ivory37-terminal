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
