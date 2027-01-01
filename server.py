import json
import hmac
import os
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
from urllib.parse import urlsplit


ROOT = Path(__file__).resolve().parent
OLLAMA_URL = "http://127.0.0.1:11434"
MODEL = "dolphin-mistral"
API_TOKEN = os.environ.get("LITEDIRT_API_TOKEN", "")
MAX_BODY_SIZE = 256 * 1024
MAX_MESSAGES = 20
MAX_MESSAGE_LENGTH = 8000


class LitedirtHandler(SimpleHTTPRequestHandler):
    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=str(ROOT), **kwargs)

    def send_json(self, status, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def is_authorized(self):
        if not API_TOKEN:
            return True
        provided = self.headers.get("Authorization", "")
        return hmac.compare_digest(provided, f"Bearer {API_TOKEN}")

    def do_GET(self):
        if urlsplit(self.path).path == "/api/status":
            if not self.is_authorized():
                self.send_json(401, {"error": "Valid API token required."})
                return
            try:
                with urlopen(f"{OLLAMA_URL}/api/tags", timeout=3) as response:
                    data = json.loads(response.read())
            except (URLError, TimeoutError, json.JSONDecodeError):
                self.send_json(200, {"available": False, "ready": False})
                return

            if not isinstance(data, dict) or not isinstance(data.get("models"), list):
                self.send_json(200, {"available": False, "ready": False})
                return
            installed = any(
                isinstance(item, dict)
                and isinstance(item.get("name"), str)
                and item["name"].split(":")[0] == MODEL
                for item in data.get("models", [])
            )
            self.send_json(200, {"available": True, "ready": installed, "model": MODEL})
            return

        super().do_GET()

    def do_POST(self):
        if urlsplit(self.path).path != "/api/chat":
            self.send_error(404)
            return
        if not self.is_authorized():
            self.send_json(401, {"error": "Valid API token required."})
            return

        try:
            content_length = int(self.headers.get("Content-Length", "0"))
        except ValueError:
            self.send_json(400, {"error": "Invalid request size."})
            return
        if content_length <= 0 or content_length > MAX_BODY_SIZE:
            self.send_json(413, {"error": "Request is empty or too large."})
            return

        try:
            payload = json.loads(self.rfile.read(content_length))
        except (json.JSONDecodeError, UnicodeDecodeError):
            self.send_json(400, {"error": "Request body must be valid JSON."})
            return

        messages = payload.get("messages") if isinstance(payload, dict) else None
        if not isinstance(messages, list) or not messages or len(messages) > MAX_MESSAGES:
            self.send_json(400, {"error": "Send between 1 and 20 chat messages."})
            return

        clean_messages = [{
            "role": "system",
            "content": (
                "You are a helpful assistant in the Litedirt AI app. Be direct, "
                "and say when you are uncertain. Do not claim to have checked "
                "live news or external sources."
            ),
        }]
        for message in messages:
            if not isinstance(message, dict):
                self.send_json(400, {"error": "Each message must have a role and content."})
                return
            role = message.get("role")
            content = message.get("content")
            if role not in ("user", "assistant") or not isinstance(content, str):
                self.send_json(400, {"error": "Messages must use user or assistant roles."})
                return
            if not content.strip() or len(content) > MAX_MESSAGE_LENGTH:
                self.send_json(400, {"error": "Messages must be non-empty and under 8,000 characters."})
                return
            clean_messages.append({"role": role, "content": content})

        request_body = json.dumps({
            "model": MODEL,
            "messages": clean_messages,
            "stream": False,
        }).encode("utf-8")
        request = Request(
            f"{OLLAMA_URL}/api/chat",
            data=request_body,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        try:
            with urlopen(request, timeout=300) as response:
                result = json.loads(response.read())
        except HTTPError as error:
            try:
                error_payload = json.loads(error.read())
                upstream = (
                    error_payload.get("error", "The model request failed.")
                    if isinstance(error_payload, dict)
                    else "The model request failed."
                )
            except (json.JSONDecodeError, UnicodeDecodeError):
                upstream = "The model request failed."
            self.send_json(502, {"error": upstream})
            return
        except (URLError, TimeoutError):
            self.send_json(
                503,
                {"error": "Can't reach Ollama. Start Ollama and install the model with: ollama pull dolphin-mistral"},
            )
            return
        except (json.JSONDecodeError, UnicodeDecodeError):
            self.send_json(502, {"error": "Ollama returned an invalid response."})
            return

        message = result.get("message") if isinstance(result, dict) else None
        reply = message.get("content") if isinstance(message, dict) else None
        if not isinstance(reply, str) or not reply:
            self.send_json(502, {"error": "Ollama returned no assistant response."})
            return
        self.send_json(200, {"reply": reply, "model": MODEL})


if __name__ == "__main__":
    port = int(os.environ.get("PORT", "8000"))
    server = ThreadingHTTPServer(("127.0.0.1", port), LitedirtHandler)
    print(f"Litedirt AI running at http://127.0.0.1:{port}")
    print("Press Ctrl+C to stop.")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()
