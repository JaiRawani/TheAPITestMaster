package com.apimaster.utils;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CurlParser {
    private static final Pattern HEADER_PATTERN = Pattern.compile("-H\\s+'?\"?([^:]+):\\s*(.*?)'?\"?(?:\\s|$)");
    private static final Pattern DATA_PATTERN = Pattern.compile("(-d|--data|--data-raw|--data-binary)\\s+'?\"?(\\{.*?\\}|\\[.*?\\]|.*?)'?\"?(?:\\s|$)");
    private static final Pattern METHOD_PATTERN = Pattern.compile("-X\\s+(GET|POST|PUT|DELETE|PATCH)", Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_PATTERN = Pattern.compile("(https?://[^'\"\\s]+)");

    public static ParsedEndpoint parse(String curl) {
        String method = null;
        Matcher m = METHOD_PATTERN.matcher(curl);
        if (m.find()) method = m.group(1).toUpperCase();

        Matcher dataMatcher = DATA_PATTERN.matcher(curl);
        String body = null;
        if (dataMatcher.find()) {
            body = dataMatcher.group(2).trim();
        }

        if (method == null) {
            method = (body != null) ? "POST" : "GET";
        }

        Matcher urlM = URL_PATTERN.matcher(curl);
        String url = null;
        if (urlM.find()) {
            url = urlM.group(1);
        } else {
            throw new IllegalArgumentException("No URL found in curl: " + curl);
        }

        Map<String, String> headers = new LinkedHashMap<>();
        Matcher h = HEADER_PATTERN.matcher(curl);
        while (h.find()) {
            String k = h.group(1).trim();
            String v = h.group(2).trim();
            headers.put(k, v);
        }

        Object parsedBody = null;
        if (body != null) {
            String t = body.trim();
            try {
                if (t.startsWith("{") || t.startsWith("[")) parsedBody = new JSONObject(t);
                else parsedBody = t;
            } catch (JSONException je) {
                parsedBody = t;
            }
        }

        String baseUri = url;
        String path = "/";
        Map<String, String> queryParams = new LinkedHashMap<>();
        try {
            URI u = new URI(url);
            baseUri = u.getScheme() + "://" + u.getHost();
            if (u.getPort() != -1) baseUri += ":" + u.getPort();
            path = (u.getPath() == null || u.getPath().isEmpty()) ? "/" : u.getPath();
            String query = u.getQuery();
            if (query != null) {
                String[] parts = query.split("&");
                for (String p : parts) {
                    String[] kv = p.split("=", 2);
                    queryParams.put(kv[0], kv.length > 1 ? kv[1] : "");
                }
            }
        } catch (URISyntaxException e) {
            // fallback: leave baseUri as url, path as "/"
        }

        Map<String, Object> pathParams = new LinkedHashMap<>();
        String[] segments = path.split("/");
        StringBuilder normPath = new StringBuilder();
        for (String seg : segments) {
            if (seg.isEmpty()) continue;
            if (seg.matches("\\d+")) {
                normPath.append("/{id}");
                pathParams.put("id", Integer.parseInt(seg));
            } else if (seg.matches("[0-9a-fA-F\\-]{8,}")) {
                normPath.append("/{id}");
                pathParams.put("id", seg);
            } else {
                normPath.append("/").append(seg);
            }
        }
        String normalizedPath = normPath.length() == 0 ? "/" : normPath.toString();

        ParsedEndpoint ep = new ParsedEndpoint();
        ep.method = method;
        ep.fullUrl = url;
        ep.baseUri = baseUri;
        ep.path = normalizedPath;
        ep.pathParams = pathParams;
        ep.queryParams = queryParams;
        ep.headers = headers;
        ep.body = parsedBody;

        return ep;
    }

    public static class ParsedEndpoint {
        public String method;
        public String fullUrl;
        public String baseUri;
        public String path;
        public Map<String, Object> pathParams;
        public Map<String, String> queryParams;
        public Map<String, String> headers;
        public Object body;
    }
}
