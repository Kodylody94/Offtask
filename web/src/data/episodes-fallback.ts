import type { ParsedFeed } from "../rss";

export const SHOW_COVER_URL =
  "https://d3t3ozftmdmh3i.cloudfront.net/staging/podcast_uploaded_nologo/45530571/45530571-1797036036227-af5bb10cf654f.jpg";

export const SHOW_LINKS = {
  spotify: "https://open.spotify.com/show/74NeloOKhEAP54ih0yhEhD",
  apple: "https://podcasts.apple.com/us/podcast/off-task-podcast/id6849743895",
  youtube: "https://www.youtube.com/@offtaskpodcastcrew",
  amazon: "https://music.amazon.com/podcasts/21794bb4-e0ea-4878-b26c-dcd8f8d1dade/off-task-podcast",
  pocketcasts: "https://pca.st/yfkduatr",
  rss: "https://anchor.fm/s/10ffab9cc/podcast/rss",
  facebook: "https://www.facebook.com/profile.php?id=1411602608705828",
  linktree: "https://linktr.ee/offtaskpodcastcrew",
  instagram: "https://www.instagram.com/offtaskpodcastcrew2026/",
  tiktok: "https://www.tiktok.com/@offtaskpodcastcrew",
} as const;

export const FALLBACK_FEED: ParsedFeed = {
  showTitle: "OFF TASK Podcast",
  showDescription:
    "The group chat out loud — Kody, Kiersten, and Breonna talk culture, 90s nostalgia, community theatre, relationships, and unexpected tangents. OFF-TASK. ON SUBJECT. Sometimes.",
  episodes: [
    {
      id: "e43d8234-25e8-4651-a2f1-9f0b3902aa4b",
      guid: "e43d8234-25e8-4651-a2f1-9f0b3902aa4b",
      episodeNumber: 2,
      season: 1,
      title: "We Had a Topic… Allegedly",
      description:
        "Kody, Kiersten, and Breonna are back for another episode of OFF TASK Podcast! What starts as a conversation turns into a collection of tangents, unexpected stories, questionable commentary, and a little theatrical comedy — from skating rink worship songs and Teletubbies brain rot to Instacarting to Colorado and Mr. Green from Clue.",
      pubDate: "Tue, 15 Dec 2026 00:15:43 GMT",
      pubTimestamp: Date.parse("Tue, 15 Dec 2026 00:15:43 GMT"),
      duration: "25:29",
      audioUrl:
        "https://anchor.fm/s/10ffab9cc/podcast/play/131407459/https%3A%2F%2Fd3ctxlq1ktw2nl.cloudfront.net%2Fstaging%2F2026-11-15%2Fceac00cf-8f8c-0039-a29d-25918038308f.mp3",
      episodeUrl: "https://podcasters.spotify.com/pod/show/kody-loper4/episodes/We-Had-a-Topic-Allegedly-e3u8o53",
      explicit: true,
    },
    {
      id: "ff43afde-24a1-4e59-b214-992094fe76e9",
      guid: "ff43afde-24a1-4e59-b214-992094fe76e9",
      episodeNumber: 1,
      season: 1,
      title: "How did we get here?",
      description:
        "Three friends, three different personalities, and absolutely no guarantee we'll stay on topic. In the debut episode of OFF TASK, Kody, Kiersten, and Breonna discuss how their friendship began, AR reading, summer pay myths, workplace frustrations, and why they started the show.",
      pubDate: "Sat, 12 Dec 2026 20:44:50 GMT",
      pubTimestamp: Date.parse("Sat, 12 Dec 2026 20:44:50 GMT"),
      duration: "17:57",
      audioUrl:
        "https://anchor.fm/s/10ffab9cc/podcast/play/131260445/https%3A%2F%2Fd3ctxlq1ktw2nl.cloudfront.net%2Fstaging%2F2026-11-12%2F584c72b4-6547-bc77-94b9-5c3dc5805f59.mp3",
      episodeUrl: "https://podcasters.spotify.com/pod/show/kody-loper4/episodes/How-did-we-get-here-e3u48it",
      explicit: true,
    },
  ],
};
