package org.example.gaminglounge.Service;

import jakarta.annotation.PostConstruct;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.example.gaminglounge.Api.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;

@Service
public class WhatsAppService {

    private static final String ULTRAMSG_BASE = "https://api.ultramsg.com";

    private final OkHttpClient httpClient = new OkHttpClient();

    @Value("${ULTRAMSG_INSTANCE_ID:}")
    private String instanceId;

    @Value("${ULTRAMSG_TOKEN:}")
    private String token;

    @PostConstruct
    public void init() {
        instanceId = trimEnv(instanceId);
        token = trimEnv(token);
        if (!StringUtils.hasText(instanceId)) {
            throw new IllegalStateException(
                    "ULTRAMSG_INSTANCE_ID is missing. Set env or application-local.properties (e.g. instance175287); restart IDE after setx.");
        }
        if (!StringUtils.hasText(token)) {
            throw new IllegalStateException(
                    "ULTRAMSG_TOKEN is missing. Set env or application-local.properties; restart IDE after setx.");
        }
    }

    // Send a WhatsApp text through UltraMsg.
    public String sendWhatsAppMessage(String to, String body) {
        String toNormalized = normalizeUltraMsgTo(to);
        if (!StringUtils.hasText(toNormalized)) {
            throw new ApiException("Recipient phone number is required.");
        }
        if (!StringUtils.hasText(body)) {
            throw new ApiException("Message body is required.");
        }

        FormBody formBody = new FormBody.Builder()
                .add("token", token)
                .add("to", toNormalized)
                .add("body", body)
                .build();

        String url = ULTRAMSG_BASE + "/" + instanceId + "/messages/chat";
        Request request = new Request.Builder()
                .url(url)
                .post(formBody)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new ApiException("UltraMsg API error " + response.code() + ": " + responseBody);
            }
            return responseBody;
        } catch (IOException e) {
            throw new ApiException("UltraMsg request failed: " + e.getMessage());
        }
    }

    private static String trimEnv(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String v = value.trim();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1).trim();
        }
        return v;
    }

    private static String normalizeUltraMsgTo(String to) {
        String t = trimEnv(to);
        if (t.startsWith("whatsapp:")) {
            t = t.substring("whatsapp:".length()).trim();
        }
        return t;
    }
}
