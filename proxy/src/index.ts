/**
 * Diorama proxy: POST {"question": "..."} -> scene plan JSON (format v1), written by Claude.
 *
 * The Anthropic API key lives only here, as the Worker secret ANTHROPIC_API_KEY. The app never sees it.
 * The app validates every plan again (ScenePlanParser) and falls back to its bundled plans on any error.
 */
import Anthropic from "@anthropic-ai/sdk";
import { SYSTEM_PROMPT } from "./prompt";

export interface Env {
  ANTHROPIC_API_KEY: string;
  MODEL?: string;
  EFFORT?: string;
}

const MAX_QUESTION_LENGTH = 300;

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    if (request.method !== "POST") {
      return json({ error: "POST a JSON body {\"question\": \"...\"}" }, 405);
    }
    if (!env.ANTHROPIC_API_KEY) {
      return json({ error: "ANTHROPIC_API_KEY secret is not set" }, 500);
    }

    let question: unknown;
    try {
      question = ((await request.json()) as { question?: unknown }).question;
    } catch {
      return json({ error: "Body must be JSON" }, 400);
    }
    if (typeof question !== "string" || question.trim().length === 0) {
      return json({ error: "Missing question" }, 400);
    }
    if (question.length > MAX_QUESTION_LENGTH) {
      return json({ error: `Question longer than ${MAX_QUESTION_LENGTH} characters` }, 400);
    }

    const client = new Anthropic({ apiKey: env.ANTHROPIC_API_KEY });
    try {
      // Streaming avoids HTTP timeouts on long generations; finalMessage() collects the whole reply.
      const stream = client.beta.messages.stream({
        model: env.MODEL || "claude-fable-5-2",
        max_tokens: 32000,
        output_config: { effort: (env.EFFORT || "medium") as "low" | "medium" | "high" | "xhigh" | "max" },
        // If a safety classifier declines, the API retries on a suitable fallback model in the same call.
        betas: ["server-side-fallback-2026-07-01"],
        fallbacks: "default",
        system: SYSTEM_PROMPT,
        messages: [{ role: "user", content: question.trim() }],
      } as Parameters<typeof client.beta.messages.stream>[0]);
      const message = await stream.finalMessage();

      if (message.stop_reason === "refusal") {
        return json({ error: "Claude declined this question" }, 422);
      }
      if (message.stop_reason === "max_tokens") {
        return json({ error: "Scene plan was cut off" }, 502);
      }
      const text = message.content
        .map((block) => (block.type === "text" ? block.text : ""))
        .join("")
        .trim();
      const plan = extractJson(text);
      if (!plan || plan.version !== 1 || !Array.isArray(plan.objects)) {
        return json({ error: "Claude did not return a scene plan" }, 502);
      }
      return json(plan, 200);
    } catch (err) {
      if (err instanceof Anthropic.RateLimitError) return json({ error: "Rate limited, try again later" }, 429);
      if (err instanceof Anthropic.APIError) return json({ error: `Claude API error ${err.status ?? ""}` }, 502);
      return json({ error: "Proxy error" }, 500);
    }
  },
};

/** Parses the reply; tolerates a ```json fence or text around the object. */
function extractJson(text: string): Record<string, unknown> & { version?: unknown; objects?: unknown } | null {
  const start = text.indexOf("{");
  const end = text.lastIndexOf("}");
  if (start < 0 || end <= start) return null;
  try {
    return JSON.parse(text.slice(start, end + 1));
  } catch {
    return null;
  }
}

function json(body: unknown, status: number): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "content-type": "application/json; charset=utf-8" },
  });
}
