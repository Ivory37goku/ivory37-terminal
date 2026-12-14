const $=id=>document.getElementById(id),py=document.body.className==='py',key=py?'ivory.python':'ivory.bash';
const editor=$('code'),output=$('result'),list=$('list'),files=new Map(JSON.parse(localStorage.getItem(key)||'[]'))
let worker,history=[],pos=0;
function refresh(selected=''){
 list.replaceChildren(new Option('Archivos guardados ('+files.size+')',''))
 for(const name of files.keys())list.add(new Option(name,name))
 list.value=selected
 $('remove').disabled=!selected
}
function persist(name){
 try{localStorage.setItem(key,JSON.stringify([...files]));refresh(name)}catch{alert('No hay espacio disponible.')}
}
refresh()
list.onchange=()=>{if(files.has(list.value))editor.value=files.get(list.value);$('remove').disabled=!list.value}
$('save').onclick=()=>{const name=prompt('Nombre del archivo',list.value||(py?'script.py':'script.sh'))?.trim();if(name&&(!files.has(name)||confirm('¿Reemplazar '+name+'?'))){files.set(name,editor.value);persist(name)}}
$('remove').onclick=()=>{if(list.value&&confirm('¿Eliminar '+list.value+'?')){files.delete(list.value);persist('')}}
$('open').onclick=()=>$('file').click()
$('file').onchange=async e=>{const f=e.target.files[0];if(!f)return;if(f.size>1000000)return alert('Elige un archivo de menos de 1 MB.');editor.value=await f.text();refresh();e.target.value=''}
function state(text,ready=false){$('status').textContent=text;$('run').disabled=!ready}
function write(t){output.textContent=(output.textContent+t).slice(-100000);output.scrollTop=output.scrollHeight}
function start(){
 worker?.terminate();state('Cargando…')
 worker=new Worker('engine.js',py?{}:{type:'module'})
 worker.onerror=()=>state('Error de inicio')
 worker.onmessage=({data})=>{if(data.text)write(data.text);if(data.ready)state('Listo',true);if(data.error)state('Error de inicio')}
}
$('run').onclick=()=>{
 const code=editor.value;if(!code.trim())return
 if(py)output.textContent='';else{write('$ '+code+'\n');history.push(code);pos=history.length;editor.value='';editor.focus()}
 state('Ejecutando…');worker.postMessage(code)
}
editor.onkeydown=e=>{
 if(e.key==='Enter'&&(e.ctrlKey||e.metaKey||!py&&!e.shiftKey)){e.preventDefault();$('run').click()}
 if(!py&&history.length&&['ArrowUp','ArrowDown'].includes(e.key)){e.preventDefault();pos=Math.min(history.length,Math.max(0,pos+(e.key==='ArrowUp'?-1:1)));editor.value=history[pos]||''}
}
$('reset').onclick=()=>{output.textContent='';start()}
$('clear').onclick=()=>output.textContent=''
start()
if(location.protocol==='https:'&&location.hostname!=='appassets.androidplatform.net'&&'serviceWorker' in navigator)navigator.serviceWorker.register('./sw.js').catch(()=>{})
