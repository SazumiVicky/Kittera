<p align="center">
  <img src="docs/cats.svg" alt="The four Kittera cats" width="720">
</p>

<h1 align="center">Kittera</h1>

<p align="center">Post photos and videos to your WhatsApp status the way you shot them.</p>

<p align="center">
  <a href="https://github.com/SazumiVicky/Kittera/releases/latest"><b>Download the latest APK</b></a>
</p>

WhatsApp usually squeezes your media when you post it from the gallery. Kittera takes another route. You upload the file from the app, a WhatsApp bot sends it back to you in full quality, and you forward that message to your status.

## How to use it

You need Android 7.0 or newer, and WhatsApp or WhatsApp Business.

1. Download the APK from the [latest release](https://github.com/SazumiVicky/Kittera/releases/latest) and open it. Android will ask you to allow installs from your browser the first time.
2. Open Kittera, tap **Choose photo or video**, then tap **Upload in HD**.
3. Tap **Get it on WhatsApp**. The chat opens with your code already typed, so just send it.
4. Hold the file the bot sends back, tap **Forward**, and pick **My status**.

Files can be up to 64 MB. A code works for 10 minutes. Formats that WhatsApp can't use are converted on your phone at their original resolution.

If Android refuses to install a new version over the old one, uninstall the old one first. Your upload history on the phone goes with it.

## Is it safe

You don't have to take our word for it. Everything below can be checked in this repository.

| What we say | Where to check |
| --- | --- |
| The app can't browse your gallery, contacts, location, camera or microphone. It only opens the file you pick. | The permissions in [AndroidManifest.xml](android/app/src/main/AndroidManifest.xml) |
| There are no ads, trackers or analytics. | The dependencies in [build.gradle.kts](android/app/build.gradle.kts) |
| Uploads always use HTTPS. Plain HTTP is turned off. | `usesCleartextTraffic` in [AndroidManifest.xml](android/app/src/main/AndroidManifest.xml) |
| Your file is deleted from the server after it is sent, or after about 10 minutes if you never use the code. | [store.js](server/src/store.js) and [bot.js](server/src/bot.js) |
| Codes, phone numbers and messages are not written to the server logs. | [index.js](server/src/index.js) and [bot.js](server/src/bot.js) |
| The APK is built from this code by GitHub, not on someone's laptop. | [build.yml](.github/workflows/build.yml) and the [Actions tab](https://github.com/SazumiVicky/Kittera/actions) |

The installed app asks for internet access, network state and wake lock. The last one comes from the video library. None of them show a permission prompt.

To make sure your download wasn't changed along the way, compare its SHA-256 with the one GitHub shows next to the APK on the release page.

```
sha256sum kittera-v1.4.0.apk
```

On Windows, use `certutil -hashfile kittera-v1.4.0.apk SHA256`.

There are limits you should know about. Your file is readable by the server for the short time it stays there, so don't upload anything you wouldn't send through a chat bot. The bot also sees the number you message it from, just like any WhatsApp chat. Kittera has not been through an outside security audit.

Found a problem or need help? Write to [root@sazu.me](mailto:root@sazu.me).

## For developers

The rest of this page is for people who want to build on Kittera or run their own copy.

| Folder | What's inside |
| --- | --- |
| `android` | The app, written in Kotlin with Jetpack Compose |
| `server` | The upload API and the WhatsApp bot, written in Node.js with Fastify and Baileys |
| `.github/workflows` | The automatic builds |

### Build the app

You need JDK 17, Gradle 9.9.4 and Android SDK 37.2. The fonts are not stored in the repository, so download them once.

```
mkdir -p android/app/src/main/res/font
curl -fL -o android/app/src/main/res/font/bricolage.ttf "https://raw.githubusercontent.com/google/fonts/main/ofl/bricolagegrotesque/BricolageGrotesque%5Bopsz%2Cwdth%2Cwght%5D.ttf"
curl -fL -o android/app/src/main/res/font/instrument_sans.ttf "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/InstrumentSans%5Bwdth%2Cwght%5D.ttf"
```

Point the app at your own server and build it.

```
cd android
export SAZUMI_API_URL=https://your-server.example.com
gradle assembleRelease
```

The APK ends up in `android/app/build/outputs/apk/release`. The version number lives in `android/gradle.properties`.

### Run the server

Use a separate WhatsApp number for the bot. It connects in an unofficial way, so WhatsApp may block that number.

The steps below are for Northflank, but any host that runs Docker will do.

1. Create a **Combined service** from your fork. Choose **Dockerfile**, with `/server` as the build context and `/server/Dockerfile` as the file.
2. Add these variables. The bot number needs its country code and no plus sign.

   ```
   PORT=3000
   SAZUMI_BOT_NUMBER=6281234567890
   SAZUMI_SESSION_DIR=/data/session
   SAZUMI_MAX_MB=64
   ```

3. Open port `3000` over HTTP with public access, and add a health check on `/health`.
4. Keep it at one instance, with at least 1 GB of ephemeral storage. A WhatsApp session can't be shared between two.
5. Mount a volume at `/data`. Without it you have to link the bot again after every restart.
6. Find the line that starts with `PAIRING CODE` in the logs. On the bot phone, open **Linked devices**, choose **Link with phone number instead**, and type the code. If the codes run out, the logs show a QR code. Restart the service to get new codes.

When `/health` says `online`, the bot is ready.

### Release from GitHub

Every push to `main` or `app` builds an APK and publishes it as a release. Use `app` when only the app changed, so a server that deploys from `main` stays up.

In a fork, open **Settings**, then **Secrets and variables**, then **Actions**, and add a variable called `SAZUMI_API_URL` with your server address. Otherwise your build will talk to our server.

Without a signing key, each build gets a temporary one and can't update an older install. To sign with your own key, add these secrets.

| Secret | Value |
| --- | --- |
| `SAZUMI_KEYSTORE_PASSWORD` | Keystore password, at least 6 characters |
| `SAZUMI_KEY_ALIAS` | Key name, for example `kittera` |
| `SAZUMI_KEY_PASSWORD` | Key password, at least 6 characters |
| `SAZUMI_KEYSTORE_BASE64` | The keystore itself, from the steps below |

1. Make the repository private. The keystore workflow refuses to run on a public one.
2. Run **Create keystore** from the Actions tab and download the `kittera-keystore` artifact.
3. Copy the text in `SAZUMI_KEYSTORE_BASE64.txt` into the last secret.
4. Keep `kittera.jks` and the passwords somewhere safe. If you lose them, installed apps can't be updated.
5. Delete the artifact before you make the repository public again.

---

Made by Viki at PT Sazumi Cloud Inc. Not affiliated with WhatsApp or Meta.
