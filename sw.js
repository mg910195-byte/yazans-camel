const CACHE='yazans-camel-v6';
const CORE=['./','index.html','manifest.json','icon-192.png','icon-512.png','privacy.html','fonts/baloo-bhaijaan2.woff'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(CACHE).then(c=>c.addAll(CORE)).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
/* الصفحة نفسها: من النت الأول عشان التحديثات توصل على طول، ولو مفيش نت من الكاش */
self.addEventListener('fetch',e=>{if(e.request.method!=='GET')return;
 const page=e.request.mode==='navigate'||e.request.url.endsWith('index.html');
 const save=res=>{if(res&&(res.ok||res.type==='opaque')){const cp=res.clone();caches.open(CACHE).then(c=>c.put(e.request,cp))}return res};
 if(page){e.respondWith(fetch(e.request).then(save).catch(()=>caches.match(e.request).then(r=>r||caches.match('index.html'))));return}
 e.respondWith(caches.match(e.request).then(r=>r||fetch(e.request).then(save).catch(()=>caches.match('index.html'))))});
