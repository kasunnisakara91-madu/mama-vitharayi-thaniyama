import { GoogleGenAI } from "@google/genai";

function getClient() {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error("GEMINI_API_KEY is not configured on the backend server.");
  }
  return new GoogleGenAI({ apiKey });
}

export async function generateGeminiReply({ prompt, mode = "chat", imageBase64, mimeType, modelOverride }) {
  const ai = getClient();
  const model = modelOverride || process.env.GEMINI_MODEL || "gemini-4-hydrogen";

  const contents = [];
  if (imageBase64 && mimeType) {
    contents.push({
      inlineData: {
        data: imageBase64,
        mimeType,
      },
    });
  }
  contents.push({ text: prompt });

  const response = await ai.models.generateContent({
    model,
    contents,
    config: {
      systemInstruction: `You are NINJA X MD AI operating in '${mode}' mode. Reply accurately and clearly.`,
    },
  });

  return {
    model,
    text: response.text || "",
  };
}
