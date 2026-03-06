# Cisteni HTML v casti `<body>...</body>`

Semestralni/skolni reseni v Jave pro cisteni HTML dokumentu pomoci regularnich vyrazu, `Pattern`, `Matcher` a bez HTML parseru.

## Co reseni dela

- cisti pouze obsah uvnitr `body`
- ponechava pouze povolene tagy a atributy
- nepovolene parove tagy odstranuje tak, ze smaze pouze obal tagu
- nepovolene neparove tagy odstranuje cele
- prevadi `style` atributy na generovane CSS tridy
- vklada vygenerovane CSS do `head`
- pokud `head` chybi, vytvori jej

## Hlavni tridy

- `src/main/java/org/example/HtmlRegexCleaner.java`
  - hlavni logika cisteni
- `src/main/java/org/example/Main.java`
  - ukazkove spusteni nad soubory `input.html` a `output.html`
- `src/test/java/org/example/HtmlRegexCleanerTest.java`
  - automaticky test hlavni funkcionality

## Strucny popis algoritmu

1. Regex najde cast mezi `<body ...>` a `</body>`.
2. Nad obsahem `body` probiha pruchod pres vsechny tagy pomoci `Pattern` a `Matcher`.
3. Pokud tag neni ve whitelistu:
   - nepovoleny void tag se odstrani cely
   - nepovoleny parovy tag se odstrani, ale text mezi tagy zustane
4. Pokud je tag povoleny:
   - ponechaji se jen atributy z whitelistu
   - `style` se normalizuje a prevede na CSS tridu `clsX`
5. Po vycisteni `body` se do `head` vlozi `<style>` blok s vygenerovanymi tridami.
6. Nakonec se dokument znovu slozi do vysledneho HTML.

## Omezeni regexoveho pristupu

Jde o skolni reseni nad validnim HTML, ne o obecny parser internetu.

- pocita s validnim vstupem
- pocita s beznymi tvary tagu a atributu
- neresi vsechny krajnipripady HTML specifikace

Pro robustni produkcni zpracovani HTML by byl vhodnejsi parser, ale pro ulohu z regularnich vyrazu je tento pristup obhajitelny a prehledny.

## Spusteni

Program cte:

- `input.html`

a vytvori:

- `output.html`

Ukazkove spusteni z IntelliJ:

1. Otevrit `Main.java`
2. Spustit metodu `main`

Ukazkove spusteni z terminalu:

```bash
./gradlew build
```

Pokud je potreba na tomto stroji pouzit kompatibilni JDK:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
./gradlew test
```

## Testovaci soubory

- `input.html` obsahuje ukazkova data s povolenymi i nepovolenymi tagy
- `output.html` je ukazka vysledku po vycisteni
