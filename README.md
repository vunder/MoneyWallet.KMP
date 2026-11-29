### iosApp/Configuration/Secrets.xcconfig

```
MEASURE_API_URL=https:/$()/measure-ingest.money-wallet.net
MEASURE_API_KEY=<some-key>
```

### composeApp/gradle.properties

```
#Android
FnsClientSecret=IyvrAbKt9h/8p6a7QPh8gpkXYQ4=
YANDEX_CLIENT_ID=<id>
YANDEX_CLIENT_SECRET=<secret>
MSAL_CLIENT_ID=<id>

#Desktop
MEASURE_DESKTOP_KEY=<some-key>

#Android
RELEASE_STORE_FILE=<file>
RELEASE_STORE_PASSWORD=<password>
RELEASE_KEY_ALIAS=<alias>
RELEASE_KEY_PASSWORD=<password>

GOOGLE_MAPS_API_KEY=<key>
RU_STORE_CONSOLE_APPLICATION_ID=<id>
MEASURE_API_URL=<url>
MEASURE_GOOGLE_API_KEY=<some-key>
MEASURE_HUAWEI_API_KEY=<some-key>
MEASURE_RUSTORE_API_KEY=<some-key>

#Apple
APPLE_SERVICES_ID=com.your.service.id
APPLE_CALLBACK_PORT=38472
APPLE_RELAY_URL=https://your-domain.com/apple-callback
APPLE_TOKEN_PROXY_URL=https://your-domain.com/auth/apple/token
```

The Apple private key is never part of the app: the backend adds the client secret. Before publishing, check that builds contain no key material:

```bash
scripts/check-no-apple-key.sh androidApp/build/outputs/apk/google/release/*.apk "composeApp/build/compose/binaries/main/app/Money Wallet.app"
```
