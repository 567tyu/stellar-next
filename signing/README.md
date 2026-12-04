# Signing material

`debug.keystore` is the standard Android **debug** keystore this build was signed with
(`~/.android/debug.keystore`, alias `androiddebugkey`, store/key password `android`).

The APKs published alongside this source are signed with it, so anyone holding this file can
produce an update that installs over those builds. That is fine for a debug-signed build shared
by hand; it is not fine for anything distributed more widely. Before that, generate a dedicated
release key and keep it out of the repository:

```bash
keytool -genkeypair -v -keystore release.jks -alias stellar \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then point `signingConfigs.sign` at it locally, or pass it in through CI secrets.
