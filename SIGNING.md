# Signing

The Your Files release key is not in this repo and must never be.

## Where it lives

| Copy | What it is | Where |
| --- | --- | --- |
| Vault | the keystore itself (base64) as the login username, and the store password as its password | vault entry "Your Files release keystore 2026-12-12" |
| Vault | the current store password on its own | vault entry "Your Files release keystore password" |
| Repo secrets | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | Bilal140202/Your-Files-Redesign, Actions secrets |

To rebuild `keystore.properties`, decode the base64 keystore out of the vault entry and write `storeFile`, `storePassword`, `keyAlias=yourfiles`, `keyPassword`.

## Identity

- Alias: `yourfiles`
- Algorithm: RSA 2048, self-signed, valid 10000 days (to 2054)
- Certificate SHA-256:
  `5F:81:3A:2B:C0:6D:06:6C:58:B2:17:AC:B3:62:6F:41:AF:59:FD:AD:50:50:8A:50:D1:B7:EB:EE:36:01:B6:40`

## Rotation history

- **2026-12-12** — this key. Replaces every earlier key after the old ones leaked or went missing.
- **2026-12-11** — a key whose certificate was `1F:31:77:C5…36:48`. It never signed a published APK.
- **Published v1.3.1** — signed with `B0:CA:40:52…7F:CA`.
- **Published v1.0.0–v1.1.0** (Your-Files-Android repo) — signed with `9A:F7:DE:32…C8:1C`. That keystore file and its password are in that repo's public git history, which is why it can never be used again.

Because the signing key changed, **every existing install has to be uninstalled and reinstalled once**. Android refuses an update signed with a different key. That is expected, not a bug.

## How CI signs

`.github/workflows/ci.yml` decodes `KEYSTORE_BASE64` to `yourfiles-release.jks` at the repo root and writes `keystore.properties` (storeFile, storePassword, keyAlias, keyPassword) from the other three secrets. `app/build.gradle` reads that file for the release signing config. The pipeline then prints the APK's certificate with apksigner and **fails the build unless the certificate is the one above**.

## Local builds

Copy `keystore.properties.example` to `keystore.properties`, point `storeFile` at your copy of the key, and fill in the passwords. Without that file the release build is unsigned, and an unsigned release APK cannot be installed.

## If the key is lost

Every published APK becomes un-updatable: sideloaded installs fail with a signature mismatch. There is no recovery short of a new applicationId. Keep all copies current.
