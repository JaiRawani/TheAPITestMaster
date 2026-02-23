package com.apimaster.utils;

public class JsonExtractor {
    public static String extractJson(String text) {
        if (text == null) return null;
        String t = text.trim();

        // If wrapped in triple backticks, try to remove the outer fences.
        if (t.startsWith("```")) {
            int lastFence = t.lastIndexOf("```");
            if (lastFence > 3) {
                // If there's a language tag like ```json\n, skip the first line
                int firstNewline = t.indexOf('\n');
                if (firstNewline > 0 && firstNewline < lastFence) {
                    t = t.substring(firstNewline + 1, lastFence).trim();
                } else {
                    t = t.substring(3, lastFence).trim();
                }
            } else {
                t = t.substring(3).trim();
            }
        }

        int idxObj = indexOfTopLevel(t, '{');
        int idxArr = indexOfTopLevel(t, '[');

        int start = -1;
        char open = 0;
        if (idxObj >= 0 && (idxArr < 0 || idxObj < idxArr)) {
            start = idxObj; open = '{';
        } else if (idxArr >= 0) {
            start = idxArr; open = '[';
        }

        if (start < 0) return null;

        char close = (open == '{') ? '}' : ']';
        int depth = 0;
        boolean inString = false;
        char stringChar = 0;

        for (int i = start; i < t.length(); i++) {
            char c = t.charAt(i);
            if (!inString && (c == '"' || c == '\'')) {
                inString = true;
                stringChar = c;
                continue;
            }
            if (inString) {
                if (c == '\\') { // skip escaped char
                    i++;
                    continue;
                }
                if (c == stringChar) {
                    inString = false;
                    continue;
                }
                continue;
            }

            if (c == open) depth++;
            else if (c == close) {
                depth--;
                if (depth == 0) {
                    return t.substring(start, i + 1).trim();
                }
            }
        }

        return null;
    }

    // find index of first top-level occurrence of ch (ignoring ones inside strings/escapes)
    private static int indexOfTopLevel(String s, char ch) {
        boolean inString = false;
        char stringChar = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!inString && (c == '"' || c == '\'')) {
                inString = true;
                stringChar = c;
                continue;
            }
            if (inString) {
                if (c == '\\') {
                    i++; // skip escaped char
                    continue;
                }
                if (c == stringChar) {
                    inString = false;
                }
                continue;
            }
            if (c == ch) return i;
        }
        return -1;
    }
}
