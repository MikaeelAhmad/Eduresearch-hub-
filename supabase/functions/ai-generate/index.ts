const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const allowedTools = new Set([
  "AI Article Writer", "Research Assistant", "Book Creator", "Hausa Translator",
  "Lesson Creator", "Quiz Generator", "Islamic Knowledge", "Social Media Content",
  "AI Image Creator", "Video Script Creator", "Chat Assistant",
]);

function json(status: number, payload: unknown) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function instructionFor(tool: string, language: string) {
  const shared = "Be accurate, clear, educational and well structured. Never invent facts, references, URLs, quotations, statistics or source verification. State uncertainty when evidence is insufficient.";
  const specific: Record<string, string> = {
    "Hausa Translator": "Translate faithfully between Hausa and English according to the user's requested direction. Preserve Hausa letters ƙ, ɗ and ɓ, names, meaning, tone and idioms. If direction is unclear, ask a concise clarification instead of guessing.",
    "Research Assistant": "Use the Crossref metadata supplied by the app as the only externally retrieved source evidence. Distinguish DOI metadata verification from validation of a paper's findings. Never claim to have read full text unless it is supplied. Cite only supplied sources, do not invent sources, URLs, authors, dates or findings. If no sources are supplied, provide a research plan and clearly state that no sources were retrieved.",
    "Islamic Knowledge": "Never invent Qur'an verses, Arabic text, Hadith wording, references or authenticity grades. If an exact source is not supplied or confidently verifiable, say it needs verification. Distinguish scholarly differences respectfully.",
    "Quiz Generator": "Provide questions, answer key and a clear marking guide. Ensure each answer matches its question.",
    "Lesson Creator": "Include measurable learning objectives, resources, teacher and learner activities, assessment and homework where relevant.",
  };
  return [shared, specific[tool] ?? "", language ? "Respond in this language: " + language : ""].filter(Boolean).join("\n\n");
}

const recentRequests = new Map<string, number[]>();

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json(405, { error: "Method not allowed" });

  // Supabase gateway JWT verification must remain enabled for this function.
  const authorization = request.headers.get("Authorization") ?? "";
  if (!authorization.startsWith("Bearer ") || authorization.length < 20) {
    return json(401, { error: "A valid signed-in session is required." });
  }

  const apiKey = Deno.env.get("GEMINI_API_KEY");
  const model = Deno.env.get("GEMINI_MODEL");
  if (!apiKey || !model) return json(503, { error: "AI service has not been configured by the administrator." });

  let payload: { tool?: string; prompt?: string; language?: string; attachment?: { mimeType?: string; data?: string } };
  try { payload = await request.json(); }
  catch { return json(400, { error: "Request body must be valid JSON." }); }

  const tool = payload.tool?.trim() ?? "";
  const prompt = payload.prompt?.trim() ?? "";
  const language = payload.language?.trim().slice(0, 80) ?? "";
  if (!allowedTools.has(tool)) return json(400, { error: "Unsupported studio tool." });
  if (prompt.length < 2 || prompt.length > 12000) return json(400, { error: "Prompt must contain 2–12,000 characters." });
  const attachment = payload.attachment;
  const allowedAttachmentTypes = new Set(["application/pdf", "image/jpeg", "image/png", "image/webp", "image/gif"]);
  if (attachment && (!attachment.mimeType || !allowedAttachmentTypes.has(attachment.mimeType) || !attachment.data || attachment.data.length > 11_200_000)) {
    return json(400, { error: "Unsupported or oversized attachment. Supported: PDF, JPEG, PNG, WEBP and GIF up to 8 MB." });
  }

  // Best-effort per-session burst limit; production deployments should add a durable shared limiter.
  const sessionId = authorization.slice(-48);
  const now = Date.now();
  const recent = (recentRequests.get(sessionId) ?? []).filter((time) => now - time < 60_000);
  if (recent.length >= 8) return json(429, { error: "Too many AI requests. Wait a minute and try again." });
  recent.push(now);
  recentRequests.set(sessionId, recent);
  if (recentRequests.size > 5000) recentRequests.clear();

  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: instructionFor(tool, language) }] },
          contents: [{
            role: "user",
            parts: [
              { text: prompt + (attachment ? "\\n\\nPlease carefully read the attached file/image and base your answer on its actual contents. If any part is unreadable, say so." : "") },
              ...(attachment ? [{ inlineData: { mimeType: attachment.mimeType, data: attachment.data } }] : []),
            ],
          }],
          generationConfig: { temperature: 0.6, maxOutputTokens: 4096 },
        }),
      },
    );
    const result = await response.json();
    if (!response.ok) {
      return json(response.status === 429 ? 429 : 502, {
        error: response.status === 429
          ? "The AI provider quota is currently unavailable. Please retry later."
          : "The AI provider could not complete this request.",
      });
    }
    const text = result.candidates?.[0]?.content?.parts
      ?.map((part: { text?: string }) => part.text ?? "").join("").trim();
    if (!text) return json(502, { error: "The AI provider returned no usable text." });
    return json(200, { text, model, provider: "Gemini" });
  } catch {
    return json(502, { error: "Unable to reach the AI provider. Please try again." });
  }
});
