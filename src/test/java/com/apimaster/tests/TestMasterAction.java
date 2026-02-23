package com.apimaster.tests;

import com.apimaster.ai.AITestGenerator;
import com.apimaster.generator.TestFileWriter;
import com.apimaster.utils.JsonExtractor;
import org.testng.annotations.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public class TestMasterAction {

    @Test
    public void generateTestsFromCurl() throws Exception {

        String curlData = "curl -X GET \"https://reqres.in/api/users/2\"";

        String rawResponse = AITestGenerator.generateFromCurl(curlData);

        String jsonPlan = JsonExtractor.extractJson(rawResponse);

        if (jsonPlan == null) {
            throw new RuntimeException("Failed to extract JSON from LLM response:\n" + rawResponse);
        }

        String javaSource = TestFileWriter.renderTestNGFromPlan(jsonPlan);

        Path targetDir = Path.of("src/test/java/com/apimaster/generated");
        Files.createDirectories(targetDir);

        Path file = targetDir.resolve("GeneratedApiTests.java");
        Files.writeString(file, javaSource);

        System.out.println("Generated test file at: " + file.toAbsolutePath());
    }
}
