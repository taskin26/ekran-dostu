# Ekran Dostu

Telefon ekranında gezen, duvarlara tırmanan, tutup fırlatılabilen küçük karakterler. Reklamsız, internet izni yok.

## Kurulum

En son APK: [ekran-dostu.apk](https://github.com/taskin26/ekran-dostu/releases/latest/download/ekran-dostu.apk)

Her `main` güncellemesinde GitHub Actions APK'yı derleyip **Releases** kısmına koyar. APK hep aynı anahtarla
imzalanır, yeni sürüm eskisinin üstüne kurulur.

## Karakterler

- Yerleşik 54 karakter (`karakter-cizimi.py` ile çizildi): kediler, köpek, tavşan, ayı, panda, tilki ve kıyafetli sürümleri.
- "Resimden karakter yap": galeriden seçilen resmin arka planı telefonda silinir (ML Kit), resim bozulmadan eğilip döndürülerek hareket kareleri üretilir.
- Uygulamadaki "Karakter ekle" ile Shimeji biçimindeki `.zip` paketleri ya da `shime1.png`, `shime2.png`… resimleri eklenebilir.

Kare numaraları (Shimeji düzeni, resimler sola bakar):

| Kare | Hareket |
|---|---|
| 1 | ayakta |
| 2, 3 | yürüme |
| 4 | düşme |
| 5–10 | tutulup sallanma |
| 11 | oturma |
| 12–14 | duvara tırmanma |
| 18, 19 | yere konma |
| 20, 21 | sürünme / uzanma |
| 22 | zıplama |
| 23–25 | tavanda gezme |

Yalnızca `shime1.png` zorunlu; eksik kareler yerine o gösterilir.
