export interface EpisodeRecord {
  id: string;
  guid: string;
  episodeNumber: number | null;
  season: number | null;
  title: string;
  description: string;
  pubDate: string;
  pubTimestamp: number;
  duration: string;
  audioUrl: string;
  episodeUrl: string;
  explicit: boolean;
}

export interface ParsedFeed {
  showTitle: string;
  showDescription: string;
  episodes: EpisodeRecord[];
}

export function decodeHtmlEntities(input: string): string {
  return input
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&#(\d+);/g, (_, num) => {
      const code = Number(num);
      return Number.isFinite(code) ? String.fromCodePoint(code) : "";
    })
    .replace(/&#x([0-9a-f]+);/gi, (_, hex) => {
      const code = Number.parseInt(hex, 16);
      return Number.isFinite(code) ? String.fromCodePoint(code) : "";
    });
}

export function stripHtmlToText(html: string): string {
  const decoded = decodeHtmlEntities(html);
  return decoded
    .replace(/<\s*br\s*\/?>/gi, "\n")
    .replace(/<\/\s*p\s*>/gi, "\n\n")
    .replace(/<[^>]+>/g, " ")
    .replace(/[ \t]+\n/g, "\n")
    .replace(/\n[ \t]+/g, "\n")
    .replace(/[ \t]{2,}/g, " ")
    .replace(/\n{3,}/g, "\n\n")
    .trim();
}

function extractTag(block: string, tagName: string): string {
  const escaped = tagName.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const re = new RegExp(`<${escaped}(?:\\s[^>]*)?>([\\s\\S]*?)<\\/${escaped}>`, "i");
  const match = block.match(re);
  return match ? match[1].trim() : "";
}

function extractAttr(block: string, tagName: string, attrName: string): string {
  const re = new RegExp(`<${tagName}\\b[^>]*\\b${attrName}=(["'])(.*?)\\1`, "i");
  const match = block.match(re);
  return match ? decodeHtmlEntities(match[2].trim()) : "";
}

function formatDuration(raw: string): string {
  const clean = raw.trim();
  if (!clean) return "";
  if (/^\d{1,2}:\d{2}(:\d{2})?$/.test(clean)) {
    return clean.startsWith("00:") ? clean.slice(3) : clean;
  }
  const totalSeconds = Number.parseInt(clean, 10);
  if (!Number.isFinite(totalSeconds) || totalSeconds <= 0) return clean;
  const hrs = Math.floor(totalSeconds / 3600);
  const mins = Math.floor((totalSeconds % 3600) / 60);
  const secs = totalSeconds % 60;
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
  }
  return `${mins}:${String(secs).padStart(2, "0")}`;
}

export function parsePodcastRss(xml: string): ParsedFeed {
  const channelHeader = xml.split(/<item\b/i)[0] ?? xml;
  const showTitle = stripHtmlToText(extractTag(channelHeader, "title")) || "OFF TASK Podcast";
  const showDescription =
    stripHtmlToText(extractTag(channelHeader, "description")) ||
    "Three friends, three personalities, and zero guarantee we stay on topic. Hosted by Kody, Kiersten, and Breonna.";

  const itemMatches = xml.match(/<item\b[\s\S]*?<\/item>/gi) ?? [];
  const episodes: EpisodeRecord[] = [];

  for (let i = 0; i < itemMatches.length; i++) {
    const item = itemMatches[i];
    const title = stripHtmlToText(extractTag(item, "title"));
    if (!title) continue;

    const guid = stripHtmlToText(extractTag(item, "guid")) || `rss-item-${i + 1}`;
    const rawDesc =
      extractTag(item, "description") ||
      extractTag(item, "itunes:summary") ||
      extractTag(item, "content:encoded");
    const description = stripHtmlToText(rawDesc);
    const pubDate = stripHtmlToText(extractTag(item, "pubDate"));
    const parsedTime = pubDate ? Date.parse(pubDate) : Number.NaN;
    const pubTimestamp = Number.isFinite(parsedTime) ? parsedTime : 0;
    const episodeUrl = stripHtmlToText(extractTag(item, "link"));
    const audioUrl = extractAttr(item, "enclosure", "url");
    const duration = formatDuration(stripHtmlToText(extractTag(item, "itunes:duration")));
    const epRaw = stripHtmlToText(extractTag(item, "itunes:episode"));
    const seasonRaw = stripHtmlToText(extractTag(item, "itunes:season"));
    const explicitRaw = stripHtmlToText(extractTag(item, "itunes:explicit")).toLowerCase();

    const episodeNumber = /^\d+$/.test(epRaw) ? Number.parseInt(epRaw, 10) : null;
    const season = /^\d+$/.test(seasonRaw) ? Number.parseInt(seasonRaw, 10) : null;

    episodes.push({
      id: guid,
      guid,
      episodeNumber,
      season,
      title,
      description,
      pubDate,
      pubTimestamp,
      duration,
      audioUrl,
      episodeUrl,
      explicit: explicitRaw === "true" || explicitRaw === "yes" || explicitRaw === "explicit",
    });
  }

  episodes.sort((a, b) => b.pubTimestamp - a.pubTimestamp);

  return {
    showTitle,
    showDescription,
    episodes,
  };
}
