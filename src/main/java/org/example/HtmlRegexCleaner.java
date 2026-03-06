package org.example;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HtmlRegexCleaner {

    private static final Pattern BODY_PATTERN = Pattern.compile(
            "(?is)(.*?)(<body\\b[^>]*>)(.*?)(</body\\s*>)(.*)"
    );

    private static final Pattern TAG_PATTERN = Pattern.compile(
            "(?is)<\\s*(/)?\\s*([a-zA-Z][a-zA-Z0-9]*)\\b([^<>]*?)(/?)\\s*>"
    );

    private static final Pattern ATTRIBUTE_PATTERN = Pattern.compile(
            "(?is)([a-zA-Z_:][-a-zA-Z0-9_:.]*)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s\"'>/]+)"
    );

    private final Map<String, Set<String>> allowedAttributesByTag;
    private final Set<String> voidTags;

    public HtmlRegexCleaner() {
        this(createDefaultAllowedAttributes(), createDefaultVoidTags());
    }

    public HtmlRegexCleaner(Map<String, Set<String>> allowedAttributesByTag, Set<String> voidTags) {
        this.allowedAttributesByTag = copyWhitelist(allowedAttributesByTag);
        this.voidTags = new LinkedHashSet<>(toLowerCaseSet(voidTags));
    }

    public void clean(Path inputFile, Path outputFile) throws IOException {
        String html = Files.readString(inputFile, StandardCharsets.UTF_8);
        String cleanedHtml = cleanHtml(html);

        Path parent = outputFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputFile, cleanedHtml, StandardCharsets.UTF_8);
    }

    public String cleanHtml(String html) {
        BodySection bodySection = extractBody(html);
        if (bodySection == null) {
            return html;
        }

        LinkedHashMap<String, String> styleToClass = new LinkedHashMap<>();
        String cleanedBody = sanitizeBody(bodySection.bodyContent, styleToClass);
        String documentWithBody = bodySection.beforeBody
                + bodySection.bodyOpenTag
                + cleanedBody
                + bodySection.bodyCloseTag
                + bodySection.afterBody;

        return injectStylesIntoHead(documentWithBody, styleToClass);
    }

    private BodySection extractBody(String html) {
        Matcher matcher = BODY_PATTERN.matcher(html);
        if (!matcher.matches()) {
            return null;
        }

        return new BodySection(
                matcher.group(1),
                matcher.group(2),
                matcher.group(3),
                matcher.group(4),
                matcher.group(5)
        );
    }

    private String sanitizeBody(String bodyContent, Map<String, String> styleToClass) {
        Matcher matcher = TAG_PATTERN.matcher(bodyContent);
        StringBuilder cleaned = new StringBuilder();
        Deque<TagFrame> tagStack = new ArrayDeque<>();
        int lastIndex = 0;
        int classCounter = 1;

        while (matcher.find()) {
            cleaned.append(bodyContent, lastIndex, matcher.start());

            boolean closingTag = matcher.group(1) != null;
            String tagName = matcher.group(2).toLowerCase(Locale.ROOT);
            String rawAttributes = matcher.group(3) == null ? "" : matcher.group(3);
            boolean selfClosing = !matcher.group(4).isEmpty() || voidTags.contains(tagName);

            if (closingTag) {
                handleClosingTag(tagName, tagStack, cleaned);
            } else if (allowedAttributesByTag.containsKey(tagName)) {
                SanitizedTag sanitizedTag = sanitizeTag(tagName, rawAttributes, selfClosing, styleToClass, classCounter);
                classCounter = sanitizedTag.nextClassCounter;
                cleaned.append(sanitizedTag.renderedTag);

                if (!selfClosing) {
                    tagStack.push(new TagFrame(tagName, true));
                }
            } else if (selfClosing) {
                // Nepovoleny void/self-closing tag se odstrani cely.
            } else {
                // Nepovoleny parovy tag odstranime, ale jeho text a potomci zustanou.
                tagStack.push(new TagFrame(tagName, false));
            }

            lastIndex = matcher.end();
        }

        cleaned.append(bodyContent.substring(lastIndex));

        while (!tagStack.isEmpty()) {
            TagFrame frame = tagStack.pop();
            if (frame.emitClosingTag) {
                cleaned.append("</").append(frame.tagName).append(">");
            }
        }

        return cleaned.toString();
    }

    private void handleClosingTag(String tagName, Deque<TagFrame> tagStack, StringBuilder cleaned) {
        if (tagStack.isEmpty()) {
            return;
        }

        Deque<TagFrame> buffer = new ArrayDeque<>();
        TagFrame matchingFrame = null;

        while (!tagStack.isEmpty()) {
            TagFrame current = tagStack.pop();
            if (current.tagName.equals(tagName)) {
                matchingFrame = current;
                break;
            }
            buffer.push(current);
        }

        while (!buffer.isEmpty()) {
            tagStack.push(buffer.pop());
        }

        if (matchingFrame != null && matchingFrame.emitClosingTag) {
            cleaned.append("</").append(tagName).append(">");
        }
    }

    private SanitizedTag sanitizeTag(String tagName,
                                     String rawAttributes,
                                     boolean selfClosing,
                                     Map<String, String> styleToClass,
                                     int classCounter) {
        Set<String> allowedAttributes = allowedAttributesByTag.get(tagName);
        List<AttributeData> preservedAttributes = new ArrayList<>();
        String classValue = null;
        String styleValue = null;

        Matcher attributeMatcher = ATTRIBUTE_PATTERN.matcher(rawAttributes);
        while (attributeMatcher.find()) {
            String attributeName = attributeMatcher.group(1).toLowerCase(Locale.ROOT);
            String attributeValue = stripQuotes(attributeMatcher.group(2));

            if ("style".equals(attributeName)) {
                styleValue = attributeValue;
                continue;
            }

            if (!allowedAttributes.contains(attributeName)) {
                continue;
            }

            if ("class".equals(attributeName)) {
                classValue = attributeValue;
            } else {
                preservedAttributes.add(new AttributeData(attributeName, attributeValue));
            }
        }

        String normalizedStyle = normalizeStyle(styleValue);
        if (!normalizedStyle.isBlank()) {
            String generatedClass = styleToClass.get(normalizedStyle);
            if (generatedClass == null) {
                generatedClass = "cls" + classCounter++;
                styleToClass.put(normalizedStyle, generatedClass);
            }
            classValue = mergeClasses(classValue, generatedClass);
        }

        StringBuilder sanitizedTag = new StringBuilder();
        sanitizedTag.append('<').append(tagName);

        for (AttributeData attribute : preservedAttributes) {
            sanitizedTag.append(' ')
                    .append(attribute.name)
                    .append("=\"")
                    .append(escapeAttribute(attribute.value))
                    .append('"');
        }

        if (classValue != null && !classValue.isBlank()) {
            sanitizedTag.append(" class=\"")
                    .append(escapeAttribute(classValue))
                    .append('"');
        }

        if (selfClosing && !voidTags.contains(tagName)) {
            sanitizedTag.append(" />");
        } else {
            sanitizedTag.append('>');
        }

        return new SanitizedTag(sanitizedTag.toString(), classCounter);
    }

    private String mergeClasses(String originalClasses, String generatedClass) {
        LinkedHashSet<String> classes = new LinkedHashSet<>();

        if (originalClasses != null && !originalClasses.isBlank()) {
            for (String token : originalClasses.trim().split("\\s+")) {
                if (!token.isBlank()) {
                    classes.add(token);
                }
            }
        }

        classes.add(generatedClass);
        return String.join(" ", classes);
    }

    private String normalizeStyle(String styleValue) {
        if (styleValue == null || styleValue.isBlank()) {
            return "";
        }

        String[] declarations = styleValue.split(";");
        Map<String, String> normalizedDeclarations = new TreeMap<>();

        // Sjednoceni poradi vlastnosti pomaha znovu pouzit stejnou CSS tridu.
        for (String declaration : declarations) {
            String trimmedDeclaration = declaration.trim();
            if (trimmedDeclaration.isEmpty()) {
                continue;
            }

            int separatorIndex = trimmedDeclaration.indexOf(':');
            if (separatorIndex <= 0 || separatorIndex >= trimmedDeclaration.length() - 1) {
                continue;
            }

            String property = trimmedDeclaration.substring(0, separatorIndex).trim().toLowerCase(Locale.ROOT);
            String value = trimmedDeclaration.substring(separatorIndex + 1).trim();

            if (!property.isEmpty() && !value.isEmpty()) {
                normalizedDeclarations.put(property, value);
            }
        }

        StringBuilder normalizedStyle = new StringBuilder();
        for (Map.Entry<String, String> entry : normalizedDeclarations.entrySet()) {
            if (normalizedStyle.length() > 0) {
                normalizedStyle.append("; ");
            }
            normalizedStyle.append(entry.getKey()).append(": ").append(entry.getValue());
        }

        return normalizedStyle.toString();
    }

    private String injectStylesIntoHead(String html, Map<String, String> styleToClass) {
        if (styleToClass.isEmpty()) {
            return html;
        }

        String styleBlock = "<style type=\"text/css\">\n" + buildCssRules(styleToClass) + "\n</style>";
        Pattern headClosingPattern = Pattern.compile("(?is)</head\\s*>");
        Matcher headMatcher = headClosingPattern.matcher(html);

        if (headMatcher.find()) {
            return headMatcher.replaceFirst(Matcher.quoteReplacement(styleBlock + "\n</head>"));
        }

        Pattern htmlOpeningPattern = Pattern.compile("(?is)<html\\b[^>]*>");
        Matcher htmlMatcher = htmlOpeningPattern.matcher(html);
        if (htmlMatcher.find()) {
            return html.substring(0, htmlMatcher.end())
                    + "\n<head>\n"
                    + styleBlock
                    + "\n</head>"
                    + html.substring(htmlMatcher.end());
        }

        Pattern bodyOpeningPattern = Pattern.compile("(?is)<body\\b[^>]*>");
        Matcher bodyMatcher = bodyOpeningPattern.matcher(html);
        if (bodyMatcher.find()) {
            return html.substring(0, bodyMatcher.start())
                    + "<head>\n"
                    + styleBlock
                    + "\n</head>\n"
                    + html.substring(bodyMatcher.start());
        }

        return "<head>\n" + styleBlock + "\n</head>\n" + html;
    }

    private String buildCssRules(Map<String, String> styleToClass) {
        StringBuilder css = new StringBuilder();

        for (Map.Entry<String, String> entry : styleToClass.entrySet()) {
            css.append('.')
                    .append(entry.getValue())
                    .append(" { ")
                    .append(entry.getKey())
                    .append("; }")
                    .append(System.lineSeparator());
        }

        return css.toString().trim();
    }

    private String stripQuotes(String value) {
        if (value == null || value.length() < 2) {
            return value == null ? "" : value;
        }

        char first = value.charAt(0);
        char last = value.charAt(value.length() - 1);
        if ((first == '"' && last == '"') || (first == '\'' && last == '\'')) {
            return value.substring(1, value.length() - 1);
        }

        return value;
    }

    private String escapeAttribute(String value) {
        return value.replace("&", "&amp;").replace("\"", "&quot;");
    }

    private static Map<String, Set<String>> createDefaultAllowedAttributes() {
        Map<String, Set<String>> whitelist = new LinkedHashMap<>();

        whitelist.put("div", attributes("class"));
        whitelist.put("span", attributes("class"));
        whitelist.put("p", attributes("class"));
        whitelist.put("a", attributes("href", "title", "class"));
        whitelist.put("img", attributes("src", "alt", "class", "width", "height"));
        whitelist.put("ul", attributes("class"));
        whitelist.put("ol", attributes("class"));
        whitelist.put("li", attributes("class"));
        whitelist.put("b", attributes("class"));
        whitelist.put("i", attributes("class"));
        whitelist.put("strong", attributes("class"));
        whitelist.put("em", attributes("class"));
        whitelist.put("h1", attributes("class"));
        whitelist.put("h2", attributes("class"));
        whitelist.put("h3", attributes("class"));
        whitelist.put("h4", attributes("class"));
        whitelist.put("h5", attributes("class"));
        whitelist.put("h6", attributes("class"));
        whitelist.put("br", attributes());

        return whitelist;
    }

    private static Set<String> createDefaultVoidTags() {
        return new LinkedHashSet<>(Set.of("br", "img", "hr", "meta", "link", "input"));
    }

    private static Set<String> attributes(String... names) {
        LinkedHashSet<String> attributes = new LinkedHashSet<>();
        for (String name : names) {
            attributes.add(name.toLowerCase(Locale.ROOT));
        }
        return attributes;
    }

    private static Map<String, Set<String>> copyWhitelist(Map<String, Set<String>> source) {
        LinkedHashMap<String, Set<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : source.entrySet()) {
            copy.put(entry.getKey().toLowerCase(Locale.ROOT), toLowerCaseSet(entry.getValue()));
        }
        return copy;
    }

    private static LinkedHashSet<String> toLowerCaseSet(Set<String> values) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (String value : values) {
            result.add(value.toLowerCase(Locale.ROOT));
        }
        return result;
    }

    private static final class BodySection {
        private final String beforeBody;
        private final String bodyOpenTag;
        private final String bodyContent;
        private final String bodyCloseTag;
        private final String afterBody;

        private BodySection(String beforeBody,
                            String bodyOpenTag,
                            String bodyContent,
                            String bodyCloseTag,
                            String afterBody) {
            this.beforeBody = beforeBody;
            this.bodyOpenTag = bodyOpenTag;
            this.bodyContent = bodyContent;
            this.bodyCloseTag = bodyCloseTag;
            this.afterBody = afterBody;
        }
    }

    private static final class TagFrame {
        private final String tagName;
        private final boolean emitClosingTag;

        private TagFrame(String tagName, boolean emitClosingTag) {
            this.tagName = tagName;
            this.emitClosingTag = emitClosingTag;
        }
    }

    private static final class AttributeData {
        private final String name;
        private final String value;

        private AttributeData(String name, String value) {
            this.name = name;
            this.value = value;
        }
    }

    private static final class SanitizedTag {
        private final String renderedTag;
        private final int nextClassCounter;

        private SanitizedTag(String renderedTag, int nextClassCounter) {
            this.renderedTag = renderedTag;
            this.nextClassCounter = nextClassCounter;
        }
    }
}
