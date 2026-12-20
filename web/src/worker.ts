import { FALLBACK_FEED, SHOW_COVER_URL, SHOW_LINKS } from "./data/episodes-fallback";
import { parsePodcastRss } from "./rss";
import { forwardTopicToWebhook, validateTopicPayload } from "./topics";

const MAX_RSS_BYTES = 2 * 1024 * 1024;
const MAX_TOPIC_BODY_BYTES = 8 * 1024;
const RSS_CACHE_SECONDS = 600;

const SECURITY_HEADERS: Record<string, string> = {
  "X-Content-Type-Options": "nosniff",
  "Referrer-Policy": "strict-origin-when-cross-origin",
  "X-Frame-Options": "DENY",
};

function withSecurityHeaders(response: Response): Response {
  const headers = new Headers(response.headers);
  for (const [k, v] of Object.entries(SECURITY_HEADERS)) {
    headers.set(k, v);
  }
  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers,
  });
}

function jsonResponse(body: unknown, status = 200, extraHeaders: Record<string, string> = {}): Response {
  return withSecurityHeaders(
    new Response(JSON.stringify(body), {
      status,
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        ...extraHeaders,
      },
    }),
  );
}

async function readBoundedText(response: Response, maxBytes: number): Promise<string> {
  const reader = response.body?.getReader();
  if (!reader) return "";
  const chunks: Uint8Array[] = [];
  let total = 0;
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    if (!value) continue;
    total += value.byteLength;
    if (total > maxBytes) {
      await reader.cancel();
      throw new Error(`Payload exceeded ${maxBytes} bytes`);
    }
    chunks.push(value);
  }
  const merged = new Uint8Array(total);
  let offset = 0;
  for (const chunk of chunks) {
    merged.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return new TextDecoder().decode(merged);
}

async function handleEpisodes(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
  const cache = caches.default;
  const cacheKey = new Request(new URL("/api/episodes?v=1", request.url).toString(), { method: "GET" });
  const cached = await cache.match(cacheKey);
  if (cached) {
    return withSecurityHeaders(cached);
  }

  const rssUrl = env.RSS_FEED_URL || SHOW_LINKS.rss;
  let feed = FALLBACK_FEED;
  let source: "live-rss" | "fallback" = "fallback";

  try {
    const upstream = await fetch(rssUrl, {
      headers: {
        "User-Agent": "OffTaskPodcastHub/1.0 (+https://offtask-podcast.kody-loper.workers.dev)",
        Accept: "application/rss+xml, application/xml, text/xml;q=0.9, */*;q=0.8",
      },
    });
    if (upstream.ok) {
      const xml = await readBoundedText(upstream, MAX_RSS_BYTES);
      const parsed = parsePodcastRss(xml);
      if (parsed.episodes.length > 0) {
        feed = parsed;
        source = "live-rss";
      }
    } else {
      console.warn(JSON.stringify({ event: "rss_upstream_non_ok", status: upstream.status }));
    }
  } catch (err) {
    console.error(
      JSON.stringify({
        event: "rss_fetch_failed",
        message: err instanceof Error ? err.message : String(err),
      }),
    );
  }

  const response = jsonResponse(
    {
      showTitle: feed.showTitle,
      showDescription: feed.showDescription,
      links: SHOW_LINKS,
      episodes: feed.episodes,
      source,
      fetchedAt: new Date().toISOString(),
    },
    200,
    {
      "Cache-Control": `public, max-age=${RSS_CACHE_SECONDS}, stale-while-revalidate=300`,
    },
  );

  if (source === "live-rss") {
    ctx.waitUntil(cache.put(cacheKey, response.clone()));
  }

  return response;
}

async function handleCover(request: Request, ctx: ExecutionContext): Promise<Response> {
  const cache = caches.default;
  const cacheKey = new Request(new URL("/cover.jpg?v=1", request.url).toString(), { method: "GET" });
  const cached = await cache.match(cacheKey);
  if (cached) {
    return withSecurityHeaders(cached);
  }

  const upstream = await fetch(SHOW_COVER_URL);
  if (!upstream.ok) {
    return new Response("Cover unavailable", { status: 502 });
  }
  const response = withSecurityHeaders(
    new Response(upstream.body, {
      status: 200,
      headers: {
        "Content-Type": upstream.headers.get("Content-Type") || "image/jpeg",
        "Cache-Control": "public, max-age=86400",
      },
    }),
  );
  ctx.waitUntil(cache.put(cacheKey, response.clone()));
  return response;
}

async function handleTopicSubmit(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
  if (request.method !== "POST") {
    return jsonResponse({ error: "Method not allowed" }, 405, { Allow: "POST" });
  }

  let parsedBody: unknown;
  try {
    const rawText = await readBoundedText(request, MAX_TOPIC_BODY_BYTES);
    parsedBody = JSON.parse(rawText);
  } catch {
    return jsonResponse({ error: "Invalid JSON payload." }, 400);
  }

  const validated = validateTopicPayload(parsedBody);
  if (!validated.ok) {
    return jsonResponse({ error: validated.error }, 400);
  }

  if (validated.data.isBot) {
    return jsonResponse({ ok: true, id: "accepted" }, 201);
  }

  const id = crypto.randomUUID();
  const submittedAt = new Date().toISOString();
  const record = {
    id,
    name: validated.data.name,
    city: validated.data.city,
    topic: validated.data.topic,
    submittedAt,
  };

  if (env.OFFTASK_TOPICS) {
    await env.OFFTASK_TOPICS.put(`topic:${submittedAt}:${id}`, JSON.stringify(record));
  }

  if (env.TOPIC_WEBHOOK_URL) {
    ctx.waitUntil(forwardTopicToWebhook(env.TOPIC_WEBHOOK_URL, record));
  }

  console.log(JSON.stringify({ event: "topic_submitted", id, hasCity: Boolean(record.city), hasWebhook: Boolean(env.TOPIC_WEBHOOK_URL) }));

  return jsonResponse(
    {
      ok: true,
      id,
      message: "Topic dropped in the group chat! Kody, Kiersten, and Breonna will see it for an upcoming episode.",
    },
    201,
  );
}

function handleRobots(siteUrl: string): Response {
  return withSecurityHeaders(
    new Response(`User-agent: *\nAllow: /\nSitemap: ${siteUrl}/sitemap.xml\n`, {
      status: 200,
      headers: {
        "Content-Type": "text/plain; charset=utf-8",
        "Cache-Control": "public, max-age=3600",
      },
    }),
  );
}

function handleSitemap(siteUrl: string): Response {
  const today = new Date().toISOString().slice(0, 10);
  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
  <url>
    <loc>${siteUrl}/</loc>
    <lastmod>${today}</lastmod>
    <changefreq>weekly</changefreq>
    <priority>1.0</priority>
  </url>
</urlset>`;
  return withSecurityHeaders(
    new Response(xml, {
      status: 200,
      headers: {
        "Content-Type": "application/xml; charset=utf-8",
        "Cache-Control": "public, max-age=3600",
      },
    }),
  );
}

export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const url = new URL(request.url);
    const siteUrl = (env.SITE_URL || url.origin).replace(/\/+$/, "");

    if (url.pathname === "/api/episodes" && request.method === "GET") {
      return handleEpisodes(request, env, ctx);
    }

    if (url.pathname === "/api/topic") {
      return handleTopicSubmit(request, env, ctx);
    }

    if (url.pathname === "/cover.jpg" && request.method === "GET") {
      return handleCover(request, ctx);
    }

    if (url.pathname === "/robots.txt") {
      return handleRobots(siteUrl);
    }

    if (url.pathname === "/sitemap.xml") {
      return handleSitemap(siteUrl);
    }

    const assetResponse = await env.ASSETS.fetch(request);
    return withSecurityHeaders(assetResponse);
  },
} satisfies ExportedHandler<Env>;
