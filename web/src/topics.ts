export interface TopicPayload {
  name?: unknown;
  topic?: unknown;
  city?: unknown;
  website?: unknown;
}

export interface ValidatedTopic {
  name: string;
  topic: string;
  city: string;
  isBot: boolean;
}

export interface StoredTopicRecord {
  id: string;
  name: string;
  city: string;
  topic: string;
  submittedAt: string;
}

export type TopicValidationResult =
  | { ok: true; data: ValidatedTopic }
  | { ok: false; error: string };

function cleanString(value: unknown, maxLength: number): string {
  if (typeof value !== "string") return "";
  return value.replace(/\s+/g, " ").trim().slice(0, maxLength);
}

export function validateTopicPayload(raw: unknown): TopicValidationResult {
  if (!raw || typeof raw !== "object" || Array.isArray(raw)) {
    return { ok: false, error: "Please send a valid topic submission." };
  }

  const payload = raw as TopicPayload;
  const honeypot = cleanString(payload.website, 120);
  if (honeypot.length > 0) {
    return {
      ok: true,
      data: { name: "", topic: "", city: "", isBot: true },
    };
  }

  const topic = cleanString(payload.topic, 500);
  if (topic.length < 5) {
    return { ok: false, error: "Give us at least a few words (5+ characters) for your topic idea." };
  }

  const name = cleanString(payload.name, 80) || "Anonymous Listener";
  const city = cleanString(payload.city, 80);

  return {
    ok: true,
    data: { name, topic, city, isBot: false },
  };
}

export async function forwardTopicToWebhook(
  webhookUrl: string | undefined,
  record: StoredTopicRecord,
  fetchImpl: typeof fetch = fetch,
): Promise<boolean> {
  if (!webhookUrl) return false;
  try {
    const res = await fetchImpl(webhookUrl, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(record),
    });
    if (!res.ok) {
      console.warn(JSON.stringify({ event: "topic_webhook_non_ok", status: res.status, id: record.id }));
      return false;
    }
    return true;
  } catch (err) {
    console.error(
      JSON.stringify({
        event: "topic_webhook_failed",
        id: record.id,
        message: err instanceof Error ? err.message : String(err),
      }),
    );
    return false;
  }
}
