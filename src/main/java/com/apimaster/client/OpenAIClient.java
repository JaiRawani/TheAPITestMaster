package com.apimaster.client;

import okhttp3.*;
import org.json.JSONObject;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.time.Duration;
import java.util.Optional;

public class OpenAIClient {
    private static final String DEFAULT_URL = "https://api.openai.com/v1/chat/completions";
    private static final String API_KEY = Optional.ofNullable(System.getenv("OPENAI_API_KEY"))
            .orElse(System.getProperty("OPENAI_API_KEY"));

    // Configurable through env or system properties (seconds)
    private static final int CONNECT_TIMEOUT_SEC = getInt("OPENAI_CONNECT_TIMEOUT", "10", 20);
    private static final int READ_TIMEOUT_SEC = getInt("OPENAI_READ_TIMEOUT", "60", 60);
    private static final int WRITE_TIMEOUT_SEC = getInt("OPENAI_WRITE_TIMEOUT", "30", 30);
    private static final int CALL_TIMEOUT_SEC = getInt("OPENAI_CALL_TIMEOUT", "90", 90);

    private static final String OPENAI_URL = Optional.ofNullable(System.getenv("OPENAI_URL"))
            .orElse(System.getProperty("OPENAI_URL", DEFAULT_URL));

    private static OkHttpClient buildClient() {
        OkHttpClient.Builder b = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SEC))
                .readTimeout(Duration.ofSeconds(READ_TIMEOUT_SEC))
                .writeTimeout(Duration.ofSeconds(WRITE_TIMEOUT_SEC))
                .callTimeout(Duration.ofSeconds(CALL_TIMEOUT_SEC));

        // Proxy support: prefer explicit env variables, then system props
        String proxyHost = Optional.ofNullable(System.getenv("HTTP_PROXY_HOST")).orElse(System.getProperty("http.proxyHost"));
        String proxyPort = Optional.ofNullable(System.getenv("HTTP_PROXY_PORT")).orElse(System.getProperty("http.proxyPort"));
        if (proxyHost != null && proxyPort != null) {
            try {
                Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, Integer.parseInt(proxyPort)));
                b.proxy(proxy);
            } catch (NumberFormatException ignored) {
                // invalid port -> ignore proxy
            }
        }

        return b.build();
    }

    public static String askLLM(String prompt, String model) throws IOException {
        if (API_KEY == null || API_KEY.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY not set. Please set env OPENAI_API_KEY or system property -DOPENAI_API_KEY.");
        }

        OkHttpClient client = buildClient();

        JSONObject bodyJson = new JSONObject();
        bodyJson.put("model", model == null ? "gpt-4.1-mini" : model);
        bodyJson.put("messages", new org.json.JSONArray()
                .put(new JSONObject().put("role", "user").put("content", prompt)));
        // Optionally tune tokens/temperature from env/system props (add here if needed)

        RequestBody body = RequestBody.create(bodyJson.toString(), MediaType.parse("application/json; charset=utf-8"));

        Request req = new Request.Builder()
                .url(OPENAI_URL)
                .post(body)
                .addHeader("Authorization", "Bearer " + API_KEY)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response resp = client.newCall(req).execute()) {
            if (!resp.isSuccessful()) {
                String r = resp.body() != null ? resp.body().string() : "<empty>";
                throw new IOException("OpenAI API error: HTTP " + resp.code() + " - " + r +
                        ". Check OPENAI_API_KEY, model name, quotas, and network/proxy.");
            }
            String responseBody = resp.body() != null ? resp.body().string() : "";
            JSONObject json = new JSONObject(responseBody);

            // Typical shape: choices[0].message.content
            if (json.has("choices")) {
                org.json.JSONArray choices = json.getJSONArray("choices");
                if (choices.length() > 0) {
                    JSONObject first = choices.getJSONObject(0);
                    if (first.has("message")) {
                        JSONObject message = first.getJSONObject("message");
                        Object content = message.opt("content");
                        if (content instanceof String) return (String) content;
                        if (content instanceof JSONObject) {
                            JSONObject contObj = (JSONObject) content;
                            if (contObj.has("text")) return contObj.getString("text");
                            return contObj.toString();
                        }
                    }
                    // fallback to older completions shape
                    if (first.has("text")) return first.getString("text");
                }
            }
            return json.toString();
        } catch (IOException e) {
            throw new IOException("OpenAI request failed. Network/proxy/timeout issue. " +
                    "ConnectTimeout=" + CONNECT_TIMEOUT_SEC + "s, ReadTimeout=" + READ_TIMEOUT_SEC + "s. " +
                    "Original: " + e.getMessage(), e);
        }
    }

    private static int getInt(String name, String fallbackEnv, int defaultVal) {
        String v = Optional.ofNullable(System.getenv(name)).orElse(System.getProperty(name));
        if (v != null) {
            try { return Integer.parseInt(v); } catch (NumberFormatException ignored) {}
        }
        try { return Integer.parseInt(fallbackEnv); } catch (NumberFormatException ignored) {}
        return defaultVal;
    }
}
