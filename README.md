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

The Android app runs Dolphin 2.6 Phi-2 Q4 on-device with llama.cpp. On first launch, tap **Download model**; the roughly 1.79 GB GGUF is downloaded directly to private app storage, then inference works offline. No VPS, Ollama service, or paid AI API key is required. Allow about 2 GB of free phone storage and enough RAM for local inference.

The Android `1.0.3` APK has its own package ID, so install it alongside earlier releases without uninstalling them; previous GitHub releases remain available. It requires Android 13+ and supports arm64 and x86_64. To build locally, initialize the llama.cpp submodule and use JDK 17, Android SDK 36, NDK 29, and CMake 3.31.6:

```bash
git submodule update --init --recursive
cd android
./gradlew :app:assembleDebug :app:assembleRelease
```

The installable test APK is `android/app/build/outputs/apk/debug/app-debug.apk`. Pushing a tag like `android-v1.0.3` builds APKs and publishes a GitHub Release. The debug APK is for testing; the release-variant APK is unsigned and must be signed with your own release key before distribution.
