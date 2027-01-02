# Signing the APK

Android installs an update only if it has the same signature as the installed app. Without a fixed key, every GitHub build gets a new random debug key, so a new APK fails with **"App not installed"** over an older one.

Create one key and keep it. Do this once, on your computer.

## 1. Create the key

```bash
keytool -genkeypair -v -keystore ironascent.jks -alias ironascent \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=IRON ASCENT"
```

Keep `ironascent.jks` and its password in a safe place outside this repository. If you lose them, you cannot update the installed app.

## 2. Add two repository secrets

With the [GitHub CLI](https://cli.github.com/), from the repository folder:

```bash
base64 -w0 ironascent.jks | gh secret set SIGNING_KEYSTORE_BASE64
gh secret set SIGNING_PASSWORD
```

On macOS, use `base64 -i ironascent.jks`. You can also add them in **Settings > Secrets and variables > Actions**.

## 3. Publish a version

Increase `versionCode` and `versionName` in `app/build.gradle`, then push a tag:

```bash
git tag v3.1.0
git push origin v3.1.0
```

The workflow tests the app, builds the signed APK and adds it to the **Releases** page.

## The first signed version

Phones that have an older debug build must uninstall it once, which deletes its data. Save a backup in the profile screen first, then restore it in the new version.
