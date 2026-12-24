const kit=[
 ['Python · mostrar versiones','python -VV && python -Im pip --version'],
 ['Guardar inventario sin modificar el entorno','python -Im pip freeze'],
 ['Python · usar caché local de ruedas del proyecto','python -Im pip install --no-index --find-links ./wheels -r requirements.txt'],
 ['Python · preparar ruedas para otra instalación compatible','python -Im pip wheel -r requirements.txt --wheel-dir ./wheels'],
 ['Iniciar Jupyter Lab solo en este móvil','python -m jupyterlab --ip=127.0.0.1 --no-browser --allow-root'],
 ['Iniciar Python interactivo avanzado','python -m IPython'],
 ['Ver los diez directorios más grandes de esta carpeta','du -h --max-depth=1 . | sort -hr | head'],
 ['Comprobar el estado de Ubuntu','dpkg --audit'],
 ['Revisar reparación de dependencias de Ubuntu','apt --simulate --fix-broken install'],
 ['Terminar configuración pendiente de Ubuntu','dpkg --configure -a'],
 ['Comprobar repositorios Ubuntu','apt update'],
 ['Probar resolución de PyPI','getent hosts pypi.org'],
 ['Comprobar acceso HTTPS a PyPI','curl --head --max-time 10 https://pypi.org/simple/'],
 ['Iniciar sesión recuperable con tmux','tmux new-session -A -s ivory'],
 ['Ver los procesos con htop','htop'],
 ['Abrir SQLite en memoria','sqlite3 :memory:'],
 ['Comprobar formatos de FFmpeg','ffmpeg -hide_banner -formats'],
 ['Ver el estado del proyecto Git','git status --short --branch'],
 ['Buscar diferencias en Git','git diff --stat'],
 ['Ver archivos ZIP y tamaños','find . -maxdepth 2 -type f -iname "*.zip" -ls'],
 ['Probar el servidor PHP en el móvil','php -S 127.0.0.1:8080'],
 ['Revisar versiones de Java y Node','java -version; node --version; npm --version']
]
function toolbox(){
 view.innerHTML='<h1>Laboratorio</h1>'+dim('Utilidades locales. Los textos se descartan al salir de esta pantalla.')+
 '<h2>Texto y datos</h2><textarea rows="5" spellcheck="false" id="source" placeholder="Pega código, texto o JSON"></textarea>'+
 '<select id="format"><option value="pretty">JSON legible</option><option value="compact">JSON compacto</option><option value="lines">Finales Windows → Linux</option><option value="quotes">Corregir comillas tipográficas</option><option value="hidden">Ver caracteres invisibles</option><option value="unique">Quitar líneas repetidas</option><option value="sort">Ordenar líneas</option><option value="path">Cambiar barras de rutas</option><option value="stats">Contar líneas, palabras y bytes</option><option value="compare">Comparar por número de línea</option></select>'+
 '<textarea id="other" rows="4" hidden placeholder="Segundo texto"></textarea>'+row(button('convert','Previsualizar','go'),button('copyText','Copiar resultado'))+'<pre id="converted">El original no se modifica.</pre>'+
 '<h2>Herramientas de Ubuntu</h2>'+dim('Revisa el comando antes de confirmar. Algunas herramientas requieren instalación desde Paquetes.')+
 '<input id="toolQuery" placeholder="Buscar por herramienta"><section id="kits"></section>'
 $('format').onchange=()=>$('other').hidden=$('format').value!=='compare'
 const show=()=>{
  const q=$('toolQuery').value.toLowerCase()
  $('kits').innerHTML=kit.map(([title,cmd],i)=>(title+' '+cmd).toLowerCase().includes(q)?'<details><summary>'+esc(title)+'</summary><pre>'+esc(cmd)+'</pre>'+button('tool'+i,'Preparar en terminal','wide')+'</details>':'').join('')
 }
 $('toolQuery').oninput=show;show()
}
function convert(){
 const a=$('source').value,b=$('other').value,c=a.split(/\r?\n/),d=b.split(/\r?\n/)
 if(a.length+b.length>262144){failure('Usa hasta 256 Ki caracteres.');return}
 try{
 const result={
  pretty:()=>JSON.stringify(JSON.parse(a),null,2),compact:()=>JSON.stringify(JSON.parse(a)),
  lines:()=>a.replace(/\r\n?/g,'\n'),quotes:()=>a.replace(/[“”]/g,'"').replace(/[‘’]/g,"'"),
  hidden:()=>a.replace(/[\u200B-\u200F\u202A-\u202E\u2066-\u2069\uFEFF\u00A0]/g,k=>'[U+'+k.codePointAt(0).toString(16).toUpperCase()+']'),
  unique:()=>[...new Set(c)].join('\n'),sort:()=>c.sort((x,y)=>x.localeCompare(y)).join('\n'),
  path:()=>a.replace(/\\/g,'/'),stats:()=>c.length+' líneas · '+(a.match(/\S+/g)||[]).length+' palabras · '+new TextEncoder().encode(a).length+' bytes',
  compare:()=>Array.from({length:Math.max(c.length,d.length)},(_,i)=>c[i]===d[i]?'':(i+1)+' − '+(c[i]??'∅')+'\n'+(i+1)+' + '+(d[i]??'∅')).filter(Boolean).join('\n')||'Textos idénticos'
 }[$('format').value]()
 $('converted').textContent=result
 }catch(e){$('converted').textContent='No se pudo convertir. '+e.message}
}

'use strict'
const $=id=>document.getElementById(id),view=$('view')
const esc=v=>String(v??'').replace(/[&<>"']/g,x=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[x]))
const button=(a,title,c='')=>'<button data-a="'+a+'" class="'+c+'">'+title+'</button>'
const row=(...s)=>'<div class="row">'+s.join('')+'</div>'
const card=s=>'<div class="card">'+s+'</div>'
const dim=s=>'<small>'+esc(s)+'</small>'
const time=ms=>(ms/1000).toFixed(1)+' s'
let state,where='',files=[],limited=false,selected='',query='',loading=true,analysis=null,rev=-1,lastOutput='',timer,toastTimer,scope='',packages=[],storeType='pip',checked=new Set(),pending='',lastArgs='',lastScript=''
function failure(msg){
 $('notice').textContent=msg;$('notice').hidden=false;clearTimeout(toastTimer)
 toastTimer=setTimeout(()=>$('notice').hidden=true,5500)
 if($('check'))$('check').textContent=msg
}
function call(a,value=''){Ivory.command(a,selected,String(value))}
function readState(){state=JSON.parse(Ivory.state());document.body.classList.toggle('large',state.large)}
function renderList(list){
 return list.map(f=>'<button class="item" data-file="'+esc(f.name)+'"><i>py</i><div><strong>'+esc(f.name.split('/').pop())+'</strong>'+dim((f.name.includes('/')?f.name.slice(0,f.name.lastIndexOf('/')+1)+' · ':'')+Math.ceil(f.bytes/1024)+' KiB'+(f.requirements?' · requirements.txt':'')+(f.project?' · pyproject.toml':''))+'</div>'+(state.stars.includes(f.name)?'★':'›')+'</button>').join('')||dim(loading?'Buscando scripts…':'No hay coincidencias. Importa un archivo .py o ZIP.')
}
function sortFiles(){
 const score=f=>(f.name===state.last?8:0)+(state.stars.includes(f.name)?4:0)+(/(^|\/)(main|app|run|__main__)\.py$/i.test(f.name)?2:0)
 return files.slice().sort((a,b)=>score(b)-score(a)||b.time-a.time)
}
function filesDone(items,partial){
 loading=false;files=items;limited=partial
 if(where==='scripts')filter()
 if(where==='home')home()
}
function imported(name,zip){
 loading=true;Ivory.load()
 if(zip){scope=name+'/';query='';page('scripts')}else selectFile(name)
}
function filter(){
 const q=$('q').value.toLowerCase();query=$('q').value
 let items=sortFiles().filter(f=>f.name.startsWith(scope)&&f.name.toLowerCase().includes(q))
 if($('order').value==='alpha')items.sort((a,b)=>a.name.localeCompare(b.name))
 if($('order').value==='new')items.sort((a,b)=>b.time-a.time)
 if($('order').value==='stars')items=items.filter(f=>state.stars.includes(f.name))
 $('count').textContent=items.length+' scripts'+(limited?' · resultados parciales':'')
 $('list').innerHTML=renderList(items)
}
function home(){
 const live=JSON.parse(Ivory.output(-2))
 view.innerHTML='<div class="hero"><div class="tag">PYTHON  /  '+(state.python?'DISPONIBLE':'SIN PREPARAR')+'</div><h1>¿Qué quieres ejecutar?</h1><p class="dim">Elige un script o importa tu proyecto.</p>'+row(button('scripts','▷ Ejecutar','go'),button('import','＋ Importar'))+'</div>'+
 (live.running?button('results','● '+esc(live.title)+' · Ver salida','wide ok'):'')+
 '<div class="grid">'+button('files','<span>▤</span>Archivos y editor')+button('assistant','<span>✧</span>Asistente IA')+button('history','<span>◷</span>Historial')+button('settings','<span>⚙︎</span>Preferencias')+button('lab','<span>{ }</span>Laboratorio')+button('portable','<span>⇩</span>Copia portátil')+button('doctor','<span>✚</span>Diagnóstico')+'</div>'+
 '<h2>A mano</h2>'+renderList(sortFiles().slice(0,4))+card(dim(state.root)+'<p></p>'+dim('Espacio libre · '+state.free))
}
function expandLog(on){
 const log=$('log'),bottom=log.scrollHeight-log.scrollTop-log.clientHeight<35
 document.body.classList.toggle('expanded',on)
 $('expandLog').textContent=on?'↙ Volver':'⛶ Ampliar'
 if(bottom)log.scrollTop=log.scrollHeight
}
function page(key){
 document.body.classList.remove('expanded')
 clearInterval(timer);readState();where=key
 document.querySelectorAll('footer button').forEach(b=>b.classList.toggle('current',b.dataset.a===key))
 window.scrollTo(0,0)
 if(key==='home')home()
 if(key==='lab')toolbox()
 if(key==='scripts'){
  view.innerHTML='<h1>Mis scripts</h1>'+row(button('import','＋ Importar','go'),button('reload','Actualizar'))+'<h2>'+(scope?esc(scope):'Proyecto')+'</h2>'+
   (scope?button('all','Ver todo','wide'):'')+'<input id="q" placeholder="Buscar por nombre o carpeta" value="'+esc(query)+'"><select id="order"><option>Recomendados</option><option value="new">Modificados recientemente</option><option value="alpha">Nombre</option><option value="stars">Favoritos</option></select><p class="dim" id="count"></p><div id="list"></div>'
  $('order').onchange=$('q').oninput=filter;filter()
 }
 if(key==='results'){
  rev=-1;view.innerHTML='<h1>Salida</h1><section class="console"><div id="status"></div><pre id="log" tabindex="0"></pre><div class="logbar"><button id="expandLog">⛶ Ampliar</button><button id="fullStop" data-a="stop" hidden>Detener</button><span id="lineCount"></span><button id="wrapLog">Sin ajuste</button><button id="endLog">↓ Final</button></div></section><div id="controls"></div><div id="hint"></div>'+button('history','Ver historial','wide')+row(button('share','Compartir'),button('clipboard','Copiar salida'))
  $('expandLog').onclick=()=>expandLog(!document.body.classList.contains('expanded'))
  $('wrapLog').onclick=()=>{$('wrapLog').textContent=$('log').classList.toggle('nowrap')?'Ajustar':'Sin ajuste'}
  $('endLog').onclick=()=>{$('log').scrollTop=$('log').scrollHeight}
  poll();timer=setInterval(poll,750)
 }
 if(key==='settings'){
  view.innerHTML='<h1>Preferencias</h1>'+card(toggle('expert','Iniciar en terminal experta',state.expert)+toggle('large','Texto y botones grandes',state.large)+toggle('awake','Mantener pantalla encendida aquí',awake))+
   '<h2>Ayuda sin conexión</h2>'+Object.entries(tips).map(([k,v])=>'<details><summary>'+k+'</summary><p>'+v+'</p></details>').join('')+button('exit','Volver al lanzador','wide')
 }
 if(key==='history'){
  const history=state.history
  view.innerHTML='<h1>Historial local</h1>'+dim('Últimas 50 tareas del modo fácil. No se guarda la salida.')+
   (history.map((h,i)=>{
    const prior=history.slice(i+1).find(x=>x.title===h.title&&x.result==='Finalizado')
    const delta=prior&&h.result==='Finalizado'?' · '+((h.ms-prior.ms)/1000).toFixed(1)+' s respecto a la anterior':''
    return card('<b>'+esc(h.title)+'</b><p>'+esc(h.result)+' · '+time(h.ms)+'</p>'+dim(new Date(h.time).toLocaleString()+delta))
   }).join('')||card('Aún no has ejecutado ninguna tarea.'))
 }
 if(key==='doctor'){
  const env=JSON.parse(Ivory.environments?.()||'{}')
  const selector=env.options?card('<b>Entorno Python guardado</b><p></p><select aria-label="Entorno Python" id="venv">'+env.options.map(n=>'<option '+(n===env.active?'selected':'')+'>'+esc(n)+'</option>').join('')+'</select>'+button('venv','Usar este entorno','wide go')+dim('Se aplica a las siguientes ejecuciones y terminales nuevas. Tu sesión actual sigue igual.')):''
  view.innerHTML='<h1>Doctor Ivory37</h1>'+selector+card([['Ubuntu',state.ubuntu],['Intérprete Python',state.python],['Entorno de pip',state.pip]].map(([k,v])=>'<p class="'+(v?'ok':'warn')+'">'+(v?'✓  ':'○  ')+k+' · '+(v?'detectado':'revisar')+'</p>').join('')+dim('Almacenamiento libre · '+state.free)+(state.temp?dim('Batería · '+state.temp/10+' °C'):''))+
  button('diagnose','Comprobar conflictos con pip','wide go')+button('setup','Preparar o reparar herramientas','wide')+button('inventory','Ver módulos y versiones instalados','wide')+button('lab','Pruebas de red y reparación','wide')+button('settings','Guía de errores','wide')+'<div id="check"></div>'
 }
 if(key==='store'){
  checked.clear()
  view.innerHTML='<h1>Paquetes</h1>'+row(button('pip','Python',storeType==='pip'?'go':''),button('apt','Ubuntu',storeType==='apt'?'go':''))+
   '<p></p>'+dim(storeType==='pip'?'Instalación en el entorno de Ivory37. La disponibilidad depende de ARM64.':'Se prepara una orden para revisar en Ubuntu.')+
   '<p></p><input id="q" placeholder="Buscar en el catálogo">'+button('install','Selecciona paquetes','go wide')+'<div id="catalog"></div>'
  $('q').oninput=catalog;catalog()
 }
}
function toggle(k,t,b){return '<label><input type="checkbox" data-setting="'+k+'" '+(b?'checked':'')+'>'+t+'</label>'}
let awake=false
function catalog(){
 const q=$('q').value.toLowerCase()
 $('catalog').innerHTML=state[storeType+'List'].filter(n=>n.toLowerCase().includes(q)).map(n=>'<label class="card"><input type="checkbox" data-package="'+esc(n)+'" '+(checked.has(n)?'checked':'')+'>'+esc(n)+'</label>').join('')
}
function selectFile(name){
 readState();selected=name;where='detail';clearInterval(timer);window.scrollTo(0,0);analysis=null
 view.innerHTML=button('scripts','‹ Mis scripts','chip')+'<div class="hero"><h1>'+esc(name.split('/').pop())+'</h1>'+dim(name)+'<p></p>'+row(button('run','▷ Ejecutar','go'),button('edit','Editar'))+'</div>'+
 '<div class="grid">'+button('console','Con teclado')+button('star',state.stars.includes(name)?'★ Favorito':'☆ Favorito')+button('pin','Widget')+button('analyze','Analizar otra vez')+button('profile','Medir tiempos')+button('verify','Revisar pip')+'</div><h2>Argumentos</h2><textarea id="args" rows="2" placeholder="Opcional · uno por línea"></textarea>'+
 '<h2>Compatibilidad</h2><div class="card" id="check">Analizando sin ejecutar el archivo…</div>'+button('doctor','Abrir Doctor','wide')
 if(name===lastScript)$('args').value=lastArgs
 Ivory.analyze(name)
}
function analysisDone(name,data){
 if(!$('check'))return
 if(!name){
  if(where!=='doctor')return
  packages=data.packages||[]
  $('check').innerHTML=card('<b>'+esc(data.error||'Python '+data.version+' · '+packages.length+' paquetes')+'</b>'+dim(data.prefix||'')+'<input id="moduleFilter" placeholder="Buscar módulo o versión"><pre id="installed"></pre>')
  const update=()=>$('installed').textContent=packages.filter(p=>p.toLowerCase().includes($('moduleFilter').value.toLowerCase())).join('\n')||'Sin resultados'
  $('moduleFilter').oninput=update;update()
  $('check').scrollIntoView({block:'nearest'})
  return
 }
 if(name!==selected||where!=='detail')return
 analysis=data
 let s=data.error?'<p class="bad">'+esc(data.error)+'</p>': '<p class="ok">✓ Sintaxis válida · Python '+esc(data.version)+'</p>'
 if(data.line)s+=button('line','Revisar línea '+data.line,'wide')
 for(const [key,title] of [['standard','Biblioteca estándar'],['local','Locales'],['ok','Detectados'],['missing','Faltan'],['unknown','Revisar manualmente'],['warnings','Avisos']]){
  if(data[key]?.length)s+='<p><b>'+title+'</b><br>'+esc(data[key].join(' · '))+'</p>'
 }
 if(data.missing?.length)s+=button('fix','Instalar detectados','go wide')
 if(files.find(x=>x.name===name)?.requirements)s+=button('requirements','Revisar instalación de requirements.txt','wide')
 $('check').innerHTML=s+dim('Análisis de importaciones directas. No comprueba las llamadas dinámicas ni garantiza la ejecución.')
}
const tips={
 ModuleNotFoundError:'Falta un módulo. Analiza el script y comprueba el nombre del paquete y su entorno.',
 SyntaxError:'Revisa comillas, paréntesis y los dos puntos al final de las condiciones.',
 IndentationError:'Alinea los bloques y evita mezclar espacios y tabuladores.',
 PermissionError:'Comprueba el acceso de Android y la carpeta de trabajo.',
 FileNotFoundError:'Revisa la ruta y las mayúsculas del nombre. El programa empieza en su carpeta.',
 EOFError:'Este programa puede necesitar teclado. Ábrelo en la terminal.',
 ConnectionError:'Comprueba tu conexión, el servidor y los ajustes DNS.',
 TypeError:'Comprueba los tipos y el número de argumentos.',
 ValueError:'El tipo puede ser correcto, pero el valor no es válido.',
 KeyError:'La clave solicitada no existe en el diccionario.',
 IndexError:'El índice excede la longitud de la secuencia.',
 NameError:'Revisa el nombre y el orden de definición de la variable.',
 ZeroDivisionError:'Comprueba que el divisor no sea cero.'
}
function started(){setTimeout(()=>{page('results');expandLog(true)},180)}
function paintOutput(log,raw,running){
 const text=raw.replace(/\x1b\[[0-9;?]*[ -/]*[@-~]/g,'').replace(/\r\n/g,'\n').replace(/^[^\n\r]*\r/gm,'')
 const lines=text.split('\n')
 $('lineCount').textContent=(text?lines.length-Number(text.endsWith('\n')):0)+' lín.'
 if(!text){log.textContent=running?'Esperando salida…':'Sin salida';return}
 let html='',previous='',changes=0
 for(const line of lines){
  const tone=/^\s*(?:Traceback|[\w.]*Error\b|\[?ERROR\b|FATAL\b|Failed\b|Exception\b|✗)/i.test(line)?'failure':
    /^\s*(?:\[?WARN(?:ING)?\b|Aviso\b|[\w.]*Warning:|⚠)/i.test(line)?'warning':
    /^\s*(?:\[?OK\b|Success(?:fully)?\b|Completado\b|✓|✔)/i.test(line)?'success':
    /^\s*(?:\[?INFO\b|File "|[$>] |>>> |Collecting |Downloading )/i.test(line)?'info':''
  if(tone!==previous && changes<1500){
   if(previous)html+='</span>'
   if(tone)html+='<span class="'+tone+'">'
   previous=tone;changes++
  }
  html+=esc(line)+'\n'
 }
 log.innerHTML=html.slice(0,-1)+(previous?'</span>':'')
}
function poll(){
 if(document.hidden||where!=='results')return
 const r=JSON.parse(Ivory.output(rev))
 $('fullStop').hidden=!r.running
 if(r.revision!==undefined){
  rev=r.revision;lastOutput=r.output
  const log=$('log'),bottom=log.scrollHeight-log.scrollTop-log.clientHeight<35
  paintOutput(log,lastOutput,r.running)
  if(bottom)log.scrollTop=log.scrollHeight
 }
 const tone=r.running?'info':r.result==='Finalizado'?'success':r.result==='Detenido'?'warning':r.title?'failure':''
 $('status').innerHTML='<strong>'+esc(r.title||'Sin tareas')+'</strong><div class="meta"><b class="'+tone+'">'+esc(r.running?'● En ejecución':r.result||'En espera')+'</b><span>'+esc(time(r.duration))+'</span></div>'
 const same=lastScript&&r.title===lastScript.split('/').pop()
 const controls=r.running?button('stop','Detener','wide bad'):same?row(button('repeat','Repetir','go'),button('review','Revisar script')):''
 if($('controls').innerHTML!==controls)$('controls').innerHTML=controls
 if(!r.running){
  const k=Object.keys(tips).find(k=>lastOutput.includes(k+':'))
  const matches=[...lastOutput.matchAll(/File "([^"\n]+)", line (\d+)/g)]
  const hit=matches.reverse().find(m=>m[1]===state.root+'/'+lastScript)
  $('hint').innerHTML=(k?card('<b>'+k+'</b><p>'+tips[k]+'</p>'):'')+(same&&hit?button('trace','Abrir línea '+hit[2],'wide go'):'')
  if(same&&hit)$('hint').dataset.line=hit[2]
 }
}
document.onchange=e=>{
 const pkg=e.target.dataset.package,key=e.target.dataset.setting
 if(pkg){
  if(e.target.checked)checked.add(pkg);else checked.delete(pkg)
  document.querySelector('[data-a=install]').textContent=checked.size?'Instalar selección · '+checked.size:'Selecciona paquetes'
 }
 if(key){
  if(key==='awake'){awake=e.target.checked;call('awake',awake)}
  else{Ivory.set(key,String(e.target.checked));readState()}
 }
}
document.onclick=e=>{
 const b=e.target.closest('button');if(!b)return
 if(b.dataset.file)return selectFile(b.dataset.file)
 const a=b.dataset.a
 if(['home','results','scripts','history','settings','doctor','store','lab'].includes(a))page(a)
 else if(a==='convert')convert()
 else if(a==='copyText')call('copyText',$('converted').textContent)
 else if(/^tool[0-9]+$/.test(a))call('kit',a.slice(4))
 else if(a==='star'){
  const list=new Set(state.stars)
  if(list.has(selected))list.delete(selected);else list.add(selected)
  Ivory.set('stars',JSON.stringify([...list]));readState();b.textContent=list.has(selected)?'★ Favorito':'☆ Favorito'
 }else if(a==='reload'){loading=true;Ivory.load()}
 else if(a==='all'){scope='';query='';page('scripts')}
 else if(a==='run'||a==='repeat'||a==='profile'){
  if(a!=='repeat'){lastArgs=$('args').value;lastScript=selected}else selected=lastScript
  call(a==='profile'?'profile':'run',lastArgs)
 }else if(a==='review')selectFile(lastScript)
 else if(a==='edit'||a==='line')call('edit',a==='line'?analysis.line:0)
 else if(a==='fix')call('pip',JSON.stringify(analysis.missing))
 else if(a==='analyze')Ivory.analyze(selected)
 else if(a==='venv')call('venv',$('venv').value)
 else if(a==='inventory'){$('check').textContent='Consultando…';Ivory.analyze('')}
 else if(a==='pip'||a==='apt'){storeType=a;page('store')}
 else if(a==='install'){if(checked.size)call(storeType,JSON.stringify([...checked]))}
 else if(a)call(a)
}
function refreshEasy(){
 if(where==='doctor')page('doctor')
 else if(where==='home'||where==='scripts'){readState();Ivory.load()}
 else if(where==='results')poll()
}
function goBack(){if(document.body.classList.contains("expanded")){expandLog(false);return true}if(where==='home')return false;page(where==='detail'?'scripts':'home');return true}
page('home');Ivory.load()
