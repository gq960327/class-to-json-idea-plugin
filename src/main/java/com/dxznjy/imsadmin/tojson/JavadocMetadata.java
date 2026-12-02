package com.dxznjy.imsadmin.tojson;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Metadata parser that keeps line boundaries between JavaDoc tags. */
final class JavadocMetadata {
    private static final Pattern EXAMPLE = Pattern.compile(
            "(?m)^\\s*@example(?:\\s+\\S+)?[ \\t]+(.*?)(?=^\\s*@\\w+|\\z)",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);

    private JavadocMetadata() {
    }

    static String description(String comment) {
        String body = clean(comment);
        Matcher tag = Pattern.compile("(?m)^\\s*@\\w+").matcher(body);
        if (tag.find()) {
            body = body.substring(0, tag.start());
        }
        return body.replaceAll("\\s*\\R\\s*", " ").trim();
    }

    static String example(String comment) {
        String body = clean(comment);
        if (!body.contains("\n") && !body.contains("\r")) {
            Matcher inline = Pattern.compile("(?:^|\\s)@example\\s+(.*?)(?=\\s+@\\w+|$)").matcher(body);
            return inline.find() ? inline.group(1).trim() : null;
        }
        Matcher matcher = EXAMPLE.matcher(body);
        if (!matcher.find()) {
            return null;
        }
        String result = matcher.group(1).replaceAll("\\s*\\R\\s*", " ").trim();
        return result.isEmpty() ? null : result;
    }

    private static String clean(String comment) {
        String[] lines = comment.replaceFirst("^/\\*\\*", "")
                .replaceFirst("\\*/$", "").split("\\R", -1);
        StringBuilder body = new StringBuilder();
        for (String line : lines) {
            body.append(line.replaceFirst("^\\s*\\* ?", "")).append('\n');
        }
        return body.toString().trim();
    }
}
