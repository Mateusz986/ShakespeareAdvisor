# Which Shakespeare Play Should You See? (system regułowy w Drools)

System ekspercki zbudowany na podstawie grafu *"Which Shakespeare Play Should You See?"* (Mya Gosling, goodticklebrain.com, © 2016). Użytkownik odpowiada na kolejne pytania, a reguły Drools dobierają następne pytanie na podstawie dotychczasowych odpowiedzi, aż dojdą do rekomendowanej sztuki.

## Środowisko

| Element | Wersja |
| :--- | :--- |
| **Java** | JDK 11 |
| **Drools / KIE** | 7.46.0.Final (z Mavena, patrz `pom.xml`) |
| **Budowanie** | Maven (projekt Eclipse z naturą m2e) |
| **Eclipse IDE** | _uzupełnić: wersja Eclipse użyta do pracy nad projektem_ |

Wszystkie biblioteki pobiera Maven, żadne niestandardowe biblioteki nie są potrzebne.

## Import i uruchomienie (Eclipse)

1. `File > Import > Maven > Existing Maven Projects`, wskazać folder projektu (działa też `Existing Projects into Workspace`, jeśli zainstalowany jest m2e).
2. Poczekać, aż Maven pobierze zależności.
3. Uruchomić klasę `shakespeare.Main` (`Run As > Java Application`).

Z wiersza poleceń:
```bash
mvn compile exec:java -Dexec.mainClass=shakespeare.Main
```

Test przechodzący przez **wszystkie** możliwe dialogi (bez GUI, ze skryptowanym „użytkownikiem”):
```bash
mvn test
```
*(lub `Run As > JUnit Test` na `DialogueExplorationTest`)* — sprawdza, że baza wiedzy się kompiluje, żaden dialog nie utyka, każda sztuka zadeklarowana w DRL jest osiągalna, a „Start again” wraca do pierwszego pytania.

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
src/main/resources/shakespeare/kb/Shakespeare.drl   cała wiedza przedmiotowa i reguły
src/main/resources/META-INF/kmodule.xml             definicja KieBase / KieSession
src/main/java/shakespeare/Main.java                 start: KieContainer, sesja, global "ui"
src/main/java/shakespeare/ui/QuestionnaireView.java interfejs GUI widziany przez reguły
src/main/java/shakespeare/ui/ScreenContent.java     bezosobowy nośnik danych jednego ekranu
src/main/java/shakespeare/ui/SwingQuestionnaireView.java  okno Swing (radio buttony / check boxy)
src/test/java/shakespeare/DialogueExplorationTest.java    test wszystkich ścieżek
```

## Jak projekt spełnia wymagania

* **Modularność (wiedza w DRL, GUI w Javie).** Pytania, odpowiedzi, sztuki, a nawet napisy na przyciskach i tytuł okna to typy wyliczeniowe zadeklarowane w `Shakespeare.drl` (`Question`, `Answer`, `Play`, `Caption`, `ChoiceType`). Java nie zawiera żadnej treści przedmiotowej: `SwingQuestionnaireView` dostaje wszystko w obiekcie `ScreenContent` i zwraca tylko numery zaznaczonych opcji. Nie ma osobnych plików zasobowych, bo wszystkie teksty są w DRL.
* **Ogólna klasa stanu GUI.** `declare GuiState` w DRL przechowuje pytanie, listę opcji, typ wyboru (`RADIO_BUTTONS` / `CHECK_BOXES`), opcję domyślną i wybraną odpowiedź. Reguła `Present screen` przekazuje ją do GUI (funkcja `showScreen`, analogicznie do `requireTank()` / `doCheckout()` z PetStore), a `Record reply` zamienia wybór na fakty `Reply`.
* **Kontekst w regułach pytań.** Każda reguła `Ask ...` ma w części `when` odpowiedź, po której pytanie ma sens (np. `Reply( answer == Answer.LAUGH )` poprzedza pytanie o morderstwa i kanibalizm). Nie ma licznika kroków ani zaszytej kolejności pytań.
* **Brak faktów sterujących.** Fakty to wyłącznie `GuiState` (opis ekranu i odpowiedź), `Reply` (co powiedział użytkownik) i `Verdict` (wniosek). Nie ma `agenda-group` ani flag kroków.
* **Spójność danych.** Odpowiedzi to stałe wyliczeniowe o czytelnych nazwach (`Answer.DEATH_TOLL_MODERATE`, `Answer.EVERYONE_HATES_ME`), w tej samej postaci w całej bazie wiedzy. Przez granicę Java/Drools przechodzą tylko teksty do wyświetlenia i indeksy opcji.
* **Decyzje tylko w warunkach reguł.** W częściach `then` nie ma `if`, `?:` ani pętli przetwarzających dane przedmiotowe. Pętle występują wyłącznie w funkcjach obsługi GUI (budowa listy tekstów, zamiana indeksów na odpowiedzi, czyszczenie pamięci przy restarcie).
* **Rozwiązania jako reguły.** Każda sztuka jest wnioskiem odpowiedniej reguły `Verdict ...` (36 reguł, bo *Titus Andronicus* ma dwie ścieżki). Nie ma faktów początkowych z gotowymi rozwiązaniami ani `query`.
* **Naturalna forma odpowiedzi.** Wszystkie pytania z grafu są jednokrotnego wyboru, więc używane są radio buttony (żadnych list rozwijanych). GUI obsługuje też wielokrotny wybór (check boxy), wystarczy zadeklarować ekran z `ChoiceType.CHECK_BOXES`.

## Interpretacja grafu i przypadki brzegowe

```mermaid
flowchart LR
    Q1["Pytanie: EXCOMMUNICATION"] -- "Um, I dunno..." --> Q2["Pytanie: EXCOMMUNICATION_TRUST_ME<br/>(No, it really is. Trust me.)"]
    Q2 -- "te same odpowiedzi" --> Next["Dalsza ścieżka"]

    Result["Ekran wyniku (Verdict)"] -- "None of these suits me" --> Q3["Pytanie: NOTHING_APPEALS"]
    Q3 --> P1(["Pericles, Prince of Tyre"])
    Q3 --> P2(["The Two Noble Kinsmen"])
    Result -- "Start again" --> Start["Pierwsze pytanie"]
    Result -- "Quit" --> End(["Koniec programu"])
```

* **Ścieżka wątpliwości:** `"Um, I dunno..."` prowadzi przez dymek `"No, it really is. Trust me."` do tego samego pytania o ekskomunikę. Jest to osobne pytanie `EXCOMMUNICATION_TRUST_ME` z tymi samymi odpowiedziami co `EXCOMMUNICATION`.
* **Odizolowane sztuki:** Dwa owale na dole grafu (*Pericles, Prince of Tyre* oraz *The Two Noble Kinsmen*) nie mają strzałki wejściowej. Podpięto je do ekranu z wynikiem: opcja `"None of these suits me"` zadaje pytanie `NOTHING_APPEALS`, a jego dwie odpowiedzi to właśnie te owale. Dzięki temu osiągalnych jest wszystkie 35 sztuk z grafu.
* **Nawigacja końcowa:** Po wyniku można zacząć od nowa (`"Start again"`) albo zamknąć program (`"Quit"`).
