package com.apimaster.ai;

import com.apimaster.client.OpenAIClient;
import com.apimaster.utils.JsonExtractor;

import java.io.IOException;

public class AITestGenerator {
    public static String generateFromCurl(String curlData) throws IOException {

        // inside generateFromCurl(String curlData) or generateFromCurls(...)
        String prompt = PromptBuilder.buildAPITestPromptForCurls(curlData);
        String aiRaw;
        try {
            aiRaw = com.apimaster.utils.RetryUtils.withRetry(() -> com.apimaster.client.OpenAIClient.askLLM(prompt, "gpt-4.1-mini"), 3, 1000L);
        } catch (Exception e) {
            throw new IOException("Failed to get response from OpenAI after retries. Cause: " + e.getMessage(), e);
        }
        String json = com.apimaster.utils.JsonExtractor.extractJson(aiRaw);
        if (json == null) throw new IOException("OpenAI returned non-JSON response. Raw: " + aiRaw);
        return json;
}
}