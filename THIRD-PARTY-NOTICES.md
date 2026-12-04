# Üçüncü taraf bileşenler

Bu uygulama aşağıdaki açık kaynak bileşenleri paketler. Her biri kendi lisansıyla dağıtılır; lisans metinlerinin tamamı verilen adreslerdedir.

| Bileşen | Dosya | Lisans | Kaynak |
|---|---|---|---|
| PDF.js 3.11.174 (Mozilla) | `lib/pdf.min.js`, `lib/pdf.worker.min.js` | Apache License 2.0 | https://github.com/mozilla/pdf.js |
| @cantoo/pdf-lib (pdf-lib çatalı; Andrew Dillon ve katkıda bulunanlar) | `lib/pdf-lib.min.js` | MIT | https://github.com/cantoo-scribe/pdf-lib |
| @pdf-lib/fontkit (Devon Govett ve katkıda bulunanlar) | `lib/fontkit.umd.min.js` | MIT | https://github.com/Hopding/fontkit |
| Tesseract.js ve tesseract.js-core (Project Naptha / katkıda bulunanlar) | `ocr/tesseract.min.js`, `ocr/worker.min.js`, `ocr/tesseract-core-*.wasm.js` | Apache License 2.0 | https://github.com/naptha/tesseract.js |
| Tesseract dil verileri (tur, eng; tessdata_best'ten) | `ocr/tur.txt`, `ocr/eng.txt` (base64) | Apache License 2.0 | https://github.com/tesseract-ocr/tessdata_best |
| DejaVu yazı tipleri (alt küme) | `fonts/*.ttf` | Bitstream Vera Fonts License + kamu malı eklemeler | https://dejavu-fonts.github.io/License.html |

Değişiklikler: `ocr/worker.min.js` içinde dil adının yanlış okunmasına yol açan bir hata düzeltildi (`t.data` → `t.code`). DejaVu yazı tipleri Latin, Türkçe, Yunan, Kiril ve bazı simgelerle sınırlandırıldı. Dil verileri base64 metin olarak saklanıyor.

MIT lisansı özeti: Yazılım "olduğu gibi" sunulur; bu bildirim ve telif satırı kopyalarda korunmalıdır.  
Apache 2.0 özeti: Kullanım, değiştirme ve dağıtım serbesttir; lisans ve değişiklik bildirimi korunmalıdır.
