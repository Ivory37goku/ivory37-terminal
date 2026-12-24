import {basicSetup,EditorView} from 'codemirror'
import {python} from '@codemirror/lang-python'
import {javascript} from '@codemirror/lang-javascript'
import {html} from '@codemirror/lang-html'
import {css} from '@codemirror/lang-css'
import {json} from '@codemirror/lang-json'
import {markdown} from '@codemirror/lang-markdown'
import {keymap} from '@codemirror/view'
import {indentWithTab,undo,redo} from '@codemirror/commands'
import {indentUnit} from '@codemirror/language'
import {openSearchPanel} from '@codemirror/search'
import {startCompletion} from '@codemirror/autocomplete'
import {syntaxTree,foldAll,unfoldAll} from '@codemirror/language'
import {linter,openLintPanel} from '@codemirror/lint'
import {gotoLine} from '@codemirror/search'
import {toggleComment,copyLineDown,moveLineUp,moveLineDown,indentMore,indentLess} from '@codemirror/commands'
import {Compartment} from '@codemirror/state'
const appearance=new Compartment(),wrapping=new Compartment()
const night=EditorView.theme({
 '&':{backgroundColor:'#091523',color:'#e4eeff'},
 '.cm-gutters':{backgroundColor:'#101e33',color:'#87a2c6',border:'none'},
 '.cm-activeLine,.cm-activeLineGutter':{backgroundColor:'#1a304a'},
 '.cm-cursor':{borderLeftColor:'#71ffe2'}
},{dark:true})
const problems=linter(v=>{
 const list=[]
 syntaxTree(v.state).iterate({enter(n){
  if(n.type.isError && list.length<40)list.push({from:n.from,to:n.to,severity:'warning',message:'Revisa la sintaxis cerca de esta posición'})
 }})
 return list
},{delay:700})
const lang={py:python,js:javascript,mjs:javascript,html,css,json,md:markdown}
const data=JSON.parse(Studio.open())
const el=id=>document.getElementById(id)
el('name').textContent=data.name
let timer
const view=new EditorView({doc:data.text,parent:el('code'),extensions:[
 basicSetup,keymap.of([{key:'Mod-s',run:()=>{el('save').click();return true}},indentWithTab]),indentUnit.of('    '),
 appearance.of(data.dark?night:[]),wrapping.of(EditorView.lineWrapping),problems,
 (lang[data.name.split('.').pop().toLowerCase()]||(()=>[]))(),
 EditorView.updateListener.of(u=>{if(u.selectionSet||u.docChanged)position(u.state);if(u.docChanged){
  el('msg').textContent='Sin guardar'
  clearTimeout(timer);timer=setTimeout(()=>Studio.draft(view.state.doc.toString()),450)
 }})]})
const text=()=>view.state.doc.toString()
window.flush=()=>{clearTimeout(timer);Studio.draft(text())}
el('save').onclick=()=>{clearTimeout(timer);Studio.save(text(),false)}
el('run').hidden=!data.run
el('run').onclick=()=>{clearTimeout(timer);Studio.save(text(),true)}
el('search').onclick=()=>openSearchPanel(view)
el('complete').onclick=()=>{view.focus();startCompletion(view)}
el('undo').onclick=()=>undo(view)
el('redo').onclick=()=>redo(view)
el('recover').hidden=!data.recover
el('recover').onclick=()=>Studio.recover()
window.restore=t=>view.dispatch({changes:{from:0,to:view.state.doc.length,insert:t}})
window.statusText=t=>el('msg').textContent=t
function position(state){
 const pos=state.selection.main.head,line=state.doc.lineAt(pos)
 el('pos').textContent='L '+line.number+'/'+state.doc.lines+' · Col '+(pos-line.from+1)
}
function jump(n){
 const line=view.state.doc.line(Math.min(view.state.doc.lines,Math.max(1,n)))
 view.dispatch({selection:{anchor:line.from},effects:EditorView.scrollIntoView(line.from,{y:'center'})})
 view.focus()
}
if(data.line>0)jump(data.line)
position(view.state)
el('history').onclick=()=>Studio.history()
el('tools').onclick=()=>{
 el('more').hidden=!el('more').hidden
 if(el('more').hidden)return
 const outline=el('outline')
 outline.replaceChildren(new Option('Funciones y clases…',''))
 const re=/^\s*(?:(?:async\s+)?(?:def|class|function)\s+([\w$]+)|(?:#{1,6})\s+(.+))/gm
 for(const m of text().matchAll(re)){
  const line=view.state.doc.lineAt(m.index+m[0].length).number
  outline.add(new Option(line+' · '+(m[1]||m[2]).slice(0,55),line))
  if(outline.length>300)break
 }
}
el('outline').onchange=e=>{if(e.target.value){jump(+e.target.value);el('more').hidden=true}}
for(const [id,cmd] of Object.entries({fold:foldAll,unfold:unfoldAll,line:gotoLine,comment:toggleComment,dup:copyLineDown,up:moveLineUp,down:moveLineDown,indent:indentMore,outdent:indentLess,lint:openLintPanel})){
 el(id).onclick=()=>{el('more').hidden=true;view.focus();cmd(view)}
}
let dark=!!data.dark,wrap=true,size=data.size||14
function paint(){
 document.documentElement.style.setProperty('--size',size+'px')
 view.dispatch({effects:[appearance.reconfigure(dark?night:[]),wrapping.reconfigure(wrap?EditorView.lineWrapping:[])]})
 view.requestMeasure()
 Studio.preferences?.(dark,size)
}
el('dark').onclick=()=>{dark=!dark;paint()}
el('wrap').onclick=()=>{wrap=!wrap;paint()}
el('smaller').onclick=()=>{size=Math.max(10,size-1);paint()}
el('larger').onclick=()=>{size=Math.min(26,size+1);paint()}
el('trim').onclick=()=>{window.restore(text().replace(/[ \t]+$/gm,''));el('more').hidden=true}
paint()
