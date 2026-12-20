import test from "node:test";
import assert from "node:assert/strict";
import { decodeHtmlEntities, parsePodcastRss, stripHtmlToText } from "../src/rss.ts";
import { forwardTopicToWebhook, validateTopicPayload } from "../src/topics.ts";

const SAMPLE_RSS = `<?xml version="1.0" encoding="UTF-8"?>
<rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd" version="2.0">
  <channel>
    <title><![CDATA[OFF TASK Podcast]]></title>
    <description><![CDATA[The group chat out loud &amp; unfiltered.]]></description>
    <item>
      <title><![CDATA[How did we get here?]]></title>
      <description><![CDATA[<p>Three friends &amp; no guarantees.</p><p>It&#39;s OFF TASK.</p>]]></description>
      <link>https://podcasters.spotify.com/pod/show/kody-loper4/episodes/How-did-we-get-here-e3u48it</link>
      <guid isPermaLink="false">ep1-guid</guid>
      <pubDate>Sat, 12 Dec 2026 20:44:50 GMT</pubDate>
      <enclosure url="https://anchor.fm/s/10ffab9cc/podcast/play/1/ep1.mp3" length="12345" type="audio/mpeg" />
      <itunes:duration>00:17:57</itunes:duration>
      <itunes:episode>1</itunes:episode>
      <itunes:season>1</itunes:season>
      <itunes:explicit>true</itunes:explicit>
    </item>
    <item>
      <title><![CDATA[We Had a Topic… Allegedly]]></title>
      <description><![CDATA[<p>Mr. Green from Clue &amp; tangents.</p>]]></description>
      <link>https://podcasters.spotify.com/pod/show/kody-loper4/episodes/We-Had-a-Topic-Allegedly-e3u8o53</link>
      <guid isPermaLink="false">ep2-guid</guid>
      <pubDate>Tue, 15 Dec 2026 00:15:43 GMT</pubDate>
      <enclosure url="https://anchor.fm/s/10ffab9cc/podcast/play/2/ep2.mp3" length="23456" type="audio/mpeg" />
      <itunes:duration>1529</itunes:duration>
      <itunes:episode>2</itunes:episode>
      <itunes:season>1</itunes:season>
      <itunes:explicit>Yes</itunes:explicit>
    </item>
  </channel>
</rss>`;

test("decodeHtmlEntities decodes named and numeric entities", () => {
  assert.equal(decodeHtmlEntities("It&#39;s &amp; &quot;good&quot;"), `It's & "good"`);
});

test("stripHtmlToText converts paragraphs and strips tags cleanly", () => {
  assert.equal(stripHtmlToText("<p>Hello <b>world</b></p><p>Next line</p>"), "Hello world\n\nNext line");
});

test("parsePodcastRss sorts newest first and normalizes fields", () => {
  const parsed = parsePodcastRss(SAMPLE_RSS);
  assert.equal(parsed.showTitle, "OFF TASK Podcast");
  assert.equal(parsed.showDescription, "The group chat out loud & unfiltered.");
  assert.equal(parsed.episodes.length, 2);

  const [ep2, ep1] = parsed.episodes;
  assert.equal(ep2.episodeNumber, 2);
  assert.equal(ep2.title, "We Had a Topic… Allegedly");
  assert.equal(ep2.duration, "25:29");
  assert.equal(ep2.explicit, true);
  assert.equal(ep2.audioUrl, "https://anchor.fm/s/10ffab9cc/podcast/play/2/ep2.mp3");

  assert.equal(ep1.episodeNumber, 1);
  assert.equal(ep1.duration, "17:57");
  assert.equal(ep1.description, "Three friends & no guarantees.\n\nIt's OFF TASK.");
});

test("validateTopicPayload accepts valid topic and defaults empty name", () => {
  const res = validateTopicPayload({ topic: "  Talk about wild school fundraisers!  ", city: "Laurel, MS" });
  assert.equal(res.ok, true);
  if (res.ok) {
    assert.equal(res.data.isBot, false);
    assert.equal(res.data.name, "Anonymous Listener");
    assert.equal(res.data.city, "Laurel, MS");
    assert.equal(res.data.topic, "Talk about wild school fundraisers!");
  }
});

test("validateTopicPayload rejects short topics and flags honeypot bots", () => {
  const bad = validateTopicPayload({ topic: "hi" });
  assert.equal(bad.ok, false);

  const bot = validateTopicPayload({ topic: "Buy cheap crypto now", website: "http://spam.invalid" });
  assert.equal(bot.ok, true);
  if (bot.ok) {
    assert.equal(bot.data.isBot, true);
  }
});

test("forwardTopicToWebhook skips when unset and posts JSON when configured", async () => {
  const rec = {
    id: "topic-123",
    name: "Kody",
    city: "Laurel, MS",
    topic: "Best road trip snacks",
    submittedAt: "2026-12-20T18:50:00Z",
  };
  assert.equal(await forwardTopicToWebhook(undefined, rec), false);

  let capturedUrl = "";
  let capturedBody = "";
  const mockFetch = async (url, init) => {
    capturedUrl = String(url);
    capturedBody = String(init?.body || "");
    return new Response("ok", { status: 200 });
  };
  assert.equal(await forwardTopicToWebhook("https://hooks.example.test/abc", rec, mockFetch), true);
  assert.equal(capturedUrl, "https://hooks.example.test/abc");
  assert.deepEqual(JSON.parse(capturedBody), rec);
});
