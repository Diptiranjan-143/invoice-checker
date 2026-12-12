package com.example.invoice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class AiExtractionService {

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.model}")
    private String model;

    private final RestClient client = RestClient.create();
    private final ObjectMapper mapper = new ObjectMapper();

    private static final String PROMPT = """
            You are reading a supplier invoice for a city council accounts team.
            Return ONLY a JSON object (no explanation, no markdown) in exactly this shape:
            {
              "vendor_name": string or null,
              "invoice_number": string or null,
              "invoice_date": "YYYY-MM-DD" or null,
              "due_date": "YYYY-MM-DD" or null,
              "currency": "3-letter code like INR, USD, GBP" or null,
              "subtotal": number or null,
              "tax": number or null,
              "total": number or null,
              "line_items": [
                {"description": string, "quantity": number or null, "unit_price": number or null, "amount": number or null}
              ],
              "confidence": "high" or "medium" or "low",
              "notes": "anything unclear: blurry, handwritten, several totals, not an invoice, etc. Empty string if none."
            }
            Rules:
            - NEVER guess. If a value is not clearly visible, use null.
            - vendor_name must be a name that is actually PRINTED on the document (logo, header, footer or "from" block).
              Never take it from the file name, the invoice number, the "bill to" party or your own assumptions.
              If no supplier name is printed anywhere, use null and say so in notes.
            - Numbers must be plain numbers (no currency symbols, no thousands commas).
            - Copy values exactly as printed, even if they look wrong. Do not fix the maths.
            - Use confidence "high" ONLY if every field is sharp and clearly readable.
              Use "medium" if the document is scanned, tilted, low resolution, partly cut off, or you had to read
              any value with effort. Use "low" if the text is hard to read, handwritten, or it is not an invoice.
            - If the document is not an invoice, set everything to null, line_items to [], confidence "low", and explain in notes.
            """;

    public JsonNode extract(byte[] fileBytes, String contentType) throws Exception {
        String base64 = Base64.getEncoder().encodeToString(fileBytes);

        // Gemini takes both PDFs and images the same way: "inline_data" with a mime type
        Map<String, Object> filePart = Map.of(
                "inline_data", Map.of("mime_type", contentType, "data", base64));
        Map<String, Object> textPart = Map.of("text", PROMPT);

        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(filePart, textPart))),
                "generationConfig", Map.of("responseMimeType", "application/json"));

        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent";

        String response = client.post()
                .uri(url)
                .header("x-goog-api-key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        // The answer is in candidates[0].content.parts[...].text
        StringBuilder text = new StringBuilder();
        for (JsonNode part : mapper.readTree(response).path("candidates").path(0).path("content").path("parts")) {
            if (part.has("text")) {
                text.append(part.get("text").asString());
            }
        }
        if (text.isEmpty()) {
            throw new IllegalStateException("Gemini returned no text (the file may have been blocked or unreadable).");
        }

        String json = text.toString().replaceAll("(?s)```json|```", "").trim();   // remove code fences if present
        return mapper.readTree(json);
    }
}