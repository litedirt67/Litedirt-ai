const news = [
  {
    category: "models",
    label: "Models",
    title: "Open-source reasoning model reaches 100K context",
    summary: "The new generation brings efficient long-context reasoning to consumer hardware.",
    source: "Model Daily",
    time: "18 min ago",
    visual: "green",
  },
  {
    category: "mobile",
    label: "Mobile",
    title: "One-million AnTuTu devices enter the AI-ready tier",
    summary: "Flagship chips now support full 1M context workloads with quantized local inference.",
    source: "Device Lab",
    time: "42 min ago",
    visual: "dark",
  },
  {
    category: "benchmarks",
    label: "Benchmarks",
    title: "Local inference benchmark chart for 2027",
    summary: "Latency, memory, and token throughput across 100K and 1M context configurations.",
    source: "Litedirt Index",
    time: "2 hours ago",
    visual: "lime",
  },
  {
    category: "models",
    label: "Models",
    title: "Small language models get a multimodal upgrade",
    summary: "Vision and audio support arrive in compact models tuned for edge deployment.",
    source: "AI Wire",
    time: "3 hours ago",
    visual: "peach",
  },
  {
    category: "mobile",
    label: "Mobile",
    title: "100K context becomes practical on mid-range phones",
    summary: "New memory paging reduces RAM pressure on devices scoring above 100K on AnTuTu.",
    source: "Edge Report",
    time: "5 hours ago",
    visual: "blue",
  },
  {
    category: "benchmarks",
    label: "Benchmarks",
    title: "Memory efficiency is the new performance frontier",
    summary: "Leading quantization methods reduce model footprint without major quality loss.",
    source: "Compute Review",
    time: "Yesterday",
    visual: "green",
  },
];

const models = [
  { name: "Litedirt 1M", size: "1M Context", tier: "Flagship", status: "Available" },
  { name: "Litedirt 100K", size: "100K Context", tier: "Mid-range", status: "Available" },
  { name: "LD Mini 32K", size: "32K Context", tier: "Universal", status: "Available" },
  { name: "LD Vision 64K", size: "64K Context", tier: "Mid-range", status: "Beta" },
];

const modelIcon = `<svg viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="12"/><circle cx="24" cy="24" r="4"/><path d="M24 12V7M24 41v-5M12 24H7M41 24h-5M15.5 15.5l-3.5-3.5M36 36l-3.5-3.5M32.5 15.5 36 12M12 36l3.5-3.5"/></svg>`;

function renderNews(items) {
  const grid = document.getElementById("newsGrid");
  grid.innerHTML = items.map((item) => `
    <article class="news-card" data-category="${item.category}">
      <div class="card-visual ${item.visual}">
        <span class="card-category">${item.label}</span>
        <div class="visual-model">${modelIcon}</div>
      </div>
      <div class="card-body">
        <div class="card-meta"><span>${item.time}</span><span>4 min read</span></div>
        <h2>${item.title}</h2>
        <p>${item.summary}</p>
        <div class="card-footer">
          <div class="source"><span class="source-mark">AI</span>${item.source}</div>
          <button class="arrow-button" aria-label="Read ${item.title}">
            <svg viewBox="0 0 24 24"><path d="M5 12h14M13 6l6 6-6 6"/></svg>
          </button>
        </div>
      </div>
    </article>
  `).join("");

  document.querySelectorAll(".arrow-button").forEach((button) => {
    button.addEventListener("click", () => showToast("Story opened"));
  });
}

function renderModels() {
  document.getElementById("modelTable").innerHTML = `
    <div class="model-row header"><span>Model</span><span>Context</span><span>Device tier</span><span>Status</span></div>
    ${models.map((model) => `
      <div class="model-row">
        <div class="model-name"><span class="model-icon">${model.name.split(" ").map(word => word[0]).join("").slice(0, 2)}</span>${model.name}</div>
        <span>${model.size}</span>
        <span>${model.tier}</span>
        <span class="tag ${model.status === "Beta" ? "orange" : ""}">${model.status}</span>
      </div>
    `).join("")}
  `;
}

function renderDevices() {
  document.getElementById("deviceGrid").innerHTML = `
    <article class="device-card">
      <div class="device-tier"><h2>Entry device</h2><span class="score">100K+ AnTuTu</span></div>
      <p>Baseline support for small models and efficient 100K context workloads.</p>
      <div class="support-list">
        <div class="support-item"><span>LD Mini 32K</span><strong>Recommended</strong></div>
        <div class="support-item"><span>LD 100K</span><strong>Supported</strong></div>
        <div class="support-item"><span>LD 1M</span><strong>Not recommended</strong></div>
      </div>
    </article>
    <article class="device-card featured">
      <div class="device-tier"><h2>Flagship device</h2><span class="score">1M+ AnTuTu</span></div>
      <p>Full on-device support for high-context and flagship model workloads.</p>
      <div class="support-list">
        <div class="support-item"><span>LD 100K</span><strong>Excellent</strong></div>
        <div class="support-item"><span>LD 1M</span><strong>Supported</strong></div>
        <div class="support-item"><span>LD Vision 64K</span><strong>Beta</strong></div>
      </div>
    </article>
  `;
}

function showToast(message) {
  const toast = document.getElementById("toast");
  toast.textContent = message;
  toast.classList.add("show");
  window.clearTimeout(showToast.timer);
  showToast.timer = window.setTimeout(() => toast.classList.remove("show"), 1800);
}

renderNews(news);
renderModels();
renderDevices();

document.querySelectorAll(".nav-item").forEach((item) => {
  item.addEventListener("click", () => {
    document.querySelectorAll(".nav-item").forEach((nav) => nav.classList.remove("active"));
    item.classList.add("active");
    document.querySelectorAll(".view").forEach((view) => view.classList.remove("active"));
    document.getElementById(`${item.dataset.view}View`).classList.add("active");
    document.querySelector(".sidebar").classList.remove("open");
  });
});

document.querySelectorAll(".filter").forEach((filter) => {
  filter.addEventListener("click", () => {
    document.querySelectorAll(".filter").forEach((button) => button.classList.remove("active"));
    filter.classList.add("active");
    const items = filter.dataset.filter === "all"
      ? news
      : news.filter((item) => item.category === filter.dataset.filter);
    renderNews(items);
  });
});

document.getElementById("searchInput").addEventListener("input", (event) => {
  const query = event.target.value.trim().toLowerCase();
  const filtered = news.filter((item) =>
    `${item.title} ${item.summary} ${item.source} ${item.label}`.toLowerCase().includes(query)
  );
  renderNews(filtered);
});

document.getElementById("refreshNews").addEventListener("click", (event) => {
  const button = event.currentTarget;
  button.classList.add("loading");
  button.disabled = true;
  window.setTimeout(() => {
    button.classList.remove("loading");
    button.disabled = false;
    showToast("News feed refreshed");
  }, 700);
});

document.querySelector(".mobile-menu").addEventListener("click", () => {
  document.querySelector(".sidebar").classList.toggle("open");
});

document.addEventListener("keydown", (event) => {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
    event.preventDefault();
    document.getElementById("searchInput").focus();
  }
});

const chatForm = document.getElementById("chatForm");
const chatInput = document.getElementById("chatInput");
const chatMessages = document.getElementById("chatMessages");
const sendButton = document.getElementById("sendMessage");
const modelStatus = document.getElementById("modelStatus");
const apiTokenInput = document.getElementById("apiToken");
const welcomeMarkup = chatMessages.innerHTML;
const chatHistory = [];
apiTokenInput.value = sessionStorage.getItem("litedirtApiToken") || "";

function apiHeaders(includeJson = false) {
  const headers = includeJson ? { "Content-Type": "application/json" } : {};
  const token = apiTokenInput.value.trim();
  if (token) headers.Authorization = `Bearer ${token}`;
  return headers;
}

function bindSuggestions() {
  document.querySelectorAll(".suggestion").forEach((button) => {
    button.addEventListener("click", () => {
      chatInput.value = button.textContent;
      sendButton.disabled = false;
      chatForm.requestSubmit();
    });
  });
}

function appendChatMessage(role, text) {
  const message = document.createElement("div");
  message.className = `chat-message ${role}`;
  const label = document.createElement("span");
  label.className = "chat-role";
  label.textContent = role === "user" ? "You" : "Dolphin Mistral";
  const content = document.createElement("p");
  content.textContent = text;
  message.append(label, content);
  chatMessages.append(message);
  chatMessages.scrollTop = chatMessages.scrollHeight;
  return message;
}

async function checkLocalModel() {
  try {
    const response = await fetch("/api/status", { headers: apiHeaders() });
    if (response.status === 401) {
      modelStatus.classList.remove("ready");
      modelStatus.innerHTML = '<span class="status-dot"></span>Enter server token';
      return;
    }
    if (!response.ok) throw new Error("Status check failed");
    const result = await response.json();
    modelStatus.classList.toggle("ready", result.ready);
    const label = result.ready ? "Model ready" : result.available ? "Install model" : "Start Ollama";
    modelStatus.innerHTML = `<span class="status-dot"></span>${label}`;
  } catch {
    modelStatus.classList.remove("ready");
    modelStatus.innerHTML = '<span class="status-dot"></span>Start local server';
  }
}

chatInput.addEventListener("input", () => {
  sendButton.disabled = chatInput.value.trim().length === 0;
  chatInput.style.height = "auto";
  chatInput.style.height = `${Math.min(chatInput.scrollHeight, 160)}px`;
});

chatInput.addEventListener("keydown", (event) => {
  if (event.key === "Enter" && !event.shiftKey) {
    event.preventDefault();
    if (!sendButton.disabled) chatForm.requestSubmit();
  }
});

chatForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const prompt = chatInput.value.trim();
  if (!prompt || sendButton.disabled) return;

  chatMessages.querySelector(".chat-welcome")?.remove();
  appendChatMessage("user", prompt);
  chatHistory.push({ role: "user", content: prompt });
  chatInput.value = "";
  chatInput.style.height = "auto";
  sendButton.disabled = true;
  sendButton.classList.add("busy");
  const pending = appendChatMessage("assistant", "Thinking…");

  try {
    const response = await fetch("/api/chat", {
      method: "POST",
      headers: apiHeaders(true),
      body: JSON.stringify({ messages: chatHistory.slice(-20) }),
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "The local model request failed.");
    pending.querySelector("p").textContent = result.reply;
    chatHistory.push({ role: "assistant", content: result.reply });
  } catch (error) {
    pending.querySelector("p").textContent = error.message;
    pending.classList.add("chat-error");
  } finally {
    sendButton.classList.remove("busy");
    sendButton.disabled = chatInput.value.trim().length === 0;
    chatMessages.scrollTop = chatMessages.scrollHeight;
    checkLocalModel();
  }
});

apiTokenInput.addEventListener("change", () => {
  sessionStorage.setItem("litedirtApiToken", apiTokenInput.value.trim());
  checkLocalModel();
});

document.getElementById("clearChat").addEventListener("click", () => {
  chatHistory.length = 0;
  chatMessages.innerHTML = welcomeMarkup;
  bindSuggestions();
  chatInput.value = "";
  sendButton.disabled = true;
  checkLocalModel();
});

bindSuggestions();
checkLocalModel();
