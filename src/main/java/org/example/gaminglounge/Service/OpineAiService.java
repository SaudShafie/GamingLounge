package org.example.gaminglounge.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.example.gaminglounge.Api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

// Calls OpenAI for snack suggestions (needs OPENAI_API_KEY).
@Service
public class OpineAiService {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String OPENAI_CHAT_URL = "https://api.openai.com/v1/chat/completions";

    private final OkHttpClient http = new OkHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    @Value("${OPENAI_API_KEY:}")
    private String openAiApiKey;

    @Value("${OPENAI_MODEL:gpt-4o-mini}")
    private String openAiModel;

    public boolean isConfigured() {
        return StringUtils.hasText(trim(openAiApiKey));
    }

    // Ask the model; answer is usually JSON.
    public String chat(String systemPrompt, String userPrompt) {
        if (!isConfigured()) {
            throw new ApiException("OPENAI_API_KEY is not set.");
        }

        ObjectNode root = json.createObjectNode();
        root.put("model", openAiModel);
        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", systemPrompt);
        messages.addObject().put("role", "user").put("content", userPrompt);
        root.put("max_tokens", 300);
        root.put("temperature", 0.3);

        Request request = new Request.Builder()
                .url(OPENAI_CHAT_URL)
                .post(RequestBody.create(root.toString(), JSON))
                .header("Authorization", "Bearer " + trim(openAiApiKey))
                .header("Content-Type", "application/json")
                .build();

        try (Response response = http.newCall(request).execute()) {
            String body = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new ApiException("OpenAI error " + response.code() + ": " + body);
            }
            JsonNode parsed = json.readTree(body);
            return parsed.path("choices").path(0).path("message").path("content").asText("").trim();
        } catch (IOException e) {
            throw new ApiException("OpenAI request failed: " + e.getMessage());
        }
    }

    public Map<String, Object> test(String prompt) {
        String userPrompt =
                StringUtils.hasText(prompt) ? prompt.trim() : "Reply with one short sentence confirming the API works.";
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("prompt", userPrompt);
        result.put("configured", isConfigured());
        if (!isConfigured()) {
            result.put("ok", false);
            result.put("error", "OPENAI_API_KEY is not set.");
            return result;
        }
        try {
            String reply = chat("You are a helpful assistant.", userPrompt);
            result.put("ok", true);
            result.put("model", openAiModel);
            result.put("reply", reply);
        } catch (ApiException ex) {
            result.put("ok", false);
            result.put("error", ex.getMessage());
        }
        return result;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
