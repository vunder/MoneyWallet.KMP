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

## Publish beta (CI)

`.github/workflows/publish-beta.yml` — run manually on `master` (Actions → Publish beta). Input: `targets` (comma-separated, no spaces: `google,huawei,rustore,ios,macappstore,desktop`). Version comes from `git describe` (nearest `MAJOR.MINOR` tag + commits since); CI creates no tags or GitHub releases. Tag a Release by hand.

Set the secrets with `scripts/setup-ci-secrets.sh` (needs `gh` and the files below in your checkout).

| Secret | Used by | Content |
|---|---|---|
| `CI_FILES` | all build jobs | base64 tar.gz of git-ignored files, built by the wizard: `androidApp/` + `composeApp/` `gradle.properties`, `moneywallet.android.jks`, `google-services.json`, `agconnect-services.json`; `androidApp/google-play-builds-upload-key.json`, `androidApp/huawei-appgallery-builds-upload-key.json`, `androidApp/rustore-publish-key.json` (RuStore Console key pair: `{"key_id", "client_secret"}`); `iosApp/Configuration/Secrets.xcconfig`; `composeApp/src/desktopMain/resources/{embedded,runtime}.provisionprofile` |
| `ASC_KEY_ID` | ios, macappstore | App Store Connect API key ID (Admin role — iOS cloud signing) |
| `ASC_ISSUER_ID` | ios, macappstore | App Store Connect issuer ID |
| `ASC_KEY_P8` | ios, macappstore | contents of `AuthKey_<id>.p8` |
| `ASC_MAC_APP_ID` | macappstore | Apple ID of the Mac app (App Store Connect → App Information) |
| `MAC_CERTS_P12` | macappstore | base64 .p12 with "3rd Party Mac Developer Application" + "Installer" identities |
| `MAC_CERTS_PASSWORD` | macappstore | password of that .p12 |
| `DEVELOPER_ID_P12` | desktop-macos | base64 .p12 with the "Developer ID Application" identity and its key |
| `DEVELOPER_ID_PASSWORD` | desktop-macos | password of that .p12 |
| `NOTARIZATION_APPLE_ID` | desktop-macos | Apple ID email used for notarization |
| `NOTARIZATION_PASSWORD` | desktop-macos | app-specific password for that Apple ID |
| `PUBLISH_SSH` | desktop | `user@host` of the download server |
| `PUBLISH_DIR` | desktop | remote dir served as `/files/Distro` |
| `PUBLISH_SSH_KEY` | desktop | private SSH key allowed on that server |
| `PUBLISH_KNOWN_HOSTS` | desktop | known_hosts line(s) for the server (`ssh-keyscan host`, check the fingerprint) |

`GITHUB_TOKEN` is automatic. Re-run the wizard whenever a key or one of those files changes.

