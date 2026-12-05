import type { Episode } from '../data/planData';

export const OUTLINE_PROVIDERS = {
  gemini: { label: 'Gemini Pro', apiKeyName: 'GEMINI_API_KEY', model: 'gemini-3.1-pro-preview' },
  openai: { label: 'ChatGPT (OpenAI)', apiKeyName: 'OPENAI_API_KEY', model: 'gpt-5-mini' },
} as const;

export type OutlineProvider = keyof typeof OUTLINE_PROVIDERS;

export interface OutlineGenerationInput {
  title: string;
  description?: string;
  sociologyHooks?: string;
  talkingPoints: string[];
}

function getTalkingPoints(input: OutlineGenerationInput): string[] {
  return (input.talkingPoints || []).map(point => point.trim()).filter(Boolean);
}

export function validateEpisodeForOutline(input: OutlineGenerationInput): {
  valid: boolean;
  error?: string;
} {
  const trimmedTitle = (input.title || '').trim();
  if (!trimmedTitle) {
    return {
      valid: false,
      error: 'Please provide an episode title before generating a script outline.',
    };
  }
  if (getTalkingPoints(input).length === 0) {
    return {
      valid: false,
      error: 'Please add at least one talking point to generate a script outline.',
    };
  }
  return { valid: true };
}

export function buildStarterOutline(input: OutlineGenerationInput): string {
  const title = input.title.trim();
  const thesis = input.description?.trim();
  const hook = input.sociologyHooks?.trim();
  const points = getTalkingPoints(input);

  return [
    title,
    '',
    '1. Cold open',
    hook || 'Open with a familiar situation or a question that makes the topic personal.',
    '',
    '2. Introduce the episode',
    thesis || 'Explain what prompted this conversation and what listeners will take away.',
    '',
    '3. Main conversation',
    ...points.map((point, index) => `   ${index + 1}. ${point}`),
    '   For each point, add a real example and explain what it reveals about behavior or social norms.',
    '',
    '4. Clip moment',
    'Pick one surprising takeaway. Give just enough context for the clip to stand on its own.',
    '',
    '5. Wrap-up',
    'Recap the takeaway in one sentence. End with a question listeners can answer from their own experience.',
  ].join('\n');
}

export function buildScriptOutlinePrompt(input: OutlineGenerationInput): string {
  const cleanTitle = input.title.trim();
  const cleanDesc = (input.description || '').trim();
  const cleanHooks = (input.sociologyHooks || '').trim();
  const cleanPoints = getTalkingPoints(input);

  return [
    `Create a detailed, ready-to-record podcast script outline for the "Off Task" podcast (a show exploring sociology, psychology, and hot topics).`,
    ``,
    `EPISODE TITLE: ${cleanTitle}`,
    cleanDesc ? `EPISODE THESIS / DESCRIPTION: ${cleanDesc}` : null,
    cleanHooks ? `SOCIOLOGY & PSYCHOLOGY HOOK: ${cleanHooks}` : null,
    `KEY TALKING POINTS:`,
    ...cleanPoints.map((pt, idx) => `${idx + 1}. ${pt}`),
    ``,
    `Structure the script outline clearly with the following sections:`,
    `1. Cold Open Hook (0:00 - 1:30): A provocative question or real-world observation to grab listeners immediately.`,
    `2. Intro & Thesis Framing (1:30 - 4:00): How to introduce the topic through a sociological and psychological lens.`,
    `3. Segment-by-Segment Deep Dive: Expand each talking point into concrete host prompts, psychological frameworks, and transition cues.`,
    `4. "Off Task" Hot Take & Clip Moment: A punchy 45-second vertical video clip moment designed for TikTok/Reels discovery.`,
    `5. Outro & Listener Call-to-Action: A thought-provoking closing question to drive comments and community discussion.`,
  ]
    .filter((line) => line !== null)
    .join('\n');
}

export function formatEpisodeExportNotes(episode: Episode): string {
  const pointsList =
    episode.talkingPoints.filter((p) => p.trim().length > 0).length > 0
      ? episode.talkingPoints
          .filter((p) => p.trim().length > 0)
          .map((p) => `- ${p}`)
          .join('\n')
      : '- (No talking points added yet)';

  const sections = [
    'OFF TASK · RECORDING NOTES',
    '',
    `EPISODE: ${episode.title}`,
    `STATUS: ${episode.status.toUpperCase()}`,
    `DESCRIPTION: ${episode.description || 'N/A'}`,
    ``,
    `TALKING POINTS:`,
    pointsList,
    ``,
    `SOCIOLOGY HOOKS:`,
    episode.sociologyHooks || 'N/A',
  ];

  if (episode.scriptOutline && episode.scriptOutline.trim().length > 0) {
    sections.push(``, `SCRIPT OUTLINE:`, episode.scriptOutline.trim());
  }

  return sections.join('\n').trim();
}
