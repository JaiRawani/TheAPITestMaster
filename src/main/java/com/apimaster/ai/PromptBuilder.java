package com.apimaster.ai;

public class PromptBuilder {
    public static String buildAPITestPrompt(String apiDetails) {

        return """
        You are a senior API automation tester.

        Generate:
        1. Test scenarios
        2. Edge cases
        3. Negative tests
        4. Boundary tests

        API Details:
        """ + apiDetails;
    }

    public static String buildAPITestPromptForCurls(String curlData) {

        return """
    You are a senior API automation tester.

    IMPORTANT:
    - Return ONLY valid JSON.
    - Generate exactly 5 tests per endpoint.
    - Include happy, negative, schema, and random tests.

    API CURL DATA:
    """ + curlData;
    }
}
