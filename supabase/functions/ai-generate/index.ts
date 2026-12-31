const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const allowedTools = new Set([
  "AI Article Writer", "Research Assistant", "Book Creator", "Hausa Translator",
  "Lesson Creator", "Quiz Generator", "Islamic Knowledge", "Social Media Content",
  "AI Image Creator", "Video Script Creator",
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
    "Research Assistant": "Do not claim to have performed live web research. Use only sources supplied in the prompt or the app's verified Crossref results. Clearly separate established evidence, interpretation and unanswered questions. Never fabricate citations.",
    "Islamic Knowledge": "Never invent Qur'an verses, Arabic text, Hadith wording, references or authenticity grades. If an exact source is not supplied or confidently verifiable, say it needs verification. Distinguish scholarly differences respectfully.",
    "Quiz Generator": "Provide questions, answer key and a clear marking guide. Ensure each answer matches its question.",
    "Lesson Creator": "Include measurable learning objectives, resources, teacher and learner activities, assessment and homework where relevant.",
  };
  return [shared, specific[tool] ?? "", language ? "Respond in this language: " + language : ""].filter(Boolean).join("\n\n");
}

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json(405, { error: "Method not allowed" });

  // Supabase gateway JWT verification must remain enabled for this function.
  if (!request.headers.get("Authorization")?.startsWith("Bearer ")) {
    return json(401, { error: "A valid signed-in session is required." });
  }

  const apiKey = Deno.env.get("GEMINI_API_KEY");
  const model = Deno.env.get("GEMINI_MODEL");
  if (!apiKey || !model) return json(503, { error: "AI service has not been configured by the administrator." });

  let payload: { tool?: string; prompt?: string; language?: string };
  try { payload = await request.json(); }
  catch { return json(400, { error: "Request body must be valid JSON." }); }

  const tool = payload.tool?.trim() ?? "";
  const prompt = payload.prompt?.trim() ?? "";
  const language = payload.language?.trim().slice(0, 80) ?? "";
  if (!allowedTools.has(tool)) return json(400, { error: "Unsupported studio tool." });
  if (prompt.length < 2 || prompt.length > 12000) return json(400, { error: "Prompt must contain 2–12,000 characters." });

  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify({
          systemInstruction: { parts: [{ text: instructionFor(tool, language) }] },
          contents: [{ role: "user", parts: [{ text: prompt }] }],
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
