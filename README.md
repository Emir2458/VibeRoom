# LumiRoom

Android canlı yayın uygulaması MVP'si. Uygulama; yayın keşfi, LiveKit üzerinden gerçek canlı yayın/izleme, admin paneli ve admin jeton dağıtımını içerir.

## İlk sürümde

- Kullanıcı ve misafir giriş ekranı
- Canlı oda kartları
- LiveKit yayın başlatma ve izleme
- Kamera/mikrofon izni
- Admin kullanıcı listesi
- Jeton dağıtımı
- Para çekme, satın alma ve geri ödemeler **devre dışı**
- Sahte kullanıcı ve sahte canlı oda gösterilmez
- Android uygulama adı ve simgesi LumiRoom olarak güncellendi
- APK sürümleri sabit LumiRoom imza anahtarıyla üretilir

## Çalıştırma

1. Docker Desktop veya Docker Engine'i başlatın.
2. LiveKit ve token sunucusunu çalıştırın:

   ```bash
   docker compose up
   ```

3. Android cihazınızı aynı Wi-Fi ağına alın.
4. `app/build.gradle.kts` içindeki `LIVEKIT_WS_URL` ve `LIVEKIT_TOKEN_URL` değerlerini bilgisayarınızın LAN IP adresine göre güncelleyin:

   ```text
   ws://192.168.1.10:7880
   http://192.168.1.10:3001/livekit/token
   ```

5. Android Studio'da projeyi açın ve **Run** veya **Build APK** kullanın.

Üretimde `livekit/livekit.yaml` ve `docker-compose.yml` içindeki LiveKit anahtarlarını değiştirin. Token oluşturma uç noktası sunucuda tutulan anahtarlarla korunmalıdır.
