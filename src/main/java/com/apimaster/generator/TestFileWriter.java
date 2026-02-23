package com.apimaster.generator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Render TestNG Java source from AI-generated JSON plan.
 *
 * This version is tolerant of common LLM shapes:
 * - Accepts aliases for URL: fullUrl, url, endpoint, endpointUrl, or nested request.url / request.fullUrl
 * - Accepts expected status under: expected.statusCode or expectedStatus or top-level expectedStatus
 * - Accepts expected.bodyContains (nested object) and converts to json-path assertions
 * - Still fails fast if no usable URL is found
 */
public class TestFileWriter {

    public static String renderTestNGFromPlan(String jsonPlan) {
        JSONObject plan = new JSONObject(jsonPlan);

        String packageName = plan.optString("package", "com.apimaster.generated");
        String className = plan.optString("className", "GeneratedApiTests");

        StringBuilder sb = new StringBuilder();

        // package
        sb.append("package ").append(packageName).append(";\n\n");

        // imports
        sb.append("import org.testng.annotations.Test;\n");
        sb.append("import static io.restassured.RestAssured.*;\n");
        sb.append("import static org.hamcrest.Matchers.*;\n");
        sb.append("import io.restassured.http.ContentType;\n\n");

        // class start
        sb.append("public class ").append(className).append(" {\n\n");

        JSONArray tests = plan.optJSONArray("tests");
        if (tests == null) {
            // no tests -> empty class
            sb.append("}\n");
            return sb.toString();
        }

        for (int i = 0; i < tests.length(); i++) {
            JSONObject t = tests.getJSONObject(i);

            // Prefer 'name' then 'id', else fallback to generated id
            String rawName = t.optString("name", t.optString("id", "test_" + i));
            String safeMethodName = safeName(rawName);

            String method = t.optString("method", "GET").toUpperCase();

            // Determine request target with aliases and nested shapes
            String fullUrl = firstNonEmpty(
                    t.optString("fullUrl", "").trim(),
                    t.optString("url", "").trim(),
                    t.optString("endpoint", "").trim(),
                    t.optString("endpointUrl", "").trim()
            );

            // look for nested request.{url,fullUrl}
            if (fullUrl.isEmpty() && t.has("request")) {
                JSONObject req = t.optJSONObject("request");
                if (req != null) {
                    fullUrl = firstNonEmpty(req.optString("fullUrl", "").trim(), req.optString("url", "").trim());
                }
            }

            String baseUri = t.optString("baseUri", "").trim();
            String path = t.optString("path", "").trim();

            // Determine expectedStatus with aliases
            int expectedStatus = 200;
            if (t.has("expectedStatus")) {
                expectedStatus = t.optInt("expectedStatus", 200);
            } else if (t.has("expected")) {
                JSONObject expectedObj = t.optJSONObject("expected");
                if (expectedObj != null) {
                    expectedStatus = expectedObj.optInt("statusCode", expectedObj.optInt("status", 200));
                }
            } else if (t.has("expectedResponse") && t.optJSONObject("expectedResponse") != null) {
                expectedStatus = t.optJSONObject("expectedResponse").optInt("statusCode", 200);
            } else if (t.has("statusCode")) {
                expectedStatus = t.optInt("statusCode", 200);
            }

            // Identify requestTarget
            String requestTarget = null;
            if (!fullUrl.isEmpty()) {
                requestTarget = fullUrl;
            } else if (!path.isEmpty() && (path.startsWith("http://") || path.startsWith("https://"))) {
                requestTarget = path;
            } else if (!baseUri.isEmpty() && !path.isEmpty()) {
                String b = baseUri.endsWith("/") ? baseUri.substring(0, baseUri.length() - 1) : baseUri;
                String p = path.startsWith("/") ? path : ("/" + path);
                requestTarget = b + p;
            }

            if (requestTarget == null) {
                // Fail fast — do not emit tests that call "/"
                throw new RuntimeException("AI did not return a valid URL for test: " + rawName + ". Test JSON:\n" + t.toString(2));
            }

            // Start rendering test method
            sb.append("    @Test\n");
            sb.append("    public void ").append(safeMethodName).append("() {\n");

            sb.append("        given()\n");

            // If body exists and method is POST/PUT/PATCH, set JSON body
            if (t.has("body") && (method.equals("POST") || method.equals("PUT") || method.equals("PATCH"))) {
                Object bodyObj = t.get("body");
                String bodyStr = (bodyObj instanceof JSONObject) ? ((JSONObject) bodyObj).toString() : bodyObj.toString();
                sb.append("            .contentType(ContentType.JSON)\n");
                sb.append("            .body(\"").append(escape(bodyStr)).append("\")\n");
            } else if (t.has("request") && (method.equals("POST") || method.equals("PUT") || method.equals("PATCH"))) {
                JSONObject req = t.optJSONObject("request");
                if (req != null && req.has("body")) {
                    Object bodyObj = req.get("body");
                    String bodyStr = (bodyObj instanceof JSONObject) ? ((JSONObject) bodyObj).toString() : bodyObj.toString();
                    sb.append("            .contentType(ContentType.JSON)\n");
                    sb.append("            .body(\"").append(escape(bodyStr)).append("\")\n");
                }
            }

            sb.append("        .when()\n");
            sb.append("            .").append(method.toLowerCase()).append("(\"").append(escape(requestTarget)).append("\")\n");
            sb.append("        .then()\n");
            sb.append("            .statusCode(").append(expectedStatus).append(")\n");

            // Determine assertions: prefer 'assertions', then 'expected.bodyContains', then 'expected.body', then top-level bodyContains
            JSONObject assertionsSource = null;
            if (t.has("assertions") && t.optJSONObject("assertions") != null) {
                assertionsSource = t.optJSONObject("assertions");
            } else if (t.has("expected") && t.optJSONObject("expected") != null) {
                JSONObject exp = t.optJSONObject("expected");
                if (exp.has("bodyContains") && exp.optJSONObject("bodyContains") != null) {
                    assertionsSource = exp.optJSONObject("bodyContains");
                } else if (exp.has("body") && exp.optJSONObject("body") != null) {
                    assertionsSource = exp.optJSONObject("body");
                }
            } else if (t.has("bodyContains") && t.optJSONObject("bodyContains") != null) {
                assertionsSource = t.optJSONObject("bodyContains");
            }

            if (assertionsSource != null) {
                // flatten assertionsSource into json-path -> expected value
                Map<String, Object> flattened = new LinkedHashMap<>();
                flattenJson(assertionsSource, "", flattened);
                for (Map.Entry<String, Object> e : flattened.entrySet()) {
                    String jsonPath = e.getKey();
                    Object expected = e.getValue();
                    sb.append("            .body(\"").append(escape(jsonPath)).append("\", equalTo(");
                    if (expected instanceof Number || expected instanceof Boolean) {
                        sb.append(expected.toString());
                    } else {
                        sb.append("\"").append(escape(expected.toString())).append("\"");
                    }
                    sb.append("))\n");
                }
            }

            // jsonSchema handling (optional) - placeholder comment
            if (t.has("expectedResponseSchema") || t.has("jsonSchema")) {
                sb.append("            // TODO: validate json schema for this response using JsonSchemaValidator\n");
            }

            sb.append("        ;\n");
            sb.append("    }\n\n");
        }

        sb.append("}\n");

        return sb.toString();
    }

    private static String firstNonEmpty(String... vals) {
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    /**
     * Flatten a JSONObject into dot-delimited json-paths mapping to leaves.
     * Example: { "data": { "id": 2, "user": {"name":"x"} } } -> "data.id" -> 2, "data.user.name" -> "x"
     */
    private static void flattenJson(JSONObject obj, String prefix, Map<String, Object> out) {
        Iterator<String> keys = obj.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            Object v = obj.get(k);
            String newKey = prefix.isEmpty() ? k : (prefix + "." + k);
            if (v instanceof JSONObject) {
                flattenJson((JSONObject) v, newKey, out);
            } else if (v instanceof JSONArray) {
                // array-handling: place the whole array as expected (could be improved later)
                out.put(newKey, v.toString());
            } else {
                out.put(newKey, v);
            }
        }
    }

    private static String safeName(String id) {
        // replace non-alphanum with underscore, ensure does not start with digit
        String s = id.replaceAll("[^A-Za-z0-9_]", "_");
        if (s.isEmpty()) s = "testMethod";
        if (Character.isDigit(s.charAt(0))) s = "_" + s;
        return s;
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n");
    }
}
