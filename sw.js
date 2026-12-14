const files=["./", "app.css", "192.png", "LICENSE-BASHKIT.txt", "runtime-functions.js", "bashkit_wasm.js", "engine.js", "index.html", "app.js", "512.png", "bashkit_wasm_bg.wasm", "manifest.webmanifest", "index.js"],cacheName="Terminal Ivory37-1";
self.oninstall=e=>e.waitUntil(caches.open(cacheName).then(c=>c.addAll(files)).then(()=>self.skipWaiting()))
self.onactivate=e=>e.waitUntil(clients.claim())
self.onfetch=e=>{if(e.request.method==='GET'&&e.request.url.startsWith(self.registration.scope))e.respondWith(caches.open(cacheName).then(async c=>await c.match(e.request)||fetch(e.request)))}
