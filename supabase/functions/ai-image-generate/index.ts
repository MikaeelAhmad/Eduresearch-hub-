const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(status: number, payload: unknown) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

const recentRequests = new Map<string, number[]>();

Deno.serve(async (request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json(405, { error: "Method not allowed" });

  const authorization = request.headers.get("Authorization") ?? "";
  if (!authorization.startsWith("Bearer ") || authorization.length < 20) {
    return json(401, { error: "A valid signed-in session is required." });
  }

  const apiKey = Deno.env.get("GEMINI_API_KEY");
  if (!apiKey) return json(503, { error: "Image generation is not configured. Add GEMINI_API_KEY to Supabase Function secrets." });

  let payload: { prompt?: string; aspectRatio?: string };
  try { payload = await request.json(); }
  catch { return json(400, { error: "Request body must be valid JSON." }); }

  const prompt = payload.prompt?.trim() ?? "";
  const allowedRatios = new Set(["1:1", "3:2", "2:3", "4:3", "3:4", "16:9", "9:16"]);
  const aspectRatio = payload.aspectRatio ?? "1:1";
  if (prompt.length < 5 || prompt.length > 4000) return json(400, { error: "Image prompt must contain 5–4,000 characters." });
  if (!allowedRatios.has(aspectRatio)) return json(400, { error: "Unsupported image aspect ratio." });

  const sessionId = authorization.slice(-48);
  const now = Date.now();
  const recent = (recentRequests.get(sessionId) ?? []).filter((time) => now - time < 60_000);
  if (recent.length >= 3) return json(429, { error: "Image generation is limited to 3 requests per minute. Please wait and try again." });
  recent.push(now);
  recentRequests.set(sessionId, recent);
  if (recentRequests.size > 5000) recentRequests.clear();

  const model = Deno.env.get("GEMINI_IMAGE_MODEL") ?? "gemini-3.1-flash-image";
  try {
    const response = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:generateContent`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json", "x-goog-api-key": apiKey },
        body: JSON.stringify({
          contents: [{ role: "user", parts: [{ text: prompt }] }],
          generationConfig: {
            responseModalities: ["TEXT", "IMAGE"],
            imageConfig: { aspectRatio },
          },
        }),
      },
    );
    const result = await response.json();
    if (!response.ok) {
      return json(response.status === 429 ? 429 : 502, {
        error: response.status === 429
          ? "Image provider quota is unavailable. Please retry later."
          : "Gemini image generation failed. Check that the API key has access to the configured image model.",
      });
    }

    const parts = result.candidates?.[0]?.content?.parts ?? [];
    const imagePart = parts.find((part: { inlineData?: { mimeType?: string; data?: string } }) =>
      part.inlineData?.data && ["image/png", "image/jpeg", "image/webp"].includes(part.inlineData.mimeType ?? ""));
    if (!imagePart?.inlineData?.data) return json(502, { error: "The image provider returned no image output." });

    const mimeType = imagePart.inlineData.mimeType ?? "image/png";
    return json(200, {
      imageBase64: imagePart.inlineData.data,
      mimeType,
      model,
      provider: "Gemini",
      note: "AI-generated image. Review before academic or public use.",
    });
  } catch {
    return json(502, { error: "Unable to reach the image generation provider. Please try again." });
  }
});
