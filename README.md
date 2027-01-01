# Litedirt-ai

Static AI model news dashboard with model search, category filters, model context support, an AnTuTu 100K/1M device compatibility matrix, and local AI chat.

## Run the local AI chat

Install [Ollama](https://ollama.com/download), then download the free community model:
```bash
ollama pull dolphin-phi
```

Start Ollama, then launch the app server:
```bash
python3 server.py
```

Open `http://127.0.0.1:8000` and choose **AI Chat**. Chat requests are forwarded only to Ollama on your own computer; no paid API key is needed. The Dolphin model is community-tuned and may respond differently from models with stricter moderation. This app does not train a new model.

## Android app

The app uses Dolphin Phi 2.7B (about 1.6 GB for the default Ollama quantization), a compact community-tuned model, through this server; the model runs on the server, not inside the APK. No paid AI-provider API key is used. A server access token is optional for local use; for a public VPS, use one (or restrict access through a private VPN) to protect the model endpoint:

```bash
export LITEDIRT_API_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
python3 server.py
```

If you configured `LITEDIRT_API_TOKEN`, enter that same token in the Android app or the web chat. If you did not set it, leave the token field blank. Keep the Python server bound to localhost behind the HTTPS reverse proxy; do not expose port 8000 directly.

The Android `1.0.2` APK uses a new package ID so it can be installed alongside earlier APKs without uninstalling them. Previous GitHub Releases stay available. Open the `android/` directory in Android Studio (JDK 17 and Android SDK 35), or build from a shell:

```bash
cd android
./gradlew :app:assembleDebug :app:assembleRelease
```

The installable test APK is `android/app/build/outputs/apk/debug/app-debug.apk`. Pushing a tag like `android-v1.0.0` builds APKs and publishes a GitHub Release. Its debug APK is for testing; the release-variant APK is unsigned and must be signed with your own release key before distribution.
