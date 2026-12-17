# Release signing

Release credentials are not stored in the repository. Debug builds use Android's
standard debug key. Release builds require these Gradle properties or environment
variables:

- `CALENDARIO_SIGNING_STORE_FILE`
- `CALENDARIO_SIGNING_STORE_PASSWORD`
- `CALENDARIO_SIGNING_KEY_ALIAS`
- `CALENDARIO_SIGNING_KEY_PASSWORD`

For APK releases, create a replacement keystore locally and generate
`app/signing/certificate-lineage.bin` by running
`scripts/create-signing-lineage.ps1` in an interactive PowerShell terminal. The
script prompts for the old and new passwords without printing them. Keep the
new keystore outside the repository, store its password in a password manager,
and use the same password for the PKCS#12 store and key. During keytool's first
prompt, press Enter at the key-password prompt to reuse the store password.
Never send passwords through chat or commit them. If a previous attempt created
the new keystore but did not create the lineage, rerun the script; it reuses the
existing keystore rather than overwriting it.

## Build a lineaged APK from Android Studio

The standard **Generate Signed APK** action does not apply the certificate
lineage. Configure the new keystore password in
`%USERPROFILE%\.gradle\gradle.properties`, outside the repository:

```properties
CALENDARIO_SIGNING_STORE_PASSWORD=your-new-password
```

The local keystore path and alias default to
`%USERPROFILE%\.android\keystores\calendario-release-v2.p12` and
`calendario-release-v2`. The key password defaults to the store password; set
`CALENDARIO_SIGNING_KEY_PASSWORD` separately only if they differ. Gradle
properties are plain text, so protect this user-profile file and never commit
it. Environment variables can be used instead.

After Gradle sync, run `:app:assembleLineagedRelease` from the `app` module's
`Tasks > other` group in Android Studio's Gradle tool window. It builds the
release, applies the V3-only certificate lineage, verifies the signature, and
writes `app/release/app-release.apk`. Commit this generated APK with the release
version and source changes. The tag-triggered workflow publishes this exact
committed APK without rebuilding it, so it does not depend on CI having local
resources needed by the build. Do not use the ordinary APK from Android Studio's
standard signing wizard.

The lineage file contains public certificate history and is required in the
repository. The local Gradle task signs the APK with V3 and lineage, and verifies
it for the app's minimum API level (29). V1 and V2 signatures are disabled for
the rotated APK; reconsider this if `minSdk` is lowered below API 28. Debug APKs
are not published.

Pushing a `v*` tag triggers the CI workflow to publish the APK already committed
at `app/release/app-release.apk`; CI checks the file exists but does not build or
sign the app. A manual `workflow_dispatch` run does not publish. Signing secrets
are therefore not needed in GitHub Actions; signing happens locally.
