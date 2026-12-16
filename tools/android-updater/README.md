# CrASHInk Updater for Android

Use a local Wi-Fi connection to install firmware on the Xteink X4 Pro. The reader only listens while **Receive updates** is open.

## First-time setup

1. Install the regular X4 Pro firmware `.bin` using **SD Card Firmware Update**. This installs the receiver and its trusted public key.
2. Install the CrASHInk Updater APK. Grant Downloads access if you want automatic firmware selection.
3. Save a signed `crASHInk-*-wifi-x4pro.bin` in Android Downloads, or configure optional local signing below.

## Optional: sign on Android

Tap **Import signing key** once and select your original unencrypted RSA PEM (PKCS#8 or PKCS#1) through Android’s document picker, directly from USB-backed storage or a private local location. Do not put the key in shared Downloads or bundle it in the APK. The updater verifies it matches the reader, then stores an encrypted copy protected by Android Keystore and excluded from backups. Keep a separate secure backup. **Remove signing key** disables local signing. If GitHub Actions has the only copy, continue using Actions for signed firmware.

## Update

1. On the reader, open **Settings → System → Receive updates** and note its IP address.
2. Enter or select that address on Android. **Update** uses the newest eligible X4 Pro build in Downloads, or choose a specific file with **Choose firmware file**. Signed builds are sent as-is. The app validates compatible raw firmware and signs it locally if your key is set up. An automatically selected raw file requires confirmation of its filename and digest before signing. Only sign firmware from a source you trust: integrity checks do not prove who published it.
3. The reader verifies the firmware and its signature before installing and restarting. The receive session expires after five minutes.

## Build and sign

With Android SDK Platform 35, JDK 17 and Gradle 8.11.1, run `gradle :app:assembleDebug :app:lintDebug`. The APK is in `app/build/outputs/apk/debug/`.

For desktop signing, use the matching private key:

```sh
python3 sign-firmware.py firmware.bin crASHInk-example-wifi-x4pro.bin --key /path/to/firmware.pem
```

In GitHub Actions, run **Build crASHink X4 Pro** on `main` for both regular SD and signed Wi-Fi builds. The signing job uses the `CRASHINK_WIFI_SIGNING_KEY` repository secret. A build from another branch produces the regular image only.
