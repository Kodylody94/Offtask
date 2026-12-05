import { OUTLINE_PROVIDERS, type OutlineProvider } from './episodeUtils.ts';

const outlineInstructions =
  'Produce recording outlines for Off Task Podcast, a three-host show about culture, relationships, current events, and strange stories. The voice is funny, candid, bold, and relatable. Give the three hosts room for different perspectives and natural detours. Use plain text with clear headings and bullet points, and keep the outline under 450 words.';

type GeminiContent = {
  candidates?: Array<{
    finishReason?: string;
    content?: { parts?: Array<{ text?: string; thought?: boolean }> };
  }>;
};

type OpenAIContent = {
  status?: string;
  output?: Array<{
    type: string;
    content?: Array<{ type: string; text?: string }>;
  }>;
};

export class OutlineRequestError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

function geminiText(result: GeminiContent) {
  const candidate = result.candidates?.[0];
  if (candidate?.finishReason && candidate.finishReason !== 'STOP') return '';

  return candidate?.content?.parts
    ?.filter(part => !part.thought)
    .map(part => part.text)
    .join('')
    .trim();
}

function openAIText(result: OpenAIContent) {
  if (result.status !== 'completed') return '';

  return result.output
    ?.filter(item => item.type === 'message')
    .flatMap(item => item.content ?? [])
    .filter(part => part.type === 'output_text')
    .map(part => part.text)
    .join('\n')
    .trim();
}

async function getUsageLimitMessage(provider: OutlineProvider, response: Response) {
  const error = (await response.json().catch(() => null))?.error;
  if (provider === 'openai') {
    if (error?.code === 'insufficient_quota' || error?.type === 'insufficient_quota') {
      return 'This OpenAI API project has no available quota. Check its API usage and billing limits.';
    }
    if (error?.code === 'rate_limit_exceeded') {
      return 'OpenAI is limiting how quickly this project can send requests. Wait a bit before retrying.';
    }
    return 'OpenAI reached an API usage limit. Check your API project’s limits and usage.';
  }

  const details = error?.details;
  const noModelQuota = Array.isArray(details) && details.some(detail =>
    detail?.['@type'] === 'type.googleapis.com/google.rpc.QuotaFailure'
    && Array.isArray(detail.violations)
    && detail.violations.some((violation: { quotaValue?: unknown } | null) =>
      violation?.quotaValue === '0' || violation?.quotaValue === 0,
    ),
  );
  if (noModelQuota) {
    return 'This Gemini API project has zero quota for this request. Check the model’s limits in Google AI Studio.';
  }
  return 'Gemini reached an API usage limit. Check your project’s quota and reset time in Google AI Studio.';
}

async function checkProviderResponse(provider: OutlineProvider, response: Response) {
  if (response.ok) return;

  const { label } = OUTLINE_PROVIDERS[provider];
  const { status } = response;
  if (status === 401 || status === 403) {
    throw new OutlineRequestError(`${label} denied the request. Check the API key and your project's model access.`, 403);
  }
  if (status === 400 && provider === 'gemini') {
    const data = await response.json().catch(() => null);
    const details = data?.error?.details;
    if (Array.isArray(details) && details.some(detail => detail?.reason === 'API_KEY_INVALID')) {
      throw new OutlineRequestError(`${label} rejected the API key. Check the saved key and try again.`, 403);
    }
  }
  if (status === 429) {
    throw new OutlineRequestError(await getUsageLimitMessage(provider, response), 429);
  }
  if (status === 404) {
    throw new OutlineRequestError(`The configured ${label} model is unavailable to this API project.`, 502);
  }
  throw new OutlineRequestError(`${label} couldn't generate an outline. Please try again.`, 502);
}

export async function requestScriptOutline(
  provider: OutlineProvider,
  apiKey: string,
  prompt: string,
  modelOverride?: string,
): Promise<string> {
  const { label } = OUTLINE_PROVIDERS[provider];
  const model = modelOverride?.trim() || OUTLINE_PROVIDERS[provider].model;
  const signal = AbortSignal.timeout(60_000);
  const headers = new Headers({ 'Content-Type': 'application/json' });
  let url: string;
  let body: unknown;

  if (provider === 'gemini') {
    url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`;
    headers.set('x-goog-api-key', apiKey);
    body = {
      systemInstruction: { parts: [{ text: outlineInstructions }] },
      contents: [{ role: 'user', parts: [{ text: prompt }] }],
    };
  } else {
    url = 'https://api.openai.com/v1/responses';
    headers.set('Authorization', `Bearer ${apiKey}`);
    body = {
      model,
      instructions: outlineInstructions,
      input: prompt,
      max_output_tokens: 3000,
      store: false,
    };
  }

  try {
    const response = await fetch(url, {
      method: 'POST',
      headers,
      body: JSON.stringify(body),
      credentials: 'omit',
      redirect: 'error',
      referrerPolicy: 'no-referrer',
      signal,
    });
    await checkProviderResponse(provider, response);
    const data = await response.json();
    const outline = provider === 'gemini' ? geminiText(data) : openAIText(data);
    if (!outline) {
      throw new OutlineRequestError(`${label} returned no complete outline. Please try again.`, 502);
    }
    return outline;
  } catch (error) {
    if (error instanceof OutlineRequestError) throw error;
    if (signal.aborted) {
      throw new OutlineRequestError(`${label} took too long to respond. Please try again.`, 504);
    }
    throw new OutlineRequestError(`Couldn't reach ${label}. Check your connection and try again.`, 502);
  }
}
