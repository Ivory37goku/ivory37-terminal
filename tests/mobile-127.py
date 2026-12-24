from playwright.sync_api import sync_playwright
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path='/usr/bin/chromium',args=['--no-sandbox'])
 p=b.new_page(viewport=dict(width=360,height=740))
 p.set_default_timeout(3500)
 errors=[]
 p.on('pageerror',lambda e: errors.append(str(e)))
 p.on('console',lambda msg:print(msg.text[:130]) if msg.type=='error' else None)
 p.add_init_script('''window.Studio={open:()=>JSON.stringify({name:"demo.py",text:"def hola():\\n    print(1)",run:true,recover:false}),save:t=>window.out=t,draft:t=>window.draft=t}
 window.Shell={easy(){window.nav=true},awake(){},bars(){},tick(){},size(){},begin(){},send(s){window.out=s},mirror(i){mirrorFeed(i,4,true,btoa('test'))},sample:()=>"[1,10,20,40]"}''')
 p.goto('http://127.0.0.1:8956/editor.html')
 p.locator('.cm-content').click()
 p.keyboard.press('Control+End');p.keyboard.press('Enter');p.keyboard.type('print(2)')
 p.wait_for_timeout(650);assert "print(2)" in p.evaluate("window.draft")
 p.click('#save')
 assert 'print(2)' in p.evaluate('out')
 p.click('#tools')
 assert 'hola' in p.inner_text('#outline')
 p.click('#dark');p.click('#larger');p.click('#dup')
 p.click('#search');p.wait_for_selector('.cm-search')
 p.goto('http://127.0.0.1:8956/index.html')
 for width in [320,360,412,480,800]:
  p.set_viewport_size(dict(width=width,height=700))
  p.evaluate("window.nav=false")
  p.click('#easyMode')
  for n in range(1,5):
   p.evaluate('renderTabs('+str(n)+',0)')
   assert p.evaluate('''[...document.querySelectorAll('#sessions [aria-current]')].every(b=>b.textContent==='工V龱尺ㄚ㇌7' && b.scrollWidth<=b.clientWidth)''')
  assert p.evaluate("window.nav && document.querySelector('header').scrollWidth<=innerWidth")
 p.set_viewport_size(dict(width=360,height=740))
 p.evaluate('renderTabs(2,0)')
 for id in ['split','meter','remote']:
  p.click('#tools');p.click('#'+id)
  if id=='split':
   p.wait_for_timeout(350);assert "test" in p.inner_text("#mirror")
   p.click('#unsplit')
  if id=='meter':
   assert "RAM" in p.inner_text('#readings')
   p.click('#meterClose')
  if id=='remote':
   p.fill('#login','usuario');p.fill('#host','example.org');p.click('#connectGo')
   assert p.evaluate('out')=='ssh -p 22 usuario@example.org'
 p.click('#tools');p.click('#rename');p.fill('#tabLabel','Pruebas');p.press('#tabLabel','Enter')
 assert 'Pruebas' in p.inner_text('#sessions')
 p.click('#quickTools');p.fill('#filterList','recetas');p.press('#filterList','Enter')
 assert p.locator('#list .row').count()==18
 p.fill('#filterList','unitarias')
 assert p.locator('#list .row:visible').count()==1
 p.click('#list .row:visible button:first-child')
 assert p.evaluate('out')=='python -m unittest discover -v'
 p.click('#tools');p.click('#focusMode')
 assert p.is_hidden('#sessions')
 p.click('#tools');p.click('#focusMode')
 assert p.is_visible('#sessions')
 print('Editor, búsqueda, borrador, dividir, recursos y SSH OK',errors)
 assert not errors
