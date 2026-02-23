package com.apimaster.client;

import okhttp3.*;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.Objects;

public class LLMClient {
    // Read API key from environment variable (safer than hard-coding)
    private static final String API_KEY = System.getenv("OPENAI_API_KEY");
    private static final String OPENAI_URL = "https://api.openai.com/v1/chat/completions";

    private final OkHttpClient client = new OkHttpClient();

    /**
     * Ask the model a prompt and return the text response (synchronous).
     * Uses the Chat Completions endpoint with model "gpt-3.5-turbo" by default.
     *
     * @param prompt user prompt
     * @return model response text
     * @throws IOException on network / API errors
     */
    public String ask(String prompt) throws IOException {
        if (API_KEY == null || API_KEY.isEmpty()) {
            throw new IllegalStateException("OPENAI_API_KEY environment variable not set");
        }

        // Build the request JSON body
        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", new JSONObject().put("type", "text").put("text", prompt));

        // Some OpenAI docs and examples use a messages array of {"role","content":"..."}
        // We'll build a simple messages array compatible with the chat endpoint:
        JSONArray messages = new JSONArray();
        JSONObject simpleMessage = new JSONObject();
        simpleMessage.put("role", "user");
        simpleMessage.put("content", prompt); // many examples accept plain string content
        messages.put(simpleMessage);

        JSONObject bodyJson = new JSONObject();
        bodyJson.put("model", "gpt-3.5-turbo"); // change to the model you prefer
        bodyJson.put("messages", messages);
        // Optional tuning:
        bodyJson.put("max_tokens", 800);
        bodyJson.put("temperature", 0.7);

        RequestBody body = RequestBody.create(
                bodyJson.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(OPENAI_URL)
                .post(body)
                .addHeader("Authorization", "Bearer " + API_KEY)
                .addHeader("Content-Type", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String respBody = response.body() != null ? response.body().string() : "<empty>";
                throw new IOException("OpenAI API call failed: HTTP " + response.code() + " - " + respBody);
            }

            String res = Objects.requireNonNull(response.body()).string();
            JSONObject json = new JSONObject(res);

            // Chat completions return choices[].message.content (varies slightly by SDK/version)
            // Try to access the typical shape: choices[0].message.content (or choices[0].message)
            JSONArray choices = json.optJSONArray("choices");
            if (choices != null && choices.length() > 0) {
                JSONObject firstChoice = choices.getJSONObject(0);
                // Newer responses sometimes: firstChoice.message.content (as string) or firstChoice.message.role+content
                // We'll attempt a few common shapes:
                if (firstChoice.has("message")) {
                    Object messageObj = firstChoice.get("message");
                    if (messageObj instanceof JSONObject) {
                        JSONObject msg = (JSONObject) messageObj;
                        // content may be nested or a string
                        if (msg.has("content")) {
                            Object content = msg.get("content");
                            if (content instanceof String) {
                                return (String) content;
                            } else if (content instanceof JSONObject) {
                                // sometimes it's { "type":"text","text":"..." }
                                JSONObject cObj = (JSONObject) content;
                                if (cObj.has("text")) return cObj.getString("text");
                                // fallback: toString()
                                return cObj.toString();
                            }
                        } else if (msg.has("role") && msg.has("content") == false && msg.has("text")) {
                            // legacy shape
                            return msg.getString("text");
                        }
                    }
                }
                // fallback to choices[0].text (older completions API)
                if (firstChoice.has("text")) {
                    return firstChoice.getString("text");
                }
            }

            // If we reach here, response shape was unexpected — return raw JSON for debugging
            return json.toString(2);
        }
    }

    // quick main for testing (not for production use)
    public static void main(String[] args) throws Exception {
        LLMClient client = new LLMClient();
        String prompt = "Write a short haiku about serverless architecture.";
        System.out.println(client.ask(prompt));
    }
}
