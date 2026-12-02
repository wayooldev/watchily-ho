# Release signing (sideload / Play)

## Sideload (debug)

```bash
cd apps/android
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Release keystore (never commit)

1. Generate outside the repo, e.g. `~/keys/watchily-android.jks`
2. Create `apps/android/keystore.properties` (gitignored):

```properties
storeFile=/absolute/path/to/watchily-android.jks
storePassword=***
keyAlias=watchily
keyPassword=***
```

3. Wire signingConfigs in `app/build.gradle.kts` when ready for Play (see Android docs).
4. `./gradlew :app:assembleRelease` or `:app:bundleRelease`

## Play Internal testing checklist

- [ ] Package `com.watchily.android`
- [ ] Play App Signing enabled
- [ ] Privacy policy URL
- [ ] Data safety (Clerk account, optional crash reporting)
- [ ] Phone screenshots
- [ ] Upload AAB from `bundleRelease`
