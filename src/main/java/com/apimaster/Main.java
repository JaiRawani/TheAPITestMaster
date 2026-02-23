package com.apimaster;

import com.apimaster.client.LLMClient;

public class Main {
    public static void main(String[] args) throws Exception {

        LLMClient ai = new LLMClient();

        String prompt = """
                You are an API test automation expert.
                Generate a REST Assured test for this API:

                GET https://reqres.in/api/users/2

                Include:
                - Test name
                - Assertions
                - Status code validation
                - Response field validation
                """;

        String response = ai.ask(prompt);

        System.out.println("===== AI GENERATED TEST =====");
        System.out.println(response);
    }
}
