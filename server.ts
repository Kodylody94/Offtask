import 'dotenv/config';
import express from 'express';
import path from 'path';
import { fileURLToPath } from 'url';
import {
  OUTLINE_PROVIDERS,
  type OutlineProvider,
  validateEpisodeForOutline,
  buildScriptOutlinePrompt,
} from './src/utils/episodeUtils.ts';
import { OutlineRequestError, requestScriptOutline } from './src/utils/outlineApi.ts';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

function getOutlineApiKey(provider: OutlineProvider) {
  return process.env[OUTLINE_PROVIDERS[provider].apiKeyName]?.trim();
}

async function startServer() {
  const app = express();
  const PORT = 3000;

  app.use(express.json());

  app.get('/api/episodes/outline-providers', (_req, res) => {
    res.set('Cache-Control', 'no-store').json({
      gemini: Boolean(getOutlineApiKey('gemini')),
      openai: Boolean(getOutlineApiKey('openai')),
    });
  });

  app.post('/api/episodes/generate-outline', async (req, res) => {
    const { provider = 'gemini', title, description, sociologyHooks, talkingPoints }: {
      provider?: unknown;
      title?: unknown;
      description?: unknown;
      sociologyHooks?: unknown;
      talkingPoints?: unknown;
    } = req.body ?? {};
    if (provider !== 'gemini' && provider !== 'openai') {
      res.status(400).json({ error: 'Choose Gemini Pro or ChatGPT (OpenAI).' });
      return;
    }

    const episode = {
      title: typeof title === 'string' ? title : '',
      description: typeof description === 'string' ? description : '',
      sociologyHooks: typeof sociologyHooks === 'string' ? sociologyHooks : '',
      talkingPoints: Array.isArray(talkingPoints)
        ? talkingPoints.filter(point => typeof point === 'string')
        : [],
    };
    const validation = validateEpisodeForOutline(episode);
    if (!validation.valid) {
      res.status(400).json({ error: validation.error });
      return;
    }

    const { label, apiKeyName } = OUTLINE_PROVIDERS[provider];
    const pageKey = provider === 'gemini' ? req.get('X-Gemini-API-Key')?.trim() : undefined;
    const apiKey = pageKey || getOutlineApiKey(provider);
    if (!apiKey) {
      res.status(503).json({ error: `Add ${apiKeyName} in environment settings to use ${label}.` });
      return;
    }

    try {
      const model = provider === 'gemini' ? process.env.GEMINI_MODEL : process.env.OPENAI_MODEL;
      const scriptOutline = await requestScriptOutline(provider, apiKey, buildScriptOutlinePrompt(episode), model);
      res.json({ scriptOutline });
    } catch (error) {
      if (error instanceof OutlineRequestError) {
        res.status(error.status).json({ error: error.message });
      } else {
        res.status(502).json({ error: `Couldn't generate an outline with ${label}. Please try again.` });
      }
    }
  });

  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
