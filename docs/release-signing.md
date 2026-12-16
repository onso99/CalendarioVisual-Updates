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

The GitHub Actions release workflow expects these repository secrets:

- `CALENDARIO_SIGNING_KEYSTORE_BASE64` — base64-encoded new PKCS#12 keystore
- `CALENDARIO_SIGNING_STORE_PASSWORD`
- `CALENDARIO_SIGNING_KEY_ALIAS` — `calendario-release-v2`
- `CALENDARIO_SIGNING_KEY_PASSWORD`

The lineage file contains public certificate history and is required in the
repository. The workflow builds a fresh release APK, signs it with the new key
and lineage, and verifies it for the app's minimum API level (29). V1 and V2
signatures are disabled for the rotated APK; reconsider this if `minSdk` is
lowered below API 28. Debug APKs are not published.
