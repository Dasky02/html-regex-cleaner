package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HtmlRegexCleanerTest {

    @Test
    void cleansHtmlBodyUsingRegexesAndMovesStylesToHead() {
        String html = """
                <!doctype html>
                <html>
                <body>
                    <div id="x" style="color:red; font-weight:bold;">
                        <custom-tag data-test="1">
                            Text
                            <span style="font-weight: bold; color: red;">A</span>
                        </custom-tag>
                        <p onclick="hack()" style="font-size: 16px;">B</p>
                        <img src="img.png" alt="img" style="border: 1px solid black;" onclick="hack()">
                        <iframe src="https://example.com">Video</iframe>
                    </div>
                </body>
                </html>
                """;

        HtmlRegexCleaner cleaner = new HtmlRegexCleaner();
        String cleanedHtml = cleaner.cleanHtml(html);

        assertTrue(cleanedHtml.contains("<style type=\"text/css\">"));
        assertTrue(cleanedHtml.contains("color: red"));
        assertTrue(cleanedHtml.contains("font-weight: bold"));
        assertTrue(cleanedHtml.contains("font-size: 16px"));
        assertTrue(cleanedHtml.contains("border: 1px solid black"));
        assertTrue(cleanedHtml.contains("<div class=\"cls"));
        assertTrue(cleanedHtml.contains("<span class=\"cls"));
        assertTrue(cleanedHtml.contains("<p class=\"cls"));
        assertTrue(cleanedHtml.contains("<img src=\"img.png\" alt=\"img\" class=\"cls"));
        assertTrue(cleanedHtml.contains("Text"));
        assertTrue(cleanedHtml.contains("Video"));

        assertFalse(cleanedHtml.contains("onclick="));
        assertFalse(cleanedHtml.contains("style="));
        assertFalse(cleanedHtml.contains("id=\"x\""));
        assertFalse(cleanedHtml.contains("<custom-tag"));
        assertFalse(cleanedHtml.contains("</custom-tag>"));
        assertFalse(cleanedHtml.contains("<iframe"));
        assertFalse(cleanedHtml.contains("</iframe>"));
    }
}
