const V='pdf-atolyesi-v3';
const ASSETS=['./','index.html','manifest.webmanifest','icon-192.png','icon-512.png','apple-touch-icon.png','lib/pdf.min.js','lib/pdf.worker.min.js','lib/pdf-lib.min.js','lib/fontkit.umd.min.js','fonts/DejaVuSans.ttf','fonts/DejaVuSans-Bold.ttf','fonts/DejaVuSerif.ttf','fonts/DejaVuSerif-Bold.ttf','fonts/DejaVuSansMono.ttf','fonts/DejaVuSansMono-Bold.ttf'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting()));});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==V&&k!=='pdf-shared').map(k=>caches.delete(k)))).then(()=>self.clients.claim()));});
self.addEventListener('fetch',e=>{
  const r=e.request;
  if(r.method==='POST'&&new URL(r.url).pathname.endsWith('/share')){e.respondWith((async()=>{try{const fd=await r.formData(),c=await caches.open('pdf-shared');let i=0;for(const f of fd.getAll('files')){if(!(f instanceof File))continue;await c.put('shared-'+Date.now()+'-'+(i++),new Response(f,{headers:{'Content-Type':f.type||'application/pdf','X-Name':encodeURIComponent(f.name||'belge.pdf')}}));}}catch(err){}return Response.redirect('./?shared=1',303);})());return;}
  if(r.method!=='GET'||new URL(r.url).origin!==location.origin)return;
  if(r.mode==='navigate'){e.respondWith(fetch(r).then(x=>{const c=x.clone();caches.open(V).then(k=>k.put('index.html',c));return x;}).catch(()=>caches.match('index.html')));return;}
  e.respondWith(caches.match(r).then(m=>m||fetch(r).then(x=>{if(x.ok){const c=x.clone();caches.open(V).then(k=>k.put(r,c));}return x;})));
});
