# PDF Atölyesi

Tarayıcıda çalışan, Türkçe PDF düzenleme uygulaması. Dosyalar cihazda işlenir; hiçbir sunucuya yüklenmez.

Adres: https://ebrukuskilic.github.io/pdf-atolyesi/  
Telefona kurmak için adresi açıp "Ana ekrana ekle" seçin (iPhone'da Safari › Paylaş › Ana Ekrana Ekle).

## Neler yapar
Birleştirme, bölme, sıralama, döndürme · yazı, imza, resim, damga, not · yazıya oturan vurgu, altını/üstünü çizme · var olan yazıyı değiştirme · kırpma, karartma · belge tarama · OCR · Word/Excel'e çevirme · karşılaştırma · sayfa numarası, filigran, form doldurma, sayfa düzeni · sıkıştırma, şifreleme · Belgelerim listesi, okuma görünümü, belgede arama · otomatik taslak.

## Dosyalar
- `index.html` — uygulamanın tamamı (arayüz, stil, kod)
- `sw.js` — çevrimdışı çalışma ve güncelleme
- `manifest.webmanifest` — ana ekrana kurulum, paylaşımdan açma
- `lib/`, `fonts/`, `ocr/` — paketli kütüphaneler (bkz. `THIRD-PARTY-NOTICES.md`)
- `tests/smoke.py` — otomatik duman testi
- `android/` — Android uygulaması (APK) kaynağı; bkz. `android/README.md`

## Yeni sürüm yayınlarken
1. `index.html` içindeki `APP_VER` değerini artırın.
2. `sw.js` içindeki `V` adını artırın (ör. `pdf-atolyesi-v7`); yoksa kütüphane dosyaları eski kalır.
3. `python3 tests/smoke.py` çalıştırın; "0 hata" görmeden yayınlamayın.
4. `main` dalına gönderin; GitHub Pages bir iki dakikada yayınlar.

## Sürümler
- **1.6 (04.12.2026)** — Canlı kamerayla tarama (otomatik çekim); Android uygulaması (APK) için köprü: "Birlikte aç", İndirilenler'e kaydetme, paylaşma, yazdırma.
- **1.5 (04.12.2026)** — Otomatik taslak ve çıkış uyarısı; Belgelerim'de düzenlenebilir kayıt; form ve içindekileri koruyan kayıt; "tamamen sil" seçeneği; şifre tekrarı; belgede arama, gece modu, iki parmakla yakınlaştırma; yazıya oturan vurgu ve çizgi, not, ✓ ✗ işaretleri; sıraya taşı, sayfa düzeni, yazdır; ayrı İndir/Paylaş; yedekleme; iptal düğmesi.
- **1.4 (03.12.2026)** — Belgelerim, okuma görünümü, paylaşımdan açma.
- **1.3 (03.12.2026)** — Belge tarama, tutamaçlı kırpma.
- **1.2 (29.11.2026)** — OCR, Word/Excel, karşılaştırma, ana ekrana kurulum.
- **1.0 (29.11.2026)** — İlk sürüm.

## Bilinen sınırlar
Sertifikalı e-imza yok. Word/Excel çıktısı yalnızca yazıdır. Sıkıştırma sayfaları görüntüye çevirir. Belgelerim cihazlar arasında eşitlenmez. Türkçe/Latin, Yunan ve Kiril dışındaki yazılar (Arapça, Çince vb.) eklenen metinde desteklenmez.
