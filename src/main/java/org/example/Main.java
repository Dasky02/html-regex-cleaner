package org.example;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws Exception {
        // Ukazkove zpracovani souboru input.html -> output.html v koreni projektu.
        Path inputFile = Path.of("input.html");
        Path outputFile = Path.of("output.html");

        HtmlRegexCleaner cleaner = new HtmlRegexCleaner();
        cleaner.clean(inputFile, outputFile);

        System.out.println("Vyčištěný HTML soubor byl uložen do: " + outputFile.toAbsolutePath());
    }
}
