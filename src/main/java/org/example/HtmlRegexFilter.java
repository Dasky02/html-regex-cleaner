package org.example;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HtmlRegexFilter {
    public static void main(String[] args) {
        String html = """
                  <!doctype html>
                  <html lang="cs">
                  <head>
                    <meta charset="utf-8" />
                    <title>Test REGEX – odkazy a obrázky</title>
                                
                    <link rel="stylesheet" href="https://cdn.example.com/css/main.min.css">
                    <link rel='icon' href = '/assets/icons/favicon.png'>
                                
                    <script src="https://static.example.org/js/app.js"></script>
                    <script src = '/js/vendor/jquery.min.js' defer></script>
                  </head>
                                
                  <body>
                    <header>
                      <a href="https://news.example.cz/clanek/12345">Článek dne</a>
                      <a  href = '/rubrika/tech'  >Technologie</a>
                      <a href='mailto:info@example.cz'>Kontakt</a>
                      <a href="#sekce-1">Přejít na sekci</a>
                    </header>
                                
                    <main>
                      <h1>Ukázkový článek</h1>
                                
                      <p>
                        Podívej se na galerii:
                        <a href="https://media.example.cz/gallery?id=987&ref=home">Galerie</a>
                      </p>
                                
                      <figure>
                        <img src="https://images.example.com/photos/tinyhouse-01.webp" alt="Tiny house">
                        <img  src = '/uploads/2026/02/16/photo_02.jpg' alt='Detail'>
                        <img src='/img/icons/logo.svg' alt="Logo" />
                      </figure>
                                
                      <article>
                        <p>Další zdroje:</p>
                        <ul>
                          <li><a href="https://example.com/about">About</a></li>
                          <li><a href='/privacy-policy'>Privacy</a></li>
                          <li><a href = "https://example.net/docs/index.html#top">Docs</a></li>
                        </ul>
                      </article>
                                
                      <div class="promo">
                        <a class="btn" href="https://shop.example.cz/product/icecream?size=5L&flavor=vanilla">
                          Koupit zmrzlinu
                        </a>
                        <img class="banner" src='https://cdn.example.com/banners/sale-2026.png'>
                      </div>
                    </main>
                                
                    <footer>
                      <a href="https://twitter.com/example">Twitter</a>
                      <a href='https://instagram.com/example'>Instagram</a>
                      <img src="data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAUA..." alt="Inline image (data URI)">
                    </footer>
                  </body>
                  </html>
                """;

        Pattern hrefPattern = Pattern.compile("(?i)\\bhref\\s*=\\s*(['\"])(.*?)\\1");
        Pattern srcPattern  = Pattern.compile("(?i)\\bsrc\\s*=\\s*(['\"])(.*?)\\1");

        System.out.println("Odkazy (href):");
        Matcher hrefMatcher = hrefPattern.matcher(html);
        while (hrefMatcher.find()) {
            System.out.println(hrefMatcher.group(2));
        }

        System.out.println();
        System.out.println("Zdroje (src):");
        Matcher srcMatcher = srcPattern.matcher(html);
        while (srcMatcher.find()) {
            System.out.println(srcMatcher.group(2));
        }
    }
}
