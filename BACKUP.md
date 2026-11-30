# Setting up Google Drive backup (one time, ~15 minutes)

File backups (Me → Backup → Export) work without any of this. Automatic
Drive backups need Google to know your app, which is free:

1. Go to <https://console.cloud.google.com/>, create a project named **Gati**.
2. **APIs & Services → Library** → enable **Google Drive API**.
3. **APIs & Services → OAuth consent screen** → External, app name *Gati*,
   your email; add the scope `.../auth/drive.appdata`; add yourself as a test user.
4. Get your signing fingerprint:
   ```bash
   # release key (if you made one):
   keytool -list -v -keystore release.jks -alias gati | grep SHA1
   # debug key (used when there is no keystore.properties):
   keytool -list -v -keystore ~/.android/debug.keystore -storepass android | grep SHA1
   ```
5. **Credentials → Create credentials → OAuth client ID → Android**:
   package `com.masabinhok.gati` (and a second one for `com.masabinhok.gati.debug`
   if you use debug builds) and the SHA-1 from step 4.
6. In Gati: Me → Backup → set a passphrase → **Back up to Drive now** →
   pick your Google account → allow. Weekly backups then run on Wi-Fi.

Backups go to Drive's hidden *app data* folder (not visible in your files),
encrypted with your passphrase (PBKDF2 + AES-256-GCM). Lose the passphrase and
nobody, including you, can open them.
