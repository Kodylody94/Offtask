const RSS_URL = "https://anchor.fm/s/10ffab9cc/podcast/rss";

const audioEl = document.getElementById("audio-player");
const playerBadge = document.getElementById("player-badge");
const playerTitle = document.getElementById("player-title");
const playerMeta = document.getElementById("player-meta");
const playerFallbackNote = document.getElementById("player-fallback-note");
const playerExtLink = document.getElementById("player-ext-link");
const episodesList = document.getElementById("episodes-list");
const searchInput = document.getElementById("episode-search");
const toastEl = document.getElementById("toast");

const SPEEDS = [1, 1.25, 1.5, 1.75];
let speedIndex = 0;
let allEpisodes = [];
let transcriptsByEp = {};
let activeEpisodeId = null;
let toastTimer = null;

function showToast(msg) {
  if (!toastEl) return;
  toastEl.textContent = msg;
  toastEl.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.hidden = true;
  }, 2600);
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function highlightText(text, query) {
  const safe = escapeHtml(text);
  if (!query) return safe;
  const escaped = query.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  return safe.replace(new RegExp(`(${escaped})`, "gi"), "<mark>$1</mark>");
}

function formatDate(pubDate) {
  if (!pubDate) return "";
  const d = new Date(pubDate);
  if (Number.isNaN(d.getTime())) return pubDate;
  return d.toLocaleDateString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });
}

function loadEpisodeIntoPlayer(ep, { autoplay = false, seekSeconds = null } = {}) {
  if (!ep) return;
  activeEpisodeId = ep.id;
  const epLabel = ep.episodeNumber ? `EPISODE ${ep.episodeNumber}` : "LATEST EPISODE";
  playerBadge.textContent = autoplay ? `PLAYING · ${epLabel}` : `READY · ${epLabel}`;
  playerTitle.textContent = ep.title;
  const parts = [];
  if (ep.pubDate) parts.push(formatDate(ep.pubDate));
  if (ep.duration) parts.push(ep.duration);
  playerMeta.textContent = parts.join(" · ");

  if (ep.audioUrl) {
    playerFallbackNote.hidden = true;
    audioEl.hidden = false;
    const isSameSrc = audioEl.dataset.epId === ep.id;
    if (!isSameSrc) {
      audioEl.src = ep.audioUrl;
      audioEl.dataset.epId = ep.id;
    }
    const startPlayback = () => {
      if (typeof seekSeconds === "number" && seekSeconds >= 0) {
        audioEl.currentTime = seekSeconds;
      }
      if (autoplay) {
        audioEl.play().catch(() => {});
      }
    };
    if (audioEl.readyState >= 1 && isSameSrc) {
      startPlayback();
    } else {
      audioEl.addEventListener("loadedmetadata", startPlayback, { once: true });
      if (autoplay) {
        audioEl.play().catch(() => {});
      }
    }
  } else {
    audioEl.hidden = true;
    playerFallbackNote.hidden = false;
    playerExtLink.href = ep.episodeUrl || "https://open.spotify.com/show/74NeloOKhEAP54ih0yhEhD";
  }

  if (autoplay) {
    document.getElementById("player-section")?.scrollIntoView({ behavior: "smooth", block: "nearest" });
  }
}

function renderEpisodes(query = "") {
  const q = query.trim().toLowerCase();
  if (!allEpisodes.length) {
    episodesList.innerHTML = `<article class="episode-card"><p>No episodes found right now. Check out our <a href="https://open.spotify.com/show/74NeloOKhEAP54ih0yhEhD" target="_blank" rel="noopener noreferrer">Spotify show page</a>.</p></article>`;
    return;
  }

  const cards = [];

  for (const ep of allEpisodes) {
    const tData = ep.episodeNumber ? transcriptsByEp[String(ep.episodeNumber)] : null;
    const chunks = tData?.chunks || [];
    const highlights = tData?.highlights || [];

    const matchingChunks = q
      ? chunks.filter((c) => c.text.toLowerCase().includes(q))
      : chunks;

    const metaMatch =
      !q ||
      ep.title.toLowerCase().includes(q) ||
      ep.description.toLowerCase().includes(q) ||
      highlights.some((h) => h.label.toLowerCase().includes(q));

    if (q && !metaMatch && matchingChunks.length === 0) {
      continue;
    }

    const epTag = ep.episodeNumber ? `EP ${ep.episodeNumber}` : "EPISODE";
    const highlightHtml = highlights.length
      ? `<div class="highlights-row">${highlights
          .map(
            (h) =>
              `<button type="button" class="highlight-chip" data-play-ep="${escapeHtml(ep.id)}" data-seek="${h.seconds}">▶ ${escapeHtml(h.time)} · ${escapeHtml(h.label)}</button>`,
          )
          .join("")}</div>`
      : "";

    const transcriptHtml = chunks.length
      ? `<details class="transcript-box" ${q && matchingChunks.length > 0 ? "open" : ""}>
          <summary>${
            q && matchingChunks.length > 0
              ? `Transcript matches (${matchingChunks.length} section${matchingChunks.length === 1 ? "" : "s"})`
              : `Read full searchable transcript (${chunks.length} sections)`
          }</summary>
          <div class="transcript-chunks">
            ${(matchingChunks.length ? matchingChunks : chunks)
              .map(
                (c) =>
                  `<div class="transcript-chunk"><button type="button" class="chunk-time" data-play-ep="${escapeHtml(ep.id)}" data-seek="${c.seconds}">${escapeHtml(c.time)}</button>${highlightText(c.text, q)}</div>`,
              )
              .join("")}
          </div>
        </details>`
      : "";

    cards.push(`
      <article class="episode-card">
        <div class="episode-top">
          <div>
            <div class="episode-badges">
              <span class="pill ep-num">${escapeHtml(epTag)}</span>
              ${ep.duration ? `<span class="pill ep-dur">${escapeHtml(ep.duration)}</span>` : ""}
              ${ep.explicit ? `<span class="pill ep-explicit">EXPLICIT</span>` : ""}
            </div>
            <h3>${highlightText(ep.title, q)}</h3>
            <p class="episode-date">${escapeHtml(formatDate(ep.pubDate))}</p>
          </div>
          <button type="button" class="play-ep-btn" data-play-ep="${escapeHtml(ep.id)}">▶ Play</button>
        </div>
        <p class="episode-desc">${highlightText(ep.description, q)}</p>
        ${highlightHtml}
        ${transcriptHtml}
      </article>
    `);
  }

  if (!cards.length) {
    episodesList.innerHTML = `<article class="episode-card"><p>No episodes or transcript lines matched "<strong>${escapeHtml(query)}</strong>". Try searching "teacher", "Goonies", "Clue", or "Colorado".</p></article>`;
    return;
  }

  episodesList.innerHTML = cards.join("");
}

episodesList.addEventListener("click", (ev) => {
  const btn = ev.target.closest("[data-play-ep]");
  if (!btn) return;
  const epId = btn.getAttribute("data-play-ep");
  const seekAttr = btn.getAttribute("data-seek");
  const ep = allEpisodes.find((e) => e.id === epId);
  if (!ep) return;
  const seekSeconds = seekAttr !== null ? Number.parseInt(seekAttr, 10) : null;
  loadEpisodeIntoPlayer(ep, { autoplay: true, seekSeconds });
});

document.getElementById("seek-back-btn")?.addEventListener("click", () => {
  audioEl.currentTime = Math.max(0, (audioEl.currentTime || 0) - 15);
});

document.getElementById("seek-fwd-btn")?.addEventListener("click", () => {
  const dur = Number.isFinite(audioEl.duration) ? audioEl.duration : Infinity;
  audioEl.currentTime = Math.min(dur, (audioEl.currentTime || 0) + 15);
});

const speedBtn = document.getElementById("speed-btn");
speedBtn?.addEventListener("click", () => {
  speedIndex = (speedIndex + 1) % SPEEDS.length;
  const rate = SPEEDS[speedIndex];
  audioEl.playbackRate = rate;
  speedBtn.textContent = `${rate}x`;
});

document.getElementById("copy-rss-btn")?.addEventListener("click", async () => {
  try {
    await navigator.clipboard.writeText(RSS_URL);
    showToast("RSS feed URL copied!");
  } catch {
    window.open(RSS_URL, "_blank", "noopener,noreferrer");
  }
});

document.getElementById("share-hub-btn")?.addEventListener("click", async () => {
  const shareData = {
    title: "OFF TASK Podcast",
    text: "Listen to OFF TASK Podcast with Kody, Kiersten & Breonna — OFF-TASK. ON SUBJECT. Sometimes.",
    url: window.location.href,
  };
  if (navigator.share) {
    try {
      await navigator.share(shareData);
      return;
    } catch {
      // User cancelled or share failed; fall back to clipboard.
    }
  }
  try {
    await navigator.clipboard.writeText(window.location.href);
    showToast("Show link copied — ready to share!");
  } catch {
    showToast(window.location.href);
  }
});

searchInput?.addEventListener("input", () => {
  renderEpisodes(searchInput.value);
});

// Topic Form
const topicForm = document.getElementById("topic-form");
const topicStatus = document.getElementById("topic-status");
const topicSubmitBtn = document.getElementById("topic-submit-btn");

topicForm?.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  topicStatus.textContent = "";
  topicStatus.className = "form-status";

  const formData = new FormData(topicForm);
  const payload = {
    name: String(formData.get("name") || ""),
    city: String(formData.get("city") || ""),
    topic: String(formData.get("topic") || ""),
    website: String(formData.get("website") || ""),
  };

  if (payload.topic.trim().length < 5) {
    topicStatus.textContent = "Drop at least a few words so the crew knows what to talk about!";
    topicStatus.className = "form-status err";
    return;
  }

  topicSubmitBtn.disabled = true;
  topicSubmitBtn.textContent = "Sending…";

  try {
    const res = await fetch("/api/topic", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    });
    const data = await res.json();
    if (!res.ok) {
      throw new Error(data.error || "Could not submit your topic right now.");
    }
    topicForm.reset();
    topicStatus.textContent = data.message || "Topic sent to the crew!";
    topicStatus.className = "form-status ok";
    showToast("Topic sent to Kody, Kiersten & Breonna!");
  } catch (err) {
    topicStatus.textContent = err instanceof Error ? err.message : "Something went wrong. Please try again.";
    topicStatus.className = "form-status err";
  } finally {
    topicSubmitBtn.disabled = false;
    topicSubmitBtn.textContent = "Send to the Hosts →";
  }
});

// Initial data load
async function boot() {
  const [epRes, trRes] = await Promise.allSettled([
    fetch("/api/episodes").then((r) => r.json()),
    fetch("/transcripts.json").then((r) => (r.ok ? r.json() : {})),
  ]);

  if (trRes.status === "fulfilled" && trRes.value && typeof trRes.value === "object") {
    transcriptsByEp = trRes.value;
  }

  if (epRes.status === "fulfilled" && Array.isArray(epRes.value?.episodes)) {
    allEpisodes = epRes.value.episodes;
  }

  renderEpisodes("");
  if (allEpisodes.length > 0 && !activeEpisodeId) {
    loadEpisodeIntoPlayer(allEpisodes[0], { autoplay: false });
  }
}

boot();
