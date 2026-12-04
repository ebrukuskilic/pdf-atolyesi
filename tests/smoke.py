"""PDF Atölyesi duman testi.  Çalıştırma:  pip install playwright && playwright install chromium && python3 tests/smoke.py
Uygulamayı yerel sunucuda açar, örnek PDF'i sayfanın içinde üretir, temel akışları dener. Hata varsa çıkış kodu 1 olur."""
import asyncio, os, sys, subprocess, time
from playwright.async_api import async_playwright
ROOT=os.path.dirname(os.path.dirname(os.path.abspath(__file__)));PORT=8791;URL=f'http://localhost:{PORT}/'
SHOTS=os.environ.get('SHOTS')
fails=[]
def check(name,cond,extra=''):
    print(('OK   ' if cond else 'FAIL ')+name,extra if not cond else '')
    if not cond:fails.append(name)
SAMPLE="""async(nm)=>{const {PDFDocument,StandardFonts,degrees,rgb}=PDFLib;const d=await PDFDocument.create();const f=await d.embedFont(StandardFonts.Helvetica);
 const p=d.addPage([595,842]);p.drawText('Kamu Ihale Raporu',{x:60,y:760,size:22,font:f});p.drawText('Gizli tutar 12345 TL burada yazar.',{x:60,y:700,size:13,font:f});p.drawText('Ikinci satir arama kelimesi zeytin.',{x:60,y:670,size:13,font:f});
 const p2=d.addPage([842,595]);p2.setRotation(degrees(90));p2.drawText('Dondurulmus sayfa',{x:60,y:500,size:20,font:f});
 const p3=d.addPage([400,300]);p3.drawText('Form sayfasi zeytin',{x:40,y:200,size:18,font:f});const form=d.getForm();const tf=form.createTextField('ad');tf.addToPage(p3,{x:40,y:100,width:200,height:24});
 const b=await d.save();await openFiles([new File([b],nm||'ornek.pdf',{type:'application/pdf'})]);}"""
TXT="""async(o)=>{const b=await buildPdf(S.pages,o||{});busy(null);const pdf=await pdfjsLib.getDocument({data:b.slice(0),password:(o||{}).password}).promise;const out=[];for(let i=1;i<=pdf.numPages;i++){const g=await pdf.getPage(i);out.push((await g.getTextContent()).items.map(x=>x.str).join(' '));}
 let fields=0;try{const d=await PDFLib.PDFDocument.load(b,{password:(o||{}).password});fields=d.getForm().getFields().length;}catch(e){fields=-1;}return{n:pdf.numPages,text:out,size:b.length,fields};}"""
async def main():
    srv=subprocess.Popen([sys.executable,'-m','http.server',str(PORT)],cwd=ROOT,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL);time.sleep(1)
    try:
        async with async_playwright() as p:
            b=await p.chromium.launch();c=await b.new_context(viewport={'width':400,'height':800},device_scale_factor=2,has_touch=True);pg=await c.new_page();errs=[]
            pg.on('console',lambda m: errs.append(m.text) if m.type=='error' else None);pg.on('pageerror',lambda e: errs.append('PAGEERR '+str(e)));pg.on('dialog',lambda d: asyncio.ensure_future(d.accept()))
            shot=lambda n: pg.screenshot(path=os.path.join(SHOTS,n+'.png')) if SHOTS else asyncio.sleep(0)
            await pg.goto(URL);await pg.wait_for_timeout(1200);await pg.evaluate("fontsReady")
            await pg.evaluate(SAMPLE);await pg.wait_for_timeout(500)
            check('açılış: 3 sayfa, kirli değil',await pg.evaluate("S.pages.length===3&&!S.dirty"))
            r=await pg.evaluate(TXT);check('değişiklik yokken kayıt formu korur',r['fields']==1 and r['n']==3,str(r))
            # annotations on all pages incl. rotated, Turkish text, note bg
            await pg.evaluate("""()=>{snap();for(const q of S.pages){const d=dispDims(q);const t={t:'text',text:'Türkçe ğüşıöç İ',x:0,y:0,size:14,color:'#b91c1c',font:'sans',bold:false,rot:(360-q.rot)%360,bg:'#fff59d'};centerAt(t,q,d.w/2,d.h/2);q.annots.push(t);q.annots.push({t:'rect',x:20,y:20,w:80,h:40,color:'#1d4ed8',sw:2});}}""")
            r=await pg.evaluate(TXT);check('yazı eklenince de form korunur ve Türkçe yazı çıkar',r['fields']==1 and all('ğüşıöç' in t for t in r['text']),str(r))
            check('desteklenmeyen karakter uyarısı',await pg.evaluate("badChars('aşğ你').length===1&&badChars('₺ ✓ ✗ ●').length===0"))
            # draft
            await pg.evaluate("draftWrite()");await pg.wait_for_timeout(600)
            await pg.reload();await pg.wait_for_timeout(1500)
            check('yenilemeden sonra taslak soruluyor',await pg.locator('text=Kaydedilmemiş çalışma bulundu').count()==1)
            await pg.click('.bf .pri');await pg.wait_for_timeout(1500)
            check('taslak geri geldi',await pg.evaluate("S.pages.length===3&&S.pages[0].annots.length===2&&S.dirty"))
            await shot('01-sayfalar')
            # save to library, close, reopen -> annotations still editable
            await pg.click('#bSave');await shot('02-kaydet');await pg.click('.bf button:has-text("Belgelerim")');await pg.wait_for_timeout(2000)
            idA=await pg.evaluate("S.docId");check('Belgelerim kaydı',bool(idA) and not await pg.evaluate("S.dirty"))
            await pg.click('#bHome');await pg.wait_for_timeout(700);check('ana ekranda liste',await pg.locator('.ld').count()==1);await shot('03-ana-ekran')
            await pg.click('.ld .mini:has-text("Düzenle")');await pg.wait_for_timeout(1500)
            check('yeniden açınca öğeler düzenlenebilir',await pg.evaluate("S.pages.length===3&&S.pages[0].annots.length===2&&S.docId==='%s'"%idA))
            # overwrite bug: delete all pages, open another file, must be a new document
            await pg.evaluate("S.pages.forEach(p=>S.sel.add(p.id));delSel()");await pg.wait_for_timeout(300)
            await pg.evaluate(SAMPLE,'baska.pdf');await pg.wait_for_timeout(500)
            check('tüm sayfalar silinince yeni belge eskisinin üstüne yazmaz',await pg.evaluate("S.docId===null&&S.name==='baska'"))
            # redaction / whiteout privacy
            await pg.evaluate("snap();S.pages[0].annots.push({t:'redact',x:50,y:125,w:300,h:24})")
            t=await pg.evaluate("docText()");check('karartılan yazı metin çıkarmada yok','12345' not in t[0] and 'zeytin' in t[0],t[0])
            r=await pg.evaluate(TXT);check('karartılan yazı PDF\'te yok','12345' not in r['text'][0],r['text'][0])
            await pg.evaluate("undo();snap();S.pages[0].annots.push({t:'white',x:50,y:125,w:300,h:24,color:'#ffffff'})")
            r=await pg.evaluate(TXT,{'purge':True});check('"tamamen sil" beyazlatılanı siler','12345' not in r['text'][0],r['text'][0])
            r=await pg.evaluate(TXT,{'password':'abc'});check('şifreli kayıt açılıyor',r['n']==3)
            # editor: text-snapped highlight, underline; toolbar; props
            await pg.evaluate("openEditor(0)");await pg.wait_for_timeout(900)
            await pg.click('[data-t=hl]');await pg.wait_for_timeout(200);ob=await pg.locator('#ov').bounding_box();z=await pg.evaluate("S.zoom")
            await pg.mouse.move(ob['x']+70*z,ob['y']+(842-676)*z);await pg.mouse.down();await pg.mouse.move(ob['x']+200*z,ob['y']+(842-672)*z,steps=3);await pg.mouse.up();await pg.wait_for_timeout(500)
            a=await pg.evaluate("JSON.stringify(cur().annots.filter(a=>a.t==='hl').map(a=>[Math.round(a.x),Math.round(a.h)]))");check('vurgu yazı satırına oturuyor',a=='[[68,16]]' or a.startswith('[[6'),a)
            await pg.click('[data-t=note]');await pg.wait_for_timeout(200);ob=await pg.locator('#ov').bounding_box();await pg.mouse.click(ob['x']+300*z,ob['y']+400*z);await pg.wait_for_timeout(300)
            check('not eklendi ve seçili',await pg.evaluate("!!S.selA&&S.selA.bg==='#fff59d'"));await shot('04-duzenle')
            check('Sil düğmesi başta',await pg.locator('#props button').first.text_content()=='Sil')
            # reader search + goto + night
            await pg.click('#tRead');await pg.wait_for_timeout(800);await pg.fill('#readBar input','zeytin');await pg.click('#readBar button:has-text("Ara")');await pg.wait_for_timeout(1200)
            check('okumada arama: 2 sayfada bulundu',await pg.evaluate("rSearch.hits.length===2"),str(await pg.evaluate("JSON.stringify(rSearch.hits)")));await shot('05-oku')
            # tools: page numbers idempotent, layout with rotated page
            await pg.click('#bTools');await shot('06-araclar');await pg.click('.list button:has-text("Sayfa numarası")');await pg.click('.bf .pri');await pg.wait_for_timeout(300)
            await pg.click('#bTools');await pg.click('.list button:has-text("Sayfa numarası")');await pg.click('.bf .pri');await pg.wait_for_timeout(300)
            check('sayfa numarası üst üste eklenmiyor',await pg.evaluate("S.pages.every(p=>p.annots.filter(a=>a.tag==='pn').length===1)"))
            await pg.click('#bTools');await pg.click('.list button:has-text("Sayfa düzeni")');await pg.select_option('.box select','2');await pg.click('.bf .pri');await pg.wait_for_timeout(2500)
            check('2 sayfa yan yana: 2 kâğıt, yatay A4',await pg.evaluate("S.pages.length===2&&Math.round(S.pages[0].w)===842"),str(await pg.evaluate("JSON.stringify(S.pages.map(p=>[p.w,p.h]))")))
            await pg.click('#tPages');await pg.wait_for_timeout(900);await shot('07-duzen')
            await pg.evaluate("undo()");await pg.wait_for_timeout(500);check('geri al düzeni geri alıyor',await pg.evaluate("S.pages.length===3"))
            # password mismatch keeps dialog
            await pg.click('#bSave');pw=pg.locator('.box input[type=password]');await pw.nth(0).fill('a');await pw.nth(1).fill('b');await pg.click('.bf .pri');await pg.wait_for_timeout(300)
            check('şifreler farklıysa kaydetmiyor',await pg.locator('.ov').count()==1);await pg.click('.bh .x')
            check('ilerleme göstergesi pencerelerin üstünde',await pg.evaluate("+getComputedStyle($('#busy')).zIndex>+getComputedStyle(Object.assign(document.body.appendChild(document.createElement('div')),{className:'ov'})).zIndex"))
            await pg.evaluate("document.querySelectorAll('.ov').forEach(o=>o.remove())")
            # split + word/excel still work
            r=await pg.evaluate("(async()=>{const pp=[];for(const p of S.pages)pp.push(paragraphs(toLines(await pageItems(p))));const z=await blobBytes(docxBlob(pp));return z.length>300&&!JSON.stringify(pp).includes('12345');})()");check('Word çıktısı ve gizlenen yazı',r)
            real=[e for e in errs if 'favicon' not in e];check('konsolda hata yok',not real,str(real[:5]))
            await b.close()
    finally:
        srv.terminate()
    print('\n%d hata'%len(fails));sys.exit(1 if fails else 0)
asyncio.run(main())
