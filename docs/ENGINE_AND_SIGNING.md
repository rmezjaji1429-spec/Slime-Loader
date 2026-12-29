# Slime Loader: engine and release signing

## Current package support

The importer accepts `.bl`, `.bmod`, and `.zip` archives and checks the Bunny Loader package manifest fields used by format version 3: `uid`, `id`, `name`, `version`, and `blVersion`. This is package inspection only. It does not execute JavaScript or C# from the archive and does not install anything into Terraria.

## Local package installation

Validated packages are extracted into the app's private files directory under `files/mods/<uid>`. Extraction rejects absolute paths, parent-directory traversal, suspicious path segments, excessive entry counts, oversized individual files, and archives exceeding the configured uncompressed-size limit. The importer stages extraction before replacing the installed copy. Removing a package from the app removes its private extracted folder.

This is local package management only. The app still does not execute mod scripts, inject code into Terraria, or expose a Terraria API to mods.

## Runtime integration status

A working Terraria runtime is a separate native integration project. It needs a version-specific bridge to the installed game, a controlled mod runtime, asset loading, lifecycle management, and compatibility testing on real devices. The current Android app does not contain that bridge. Do not report a mod as running just because it appears in the library or its switch is on.

The Bunny Loader project is a useful public technical reference for package layout and the Terraria Mobile integration problem. Its source has its own license; this project does not copy its native runtime or claim compatibility with it. Any future reuse or interoperability work must first review the upstream license and preserve required notices.

## Persistent APK signing

The workflow now supports a persistent release key when all four GitHub Actions repository secrets are configured:

- `SLIME_KEYSTORE_BASE64`: Base64-encoded Android keystore file.
- `SLIME_STORE_PASSWORD`: keystore password.
- `SLIME_KEY_ALIAS`: key alias.
- `SLIME_KEY_PASSWORD`: key password.

Add them in the repository's **Settings → Secrets and variables → Actions → New repository secret**. Never put the keystore, passwords, or their encoded contents in the repository, issues, commits, or chat.

Until all four secrets are configured, GitHub Actions intentionally builds a debug APK. Debug builds are not guaranteed to update one another because their signing identity may change between runners. Once a release key is configured, keep it backed up securely: losing it prevents future APKs from updating installations signed with that key.

If an older installed APK was signed with a different key, Android may require one uninstall/reinstall to switch signing identities. After switching to the persistent key, later compatible version updates can install over the existing app while preserving app data.
