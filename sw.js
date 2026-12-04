const V='pdf-atolyesi-v6',OCR='pdf-ocr-v1',KEEP=[V,OCR,'pdf-shared'];
const ASSETS=['./','index.html','manifest.webmanifest','icon-192.png','icon-512.png','apple-touch-icon.png','lib/pdf.min.js','lib/pdf.worker.min.js','lib/pdf-lib.min.js','lib/fontkit.umd.min.js','fonts/DejaVuSans.ttf','fonts/DejaVuSans-Bold.ttf','fonts/DejaVuSerif.ttf','fonts/DejaVuSerif-Bold.ttf','fonts/DejaVuSansMono.ttf','fonts/DejaVuSansMono-Bold.ttf'];
const ROOT=new URL('./',self.location).pathname;
self.addEventListener('install',e=>{e.waitUntil(caches.open(V).then(c=>c.addAll(ASSETS)).then(()=>self.skipWaiting()));});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>!KEEP.includes(k)).map(k=>caches.delete(k)))).then(()=>self.clients.claim()));});
self.addEventListener('fetch',e=>{
  const r=e.request,u=new URL(r.url);
  if(r.method==='POST'&&u.pathname.endsWith('/share')){e.respondWith((async()=>{try{const fd=await r.formData(),c=await caches.open('pdf-shared');let i=0;for(const f of fd.getAll('files')){if(!(f instanceof File))continue;await c.put('shared-'+Date.now()+'-'+(i++),new Response(f,{headers:{'Content-Type':f.type||'application/pdf','X-Name':encodeURIComponent(f.name||'belge.pdf')}}));}}catch(err){}return Response.redirect('./?shared=1',303);})());return;}
  if(r.method!=='GET'||u.origin!==location.origin)return;
  if(r.mode==='navigate'){
    const isRoot=u.pathname===ROOT||u.pathname===ROOT+'index.html';
    e.respondWith(fetch(r).then(x=>{if(x.ok&&isRoot){const c=x.clone();caches.open(V).then(k=>k.put('index.html',c));return x;}return x.ok?x:caches.match('index.html').then(m=>m||x);}).catch(()=>caches.match('index.html')));return;}
  const cn=u.pathname.indexOf('/ocr/')>=0?OCR:V;
  e.respondWith(caches.match(r).then(m=>m||fetch(r).then(x=>{if(x.ok){const c=x.clone();caches.open(cn).then(k=>k.put(r,c));}return x;})));
});
