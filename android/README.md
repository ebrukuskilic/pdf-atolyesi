# Android kabuğu

PDF Atölyesi web uygulamasını (https://ebrukuskilic.github.io/pdf-atolyesi/) gösteren ince bir Android uygulaması.
Sağladıkları: PDF'e dokununca "Birlikte aç" ve "Paylaş" listesinde görünme, dosya seçme, kamera, İndirilenler'e kaydetme, paylaşma, yazdırma.

Uygulamanın içeriği siteden yüklenir ve kendiliğinden güncellenir; bu kabuğun yeniden derlenmesi nadiren gerekir.

## Derleme
GitHub Actions bu klasördeki her değişiklikte APK'yı derler ve `android/PDF-Atolyesi.apk` olarak depoya koyar; derleme çıktısı `android/build-log.txt` dosyasındadır.

## İmza anahtarı
Depoda `KEYSTORE_B64` (ve isteğe bağlı `KS_PASS`) gizli değeri tanımlıysa o anahtar kullanılır. Tanımlı değilse her derlemede geçici bir anahtar üretilir; bu durumda yeni APK'yı kurmadan önce eskisini kaldırmak gerekir (önce Belgelerim › Tümünü yedekle).
