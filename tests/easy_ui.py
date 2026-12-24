from playwright.sync_api import sync_playwright
from pathlib import Path
import threading, http.server
from functools import partial
server=http.server.ThreadingHTTPServer(('127.0.0.1',0),partial(http.server.SimpleHTTPRequestHandler,directory='assets'))
threading.Thread(target=server.serve_forever,daemon=True).start()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 p=b.new_page()
 p.set_default_timeout(2500)
 errors=[]
 p.on('pageerror',lambda e: errors.append(e.stack))
 p.add_init_script('''window.S={stars:[],root:'/storage/emulated/0/scripts',python:true,ubuntu:true,pip:true,free:'20 GiB',history:[],aptList:['tmux','git'],pipList:['numpy','rich']}
 window.Ivory={environments(){return JSON.stringify({options:["/opt/ivory-python","/root/.venvs/demo"],active:"/root/.venvs/demo"})},state(){return JSON.stringify(S)},set(k,v){S[k]=JSON.parse(v)},command(...args){window.called=args},
 output(){return JSON.stringify({revision:2,output:'ModuleNotFoundError: example',title:'main.py',result:'Error',duration:350})},
 analyze(name){analysisDone(name,{version:'3.12',missing:['rich'],unknown:['custom'],standard:['sys']})},
 load(){filesDone([{name:"demo/main.py",bytes:945,time:1,requirements:true},{name:'<test>.py',bytes:22,time:2}],false)}}''')
 for w,h in [(360,760),(320,580),(720,380),(820,1024)]:
  p.set_viewport_size(dict(width=w,height=h))
  p.goto(f'http://127.0.0.1:{server.server_port}/easy.html')
  if w==360:p.screenshot(path='/tmp/easy-home.png')
  def click(name):p.locator('[data-a="'+name+'"]').first.click()
  def width():assert p.evaluate('document.documentElement.scrollWidth<=innerWidth')
  width()
  click('scripts');p.fill('#q','demo')
  assert p.locator('button.item').count()==1
  p.click('button.item');width()
  click('star');assert p.evaluate('S.stars[0]')=='demo/main.py'
  click('fix');assert p.evaluate('called[2]')=='["rich"]'
  p.fill('#args','dos palabras\n42');click('run');assert p.evaluate('called')==['run','demo/main.py','dos palabras\n42']
  click('store');p.check('[data-package="rich"]');click('install');assert p.evaluate('called[0]')=='pip'
  click('apt');p.check('[data-package="git"]');click('install');assert p.evaluate('called[0]')=='apt'
  click('results');assert 'Falta un módulo' in p.inner_text('#hint')
  assert p.inner_text('#log .failure')=='ModuleNotFoundError: example'
  p.evaluate("clearInterval(timer)")
  p.evaluate("x=>paintOutput(document.querySelector('#log'),x,false)",'INFO Cargando datos…\n✓ Listo\nWARNING: sin caché\n\x1b[31mModuleNotFoundError: <rich>\x1b[0m')
  assert p.locator('#log span').count()==4 and p.locator('#log img').count()==0
  width()
  if w==360:p.screenshot(path='/tmp/log-demo.png')
  p.click('#wrapLog');assert p.locator('#log.nowrap').count()==1
  p.click('#endLog');width()
  p.evaluate("started()")
  p.wait_for_selector('body.expanded #log')
  assert p.evaluate("document.querySelector('#log').clientHeight>innerHeight*.6")
  width()
  assert p.evaluate('goBack()')
  p.click('#expandLog');assert p.is_hidden('footer')
  p.click('#expandLog');assert p.is_visible('footer')
  click('doctor');width()
  assert p.input_value('#venv')=='/root/.venvs/demo'
  p.select_option('#venv','/opt/ivory-python');click('venv')
  assert p.evaluate('called[2]')=='/opt/ivory-python'
  p.evaluate("analysisDone('',{version:'3.12',prefix:'/root/.venvs/demo',packages:['numpy 1','rich 2']})")
  p.fill('#moduleFilter','RIC');assert p.inner_text('#installed')=='rich 2'
  click('term');assert p.evaluate('called[0]')=='term'
  click('lab');p.fill('#source','{"valor":1}');click('convert')
  assert '"valor": 1' in p.inner_text('#converted')
  p.select_option('#format','compare');p.fill('#other','diferente');click('convert')
  assert 'diferente' in p.inner_text('#converted')
  p.fill('#toolQuery','sqlite');assert p.locator('#kits details').count()==1
  click('home');click('settings');p.check('[data-setting="large"]');width()
  print(w,'OK')
 assert not errors,errors
server.shutdown()
