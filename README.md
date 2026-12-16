# Which Shakespeare Play Should You See? (system regułowy w Drools)

System ekspercki oparty na schemacie *"Which Shakespeare Play Should You See?"* (Mya Gosling, goodticklebrain.com, © 2016). Aplikacja przeprowadza użytkownika przez serię pytań – reguły w Drools na bieżąco analizują dotychczasowe odpowiedzi i dobierają kolejne kroki, aż trafią na konkretną sztukę Szekspira do polecenia.

## Środowisko i wymagania

| Element | Wersja / Szczegóły |
| :--- | :--- |
| **Java** | JDK 11 |
| **Drools / KIE** | 7.46.0.Final (pobierane przez Mavena, patrz `pom.xml`) |
| **Budowanie** | Maven (projekt Eclipse z obsługą m2e) |
| **Eclipse IDE** | _uzupełnić: wersja Eclipse użyta przy projekcie_ |

Wszystkie zależności ogarnia Maven – nie trzeba ręcznie dorzucać żadnych zewnętrznych JAR-ów.

## Jak zaimportować i odpalić (Eclipse)

1. Wybierz `File > Import > Maven > Existing Maven Projects` i wskaż główny folder projektu (zadziała też zwykłe `Existing Projects into Workspace`, jeśli masz wtyczkę m2e).
2. Daj chwilę Mavenowi na pobranie wszystkich zależności.
3. Uruchom klasę `shakespeare.Main` (`Run As > Java Application`).

Alternatywnie z terminala:
```bash
mvn compile exec:java -Dexec.mainClass=shakespeare.Main
```

**Testy automatyczne (przejście wszystkich ścieżek):**
```bash
mvn test
```
*(lub `Run As > JUnit Test` na klasie `DialogueExplorationTest`)* – test symuluje użytkownika bez odpalania okienek i przeklikuje **wszystkie** możliwe kombinacje dialogów. Sprawdza przy tym, czy baza wiedzy poprawnie się kompiluje, czy żadna ścieżka nie wpada w ślepy zaułek, czy da się dojść do każdej z 35 sztuk oraz czy opcja „Start again” poprawnie resetuje stan.

## Architektura i przepływ sterowania

```mermaid
flowchart TD
    subgraph Drools["Baza wiedzy (Shakespeare.drl)"]
        Ask["Reguły pytań (Ask ...)"] --> GuiState["Fakt: GuiState<br/>(pytanie, opcje, ChoiceType)"]
        GuiState --> Present["Reguła: Present screen"]
        Record["Reguła: Record reply"] --> Reply["Fakt: Reply(answer)"]
        Reply --> Ask
        Reply --> VerdictRule["Reguły wniosków (Verdict ...)"]
        VerdictRule --> Verdict["Fakt: Verdict (35 sztuk)"]
    end

    subgraph Java["Warstwa prezentacji (Swing / Test)"]
        View["QuestionnaireView<br/>(SwingQuestionnaireView)"]
    end

    Present -- "showScreen(ScreenContent)" --> View
    View -- "indeksy zaznaczonych opcji" --> Record
```

## Struktura projektu

```text
src/main/resources/shakespeare/kb/Shakespeare.drl   cała logika, teksty i reguły systemu
src/main/resources/META-INF/kmodule.xml             konfiguracja KieBase i KieSession
src/main/java/shakespeare/Main.java                 punkt startowy: inicjalizacja KIE, sesji i globala "ui"
src/main/java/shakespeare/ui/QuestionnaireView.java interfejs widoku wystawiony dla reguł
src/main/java/shakespeare/ui/ScreenContent.java     proste DTO z danymi pojedynczego ekranu
src/main/java/shakespeare/ui/SwingQuestionnaireView.java
