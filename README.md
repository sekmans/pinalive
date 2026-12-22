# pinalive

**Keep your apps alive.** MIUI/HyperOS (ve diğer agresif OEM'ler) uygulamaları arka planda öldürüp throttle ediyor → aramalar çalmıyor, bildirimler gecikiyor, alarmlar kaçıyor. pinalive, root gerektirmeden **Shizuku** ile seçtiğin app'leri korur ve her değişikliği gerçek sistem çıktısıyla **doğrular** (readback — yalan söylemez).

> Durum: erken geliştirme (P0 iskelet). Plan: `.claude/plans/` içinde.

## Nasıl çalışır
- **pin** = app'in standby bucket'ını `active`'e sabitler + Doze whitelist + appops + MIUI autostart.
- **watchdog** = OEM geri bozarsa sürekli geri uygular.
- **readback** = her komut uygulandıktan sonra gerçek durum okunur; ROM ezerse dürüstçe gösterilir.

## Dürüst sınırlar
- Non-root Shizuku **reboot'ta durur** → "kur-unut" değil, reboot sonrası 1 dokunuş (app hatırlatır).
- Arka plan ölümü + bildirim gecikmesi + throttle'ı hedefler. WhatsApp arama-ekranı gibi ayrı arayüz bug'larını çözmez.

## Geliştirme
```bash
# Gereksinim: JDK 21, Android SDK (API 36), Shizuku (test cihazında)
./gradlew :app:assembleFossDebug      # foss debug APK
./gradlew :app:testFossDebugUnitTest  # birim testler
./gradlew detekt                      # static analysis
```

### Yapı (temiz mimari, içe doğru bağımlılık)
```
ui/      Compose + ViewModel
domain/  saf Kotlin: model + gateway interface + usecase (%100 test edilebilir)
data/    Room + DataStore
core/    ayrıcalıklı motor: Shizuku, komut çalıştırma, watchdog, log
```

## Dağıtım (planlı)
- `foss` variant → GitHub Releases + F-Droid/IzzyOnDroid (harici lisans)
- `play` variant → Google Play (Play Billing)

## Lisans
TBD (açık çekirdek).
