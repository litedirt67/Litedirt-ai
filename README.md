# Litedirt-ai

Static AI model news dashboard with model search, category filters, model context support, an AnTuTu 100K/1M device compatibility matrix, and local AI chat.

## Run the local AI chat

Install [Ollama](https://ollama.com/download), then download the free community model:
```bash
ollama pull dolphin-mistral
```

Start Ollama, then launch the app server:
```bash
python3 server.py
```

Open `http://127.0.0.1:8000` and choose **AI Chat**. Chat requests are forwarded only to Ollama on your own computer; no paid API key is needed. The Dolphin model is community-tuned and may respond differently from models with stricter moderation. This app does not train a new model.

## Android app

The native Android client connects to this server; the model runs on the server, not on the phone. For a remote server, place it behind an HTTPS reverse proxy and set an API token before starting the Python server:

```bash
export LITEDIRT_API_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(32))')"
python3 server.py
```

In the Android app, enter the HTTPS base URL and the same token. Keep the Python server bound to localhost behind the reverse proxy; do not expose port 8000 directly. In the web chat, enter the token in the **Server token** field.

Open the `android/` directory in Android Studio (JDK 17 and Android SDK 35), or build from a shell:

```bash
cd android
./gradlew :app:assembleDebug :app:assembleRelease
```

The installable test APK is `android/app/build/outputs/apk/debug/app-debug.apk`. Pushing a tag like `android-v1.0.0` builds APKs and publishes a GitHub Release. Its debug APK is for testing; the release-variant APK is unsigned and must be signed with your own release key before distribution.
