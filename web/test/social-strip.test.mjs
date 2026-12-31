import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { SHOW_LINKS } from "../src/data/episodes-fallback.ts";

const html = readFileSync(new URL("../public/index.html", import.meta.url), "utf8");
const expected = {
  facebook: "https://www.facebook.com/profile.php?id=1411602608705828",
  linktree: "https://linktr.ee/offtaskpodcastcrew",
  instagram: "https://www.instagram.com/offtaskpodcastcrew2026/",
  tiktok: "https://www.tiktok.com/@offtaskpodcastcrew",
  youtube: "https://www.youtube.com/@offtaskpodcastcrew",
};

test("public social strip contains official social links with safe external navigation", () => {
  const strip = html.match(/<div class="social-strip">([\s\S]*?)<\/div>/)?.[1];
  assert.ok(strip);
  for (const [name, url] of Object.entries(expected)) {
    assert.equal(SHOW_LINKS[name], url);
    const anchor = [...strip.matchAll(/<a\b[^>]*>/g)].find(([tag]) => tag.includes(`href="${url}"`));
    assert.ok(anchor, `${name} social anchor missing`);
    assert.match(anchor[0], /target="_blank"/);
    assert.match(anchor[0], /rel="noopener noreferrer"/);
  }
  assert.match(strip, /href="#drop-topic"/);
  assert.match(strip, /id="share-hub-btn"/);
});

test("structured data includes social links while preserving canonical podcast feed and listings", () => {
  const raw = html.match(/<script type="application\/ld\+json">([\s\S]*?)<\/script>/)?.[1];
  assert.ok(raw);
  const metadata = JSON.parse(raw);
  assert.equal(metadata["@type"], "PodcastSeries");
  assert.equal(metadata.webFeed, SHOW_LINKS.rss);
  for (const url of [...Object.values(expected), SHOW_LINKS.spotify, SHOW_LINKS.amazon, SHOW_LINKS.pocketcasts]) {
    assert.ok(metadata.sameAs.includes(url), `${url} missing from sameAs`);
  }
  assert.match(html, /id="episode-search"/);
  assert.match(html, /id="drop-topic"/);
});
