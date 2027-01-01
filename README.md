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
