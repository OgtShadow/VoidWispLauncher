# VoidWispLauncher

launcher dla androida. lekki minimalistyczny i nastawiony na wydajność.

## Technologie

Kotlin

## Przygotowanie środowiska i testów (nowe urządzenie)

Projekt buduje się z JDK 17, Gradle Wrapperem i Android SDK. Na komputerze
testowym zainstaluj Android Studio w kanale Stable albo skonfiguruj SDK z
wiersza poleceń. Android Studio jest opcjonalne, jeśli używasz Gradle Wrappera.

Wersje użyte przy rozpoczęciu implementacji:

- JDK 17
- Gradle 9.6.0 (przez dołączony do projektu Gradle Wrapper)
- Android Gradle Plugin 9.5.3
- Kotlin/Compose Compiler Gradle Plugin 2.5.0
- Compose BOM 2026.12.00
- Android SDK Platform 37.2 (Android 17 QPR2; aktualny Compose BOM wymaga
  kompilacji co najmniej z API 37.1); `targetSdk` 37 (najnowsze stabilne API
  w chwili rozpoczęcia prac), `minSdk` 31
- Android SDK Build-Tools 37.0.0 i Platform-Tools (`adb`)
- AndroidX DataStore Preferences 1.3.0 (pobierane automatycznie przez Gradle)
- Testy parsera pogody używają `org.json:json:20250107` (pobierane przez Gradle)

### Instalacja SDK z wiersza poleceń (Linux)

1. Zainstaluj JDK 17 oraz `curl` i `unzip` przy użyciu menedżera pakietów
   systemu.
2. Pobierz oficjalne Android SDK Command-line Tools i zainstaluj wymagane
   pakiety SDK:

   ```sh
   mkdir -p "$HOME/Android/Sdk/cmdline-tools"
   curl -fL \
     https://dl.google.com/android/repository/commandlinetools-linux-17093898_latest.zip \
     -o /tmp/android-commandlinetools.zip
   mkdir -p /tmp/android-commandlinetools
   unzip -q /tmp/android-commandlinetools.zip -d /tmp/android-commandlinetools
   mv /tmp/android-commandlinetools/cmdline-tools \
     "$HOME/Android/Sdk/cmdline-tools/latest"
   export ANDROID_HOME="$HOME/Android/Sdk"
   export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
   sdkmanager --version
   android --no-metrics --sdk="$ANDROID_HOME" sdk install platform-tools
   android --no-metrics --sdk="$ANDROID_HOME" sdk install "platforms;android-37.2"
   android --no-metrics --sdk="$ANDROID_HOME" sdk install "build-tools;37.0.0"
   ```

3. Dodaj ustawienia `ANDROID_HOME` i `PATH` z powyższego przykładu do pliku
   powłoki (`~/.profile` lub odpowiednika), a następnie uruchom ponownie
   terminal. Przy pierwszej instalacji zaakceptuj wyświetlone warunki licencji
   Android SDK.
4. W katalogu projektu uruchom `./gradlew assembleDebug`. Pierwszy build wymaga
   połączenia z internetem, by pobrać Gradle i zależności Maven.

W Android Studio można zamiast tego wybrać Android SDK Platform 37.2,
Build-Tools 37.0.0 i Android SDK Platform-Tools w **Tools > SDK Manager**.
Upewnij się, że Gradle używa JDK 17 (ustawienie Gradle JDK w Android Studio).

### Test na Motorola Edge 60

Do testu instalacji i gestu Home potrzebny jest telefon z Androidem 12 (API 31)
lub nowszym. Włącz na telefonie **Opcje programistyczne > Debugowanie USB**,
podłącz go przewodem USB, zaakceptuj na telefonie komunikat z kluczem RSA i
sprawdź połączenie poleceniem `adb devices`. Urządzenie powinno mieć status
`device`. Po podłączeniu można zbudować i zainstalować wersję debug poleceniami:

```sh
./gradlew installDebug
```

Następnie wybierz VoidWispLauncher jako aplikację ekranu głównego, gdy Android
wyświetli systemowe pytanie. Do testów na innym komputerze powtórz instalację
SDK i użyj tych samych poleceń; sam projekt nie wymaga ręcznie instalowanego
Gradle ani Kotlin.

### Etap 2 — ręczny test listy aplikacji

Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- lista pokazuje aplikacje z możliwością uruchomienia, posortowane alfabetycznie;
- przewijanie listy w górę zwija nagłówek, a przewijanie w dół ponownie go
  rozwija;
- przeciągnięcie w dół na początku listy skupia pole wyszukiwania i otwiera
  klawiaturę;
- wpisywanie tekstu w polu wyszukiwania pokazuje wyłącznie aplikacje, których
  nazwy zawierają wpisany tekst (bez rozróżniania wielkości liter); usunięcie
  tekstu przywraca pełną listę, a brak dopasowań wyświetla komunikat;
- przeciągnięcie po indeksie liter po lewej stronie przenosi listę do wybranej
  sekcji;
- dotknięcie wiersza uruchamia wybraną aplikację;
- po zainstalowaniu lub usunięciu aplikacji z ekranem uruchamiania lista
  aktualizuje się bez ponownego uruchamiania launchera.

### Etap 3 — ręczny test wyszukiwarki

Po wykonaniu `./gradlew installDebug` wpisz tekst w polu wyszukiwania i sprawdź:

- wyszukiwanie nie rozróżnia wielkości liter ani polskich znaków (np. `lodz`
  dopasowuje nazwę zawierającą `Łódź`);
- przy niepustym zapytaniu pojawiają się akcje **AI**, **Google**,
  **Sklep Play** i **Udostępnij**;
- **AI** przekazuje tekst do wybranej aplikacji (domyślnie Gemini); jeśli nie
  ma dostępnej aplikacji domyślnej, otwiera systemowy wybór. **Udostępnij**
  otwiera systemowy wybór aplikacji do przekazania tekstu;
- **Google** otwiera wyszukiwanie w przeglądarce, a **Sklep Play** wyszukiwanie
  w sklepie;
- po uruchomieniu aplikacji albo akcji pole jest czyszczone i klawiatura
  znika;
- złożenie paska zawsze czyści pole: Wstecz, dotknięcie obok okna, klawisz wyszukiwania (także
  po skopiowaniu wyniku działania) i powrót z innej aplikacji;
- przytrzymanie wyniku (menu) i okno wyboru aplikacji nie kasują tekstu, dopóki są otwarte;
- jeśli urządzenie nie ma aplikacji obsługującej daną akcję, launcher pokazuje
  komunikat zamiast ulec awarii.

### Etap 4 — ręczny test panelu czasu i pogody

Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- duży zegar pokazuje aktualny czas i respektuje systemowe ustawienie 12/24 h;
- data ma format `sr dd/MM/yy` i aktualizuje się przy zmianie dnia;
- dotknięcie zegara otwiera widok alarmów, a dotknięcie daty widok kalendarza;
- dotknięcie pogody otwiera wbudowany ekran pogody albo aplikację wybraną
  w ustawieniach;
- co pięć minut interfejs przesuwa się cyklicznie o maksymalnie 2 piksele,
  ograniczając ryzyko wypalenia OLED.

### Pogoda — konfiguracja i test

Wbudowana pogoda korzysta z [Open-Meteo](https://open-meteo.com/) bez klucza
API. Bezpłatne API jest przeznaczone do użytku niekomercyjnego. Prognoza jest
oparta na modelach pogodowych, a niekoniecznie na pomiarze stacji w danej chwili.

1. Dotknij pogody na ekranie głównym. Jeśli wybrano wcześniej zewnętrzną
   aplikację, najpierw wybierz **Wbudowana pogoda** w ustawieniach launchera.
2. Włącz lokalizację w telefonie, a na ekranie pogody wybierz **Zezwól na
   dostęp** i przyznaj launcherowi dostęp do przybliżonej lokalizacji. Są to
   dwa osobne ustawienia. Jeśli okno zgody się nie pojawia, zmień uprawnienie w
   ustawieniach Androida: **Aplikacje → VoidWispLauncher → Uprawnienia →
   Lokalizacja**. Współrzędne są przesyłane do Open-Meteo w celu pobrania
   prognozy.
3. **Zmień** przy nazwie miejsca otwiera okno **Lokalizacje**: wybór miejsca,
   **Usuń** przy ulubionych, **Dodaj lokalizację** i nazwa bieżącej miejscowości.
   Przy dodawaniu wyszukaj miejscowość i dotknij wyniku; wpisana nazwa jest
   wysyłana do wyszukiwarki Open-Meteo.
4. Sprawdź bieżącą pogodę, przewijaną poziomo prognozę na najbliższe 24 godziny
   oraz prognozę na maksymalnie siedem następnych dni, po jednym w wierszu. Przy
   godzinach szansa opadów jest zawsze, także 0%; w wierszach dni dopiero powyżej 10%.
   Słowo „Opady" czyta czytnik ekranu. Przedziały dwugodzinne
   pokazują średnią temperaturę i średnie prawdopodobieństwo opadów z dwóch
   godzin; zaczynają się od godziny obejmującej bieżący czas. Ikona przedstawia
   pierwszą godzinę przedziału. Prognoza dzienna podaje większą z dwóch
   średnich szans opadów: dla godzin dziennych i nocnych danej daty. Bieżące prawdopodobieństwo dotyczy bieżącej godziny.
   Widget pokazuje je, gdy przekracza 10%. Procenty są średnimi godzinowych
   prawdopodobieństw, a nie prawdopodobieństwem wystąpienia opadów w całym
   przedziale. W starszej zapisanej prognozie dane godzinowe mogą być niedostępne
   do następnej aktualizacji. Widget pokazuje bieżącą lokalizację i odświeża się po
   powrocie do launchera oraz po włączeniu ekranu, gdy launcher jest aktywny,
   ale nie częściej niż co 10 minut.
   Jeśli nie uda się ustalić lokalizacji telefonu, nie ma na nią zgody albo nie
   ma internetu, zostaje ostatnia prognoza bieżącej lokalizacji, o ile nie jest
   starsza niż 12 godzin. Dopiero potem pokazuje się pierwsza ulubiona
   miejscowość ze swoją nazwą, a bez ulubionych starsza zapisana prognoza albo
   błąd. Zapisana prognoza pokazuje temperaturę i stan nieba przewidziane na
   bieżącą godzinę, nie te z chwili zapisu. Przy braku zgody ekran pogody ma
   też przycisk **Zezwól na dostęp**.
   Ostatnia prognoza bieżącej lokalizacji oraz prognozy ulubionych miejscowości
   są wyświetlane z pamięci podczas odświeżania; zapisane dane i ewentualny
   błąd aktualizacji są oznaczone. Ekran pogody pokazuje też czas zapisu.
   Świeża lokalizacja systemowa może zostać użyta przez maksymalnie pięć minut;
   w przeciwnym razie launcher pyta dostępnych dostawców równolegle.
   Opcja **Ustal nazwę miejscowości** wymaga osobnej zgody: Android może
   przesłać przybliżone współrzędne do swojego dostawcy geokodowania. Opcję
   można wyłączyć w oknie **Lokalizacje**, co usuwa zapisaną nazwę.
5. Po pobraniu prognozy dla bieżącej lokalizacji wyłącz internet albo lokalizację
   w telefonie i wróć do launchera: widget dalej pokazuje bieżącą lokalizację
   z napisem „Zapisana", a nie pierwszą ulubioną. Po 12 godzinach pokazuje zapisaną
   prognozę pierwszej ulubionej lokalizacji. Ekran pogody podaje czas zapisanej prognozy. Bez zapisanej
   prognozy pojawia się komunikat, a bez żadnych ulubionych — czerwone `404`.
   Zostań na ekranie głównym i włącz internet z powrotem: pogoda odświeża się sama,
   bez wychodzenia z launchera. Tak samo działa otwarty ekran pogody ulubionej miejscowości.
   Po teście przywróć ustawienia łączności.

Ulubione, prognozy i ewentualna nazwa bieżącej miejscowości są przechowywane
lokalnie i wyłączone z kopii zapasowej oraz transferu danych aplikacji.
Współrzędne zapisanych ulubionych są przechowywane lokalnie, natomiast
współrzędne bieżącej lokalizacji nie są zapisywane w pamięci pogody.
Dane pogodowe: Open-Meteo,
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); lokalizacje:
GeoNames/Open-Meteo,
[CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).
Temperatury są zaokrąglane do pełnych stopni. Ikony pochodzą z
[Feather](https://feathericons.com/) i zostały dostosowane do stylu launchera;
ich licencja MIT znajduje się w `app/src/main/assets/feather-icons-license.txt`.
Szczegóły integracji i wyniki testów opisuje [raport pogody](docs/done/WEATHER_REPORT.md).

### Etap 5 — ręczny test strefy kciuka

Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- pasek pokazuje pięć miejsc na stronie i trzy strony; początkowo wyświetla się
  strona środkowa, a przesuwanie w lewo i prawo zmienia stronę;
- pasek chowa się, gdy klawiatura jest otwarta dla wyszukiwarki lub pole
  zawiera tekst; wraca po zamknięciu klawiatury i wyczyszczeniu pola;
- puste miejsca pozostają puste, a dotknięcie ikony uruchamia aplikację;
- długie przytrzymanie aplikacji na liście pozwala rozpocząć dodawanie: pasek
  się pokazuje, puste miejsca mają przycisk „+”, a dotknięcie zajętego miejsca
  zastępuje znajdującą się tam aplikację; osobna opcja otwiera informacje o
  aplikacji;
- długie przytrzymanie ikony na pasku pozwala ją usunąć albo przenieść do
  innego miejsca; przeniesienie na zajęte miejsce zamienia aplikacje miejscami;
- po zamknięciu i ponownym uruchomieniu launchera układ paska zostaje zachowany;
- po odinstalowaniu aplikacji jej miejsce na pasku staje się puste, a po ponownej
  instalacji (albo włączeniu profilu służbowego) aplikacja wraca na to miejsce;
- podczas wyświetlania nowych ikon przewijanie listy pozostaje responsywne.

### Etap 6 — ręczny test ustawień i wyglądu

Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- długie przytrzymanie pustego miejsca na pasku otwiera ustawienia;
- można wybrać aplikację AI i zewnętrzną aplikację pogody; AI otrzymuje
  wyszukiwany tekst, a dotknięcie pogody uruchamia wybraną aplikację;
- ustawienia pozwalają przywrócić domyślne AI i wbudowany ekran pogody;
- Aplikacje → Domyślne → **Aplikacja kalendarza**: wybraną aplikację otwiera dotknięcie daty na
  ekranie głównym i wyniki paska (`jutro`, wydarzenia). Gdy nie umie otworzyć konkretnego dnia,
  po prostu się uruchamia (sprawdź `jutro` z Kalendarzem Google i z „Domyślną w systemie"),
  a wydarzenie otwiera wtedy kalendarz systemu; **Domyślna w systemie**
  przywraca dotychczasowe działanie, tak samo jak odinstalowanie wybranej aplikacji;
- przycisk domyślnego launchera pokazuje bieżący stan i otwiera systemowy wybór;
- systemowa tapeta jest widoczna na ekranie głównym; trzy statyczne wzory
  launchera są rysowane nad nią cienkimi, neutralnymi liniami;
- wybrany wzór i aplikacje pozostają ustawione po zamknięciu i ponownym
  uruchomieniu launchera.

## Etap 8 — ręczny test odświeżenia wizualnego

Tokeny kolorów, typografii, odstępów i ruchu znajdują się w
`app/src/main/kotlin/com/ogtshadow/voidwisplauncher/ui/theme/LauncherTokens.kt`.
Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- launcher pozostaje w orientacji pionowej po obróceniu telefonu;
- ekran główny pokazuje tapetę systemową, ustawienia zachowują czarne tło;
  elementy interfejsu używają neutralnych szarości, bez turkusowego akcentu
  i kart wokół wierszy;
- zegar pozostaje głównym punktem ekranu, a data, temperatura i zegar nadal
  otwierają przypisane akcje. Zegar jest wycentrowany na całej szerokości
  widgetu, a data z dwuliterowym skrótem dnia tygodnia i pogoda w dolnych
  strefach o szerokości odpowiednio 55% i 45%;
- widget zajmuje około 60% szerokości ekranu, a jego środek znajduje się na 15%
  wysokości obszaru dostępnego między wcięciami systemowymi. Okno listy
  początkowo jest skalowane do 90% wraz z zawartością; podczas przewijania
  rozszerza się w górę, na boki i w dół, do maksymalnie 90% szerokości i pełnej
  dostępnej wysokości nad paskiem. Oba mają czarne tło o kryciu 85% i cienką
  ramkę. Sprawdź czytelność na jasnej i ciemnej tapecie oraz przy czcionce 200%.
  Powrót na początek listy i dalsze przeciągnięcie w dół,
  dotknięcie poza listą lub gest wstecz zwijają ją do początkowej wysokości;
- wyszukiwarka znajduje się wewnątrz okna listy; po otwarciu klawiatury okno
  wykorzystuje dostępną przestrzeń;
- lista aplikacji jest tekstowa, a wiersze używają zwartego tokenu 36 dp
  (skalowanego razem z oknem i celowo poniżej zalecanego minimum obszaru
  dotyku); naciśnięty wiersz
  otrzymuje delikatne tło;
- ikony aplikacji na pasku są monochromatyczne, a tryb dodawania i menu paska
  nadal działają;
- pole wyszukiwania ma cienką linię, która jaśnieje po uzyskaniu fokusu; klawiatura
  nie zasłania elementów, a akcje wyszukiwania są w jednym rzędzie i można je
  przewinąć poziomo, gdy nie mieszczą się przy dużym tekście;
- dialogi i menu mają ciemne powierzchnie, a wzory tła pozostają statyczne i
  neutralne;
- przy ustawieniu rozmiaru czcionki Androida na 200% listy, ustawienia, dialogi i
  pole wyszukiwania nie przycinają tekstu.

## Etap 7 — testy i pomiary wydajności

Testy jednostkowe logiki uruchomisz na komputerze z przygotowanym JDK i Android
SDK:

```sh
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Wersja `release` używa R8. Moduł `baselineprofile` wymaga podłączonego urządzenia
z Androidem 9 (API 28) lub nowszym do Macrobenchmark; generowanie Baseline
Profile wymaga Androida 13 (API 33) lub nowszego (albo roota na API 28–32).
Macrobenchmark mierzy zimny start, płynność przewijania oraz pisanie w pasku
(`searchTypingMatch`, `searchTypingTypo`: klatki i czas policzenia wyników
`voidwisp:search`):

> **Uwaga:** zadania Macrobenchmark/Baseline Profile mogą odinstalować i ponownie
> zainstalować aplikację testową o tym samym identyfikatorze pakietu. Może to
> wyczyścić lokalny pasek i ustawienia oraz usunąć rolę domyślnego ekranu
> głównego. Uruchamiaj te zadania na urządzeniu testowym albo najpierw zabezpiecz
> dane; po teście ponownie zainstaluj aplikację i wybierz ją jako ekran główny.

```sh
./gradlew :baselineprofile:connectedBenchmarkBenchmarkAndroidTest
./gradlew :app:generateBaselineProfile :app:assembleRelease
./gradlew installBenchmark
```

Baseline Profile obejmuje start, przewijanie listy, pisanie w pasku i ekran pogody.
Najbezpieczniej wygenerować go na emulatorze z Androidem 13 lub nowszym albo na telefonie
testowym: podłącz **tylko** to urządzenie (`adb devices` ma pokazać jedno), odblokuj ekran
i uruchom:

```sh
./gradlew :app:generateBaselineProfile
```

Wynik trafia do `app/src/release/generated/baselineProfiles/` i trzeba go zacommitować.
Profil nie zależy od modelu telefonu, natomiast pomiary Macrobenchmark mają sens tylko na
prawdziwym urządzeniu.

W Android Studio można otworzyć raport Macrobenchmark z wynikami i śladami
Perfetto. Pomiar wykonuj na urządzeniu fizycznym, bez równoległego obciążania
telefonu. Wariant `benchmark` jest minifikowany przez R8 i podpisany kluczem
debug, więc można go zainstalować do ręcznego testu bez konfiguracji klucza
produkcyjnego. Po jego instalacji sprawdź też:

- instalację i usunięcie aplikacji oraz odświeżenie listy/paska;
- aktualizację aplikacji z paska: jej ikona wymienia się bez mrugnięcia, pozostałe się nie zmieniają
  (sprawdź też aplikację z profilu służbowego, jeśli go używasz);
- gesty systemowe Home i Wstecz; Home zamyka ekran pogody i ustawienia, także z podstrony
  ustawień i z otwartym oknem wyboru;
- dużą czcionkę w ustawieniach Androida;
- działanie podstawowego launchera bez połączenia z siecią.

## Etap 9 — fundament inteligentnego paska wyszukiwania

> **Stan: przetestowane na telefonie i działające (2026-12-25)** — dotyczy całego Etapu 9 razem
> z 9b i 9c oraz poprawek z przeglądu kodu z tego samego dnia.

Pasek dostał warstwę dostawców wyników: zamiast jednego, zaszytego na stałe filtra aplikacji ma
wspólny model wyniku, rejestr dostawców, limity sekcji i akcje opisane danymi. Zakres i kolejność
kolejnych etapów opisuje [plan paska wyszukiwania](docs/SEARCH_PLAN.md).

Kod warstwy leży w `app/src/main/kotlin/com/ogtshadow/voidwisplauncher/search/`:

- `SearchResult.kt` — model wyniku i sekcje,
- `SearchProvider.kt` — interfejs dostawcy, zapytanie i rejestr odpytujący dostawców równolegle,
- `SearchSectionLimits.kt` — kolejność sekcji i limity (czysta logika, testy JVM),
- `AppSearchProvider.kt` — dostawca „aplikacje", opakowuje dotychczasowe dopasowanie,
- `SearchActions.kt` — akcje paska jako lista danych.

Zmiana, którą widać: **klawisz wyszukiwania na klawiaturze uruchamia pierwszy wynik**. Reszta ma
wyglądać i działać dokładnie tak, jak przed etapem — to była przebudowa fundamentu, nie wyglądu.

Po wykonaniu `./gradlew installDebug` sprawdź na telefonie:

- lista aplikacji bez wpisanego tekstu wygląda i zachowuje się jak wcześniej: grupa częstych,
  nagłówek z liczbą pozostałych, rozwijanie, indeks liter, przewijanie i rozszerzanie okna;
- wpisanie tekstu filtruje listę tak jak dotąd, z polskimi znakami (`lodz` dopasowuje `Łódź`)
  i z dopasowaniem po tagach; ukryte aplikacje nadal wchodzą do wyników od dwóch znaków;
- **klawisz wyszukiwania na klawiaturze uruchamia pierwszy wynik z listy** (ten najbliżej pola);
  przy braku dopasowań nie dzieje się nic i launcher nie znika;
- akcje **AI**, **Google**, **Sklep Play**, **Udostępnij** pojawiają się razem z pierwszym znakiem,
  są w tej samej kolejności co dotąd i każda robi to samo co wcześniej;
- przy dużej czcionce (200%) rząd akcji nadal da się przewinąć poziomo;
- podczas szybkiego pisania lista nie miga komunikatem „Brak pasujących aplikacji" — przy
  nienadążających wynikach pole pozostaje puste, a komunikat pojawia się dopiero dla aktualnego
  zapytania;
- po uruchomieniu aplikacji z wyników pole jest czyszczone, a klawiatura znika;
- instalacja i odinstalowanie aplikacji przy wpisanym tekście odświeża wyniki bez restartu;
- przewijanie listy przy wpisanym tekście pozostaje płynne (porównaj z `connectedBenchmark`).

### Etap 9b — dopasowanie po słowach, skróty i akcje launchera (`A1`, `A2`, `B6`)

Wyniki układają się poziomami: początek nazwy → początek dowolnego słowa → inicjały → fragment
nazwy → skrót z liter pierwszego słowa, a w obrębie poziomu alfabetycznie. Pod aplikacjami pojawia
się sekcja **Launcher** z funkcjami samego launchera (`LauncherActions.kt`).

- `maps` znajduje `Google Maps` wyżej niż aplikacje, które tylko zawierają `maps` w środku nazwy;
- `sp` znajduje `Sklep Play`, `gm` — `Google Maps` (inicjały), `klk` — `Kalkulator` (skrót);
- skrót (`klk`) nie odsłania ukrytej aplikacji — ta pojawia się dopiero przy pełniejszym dopasowaniu;
- `ustawienia`, `pogoda`, `tapeta`, `ukryte`, `tagi`, `wzór tła`, `domyślny` pokazują sekcję
  **Launcher**; pojedyncza litera jej nie pokazuje;
- gdy na liście są i aplikacje, i akcje launchera, nad każdą grupą stoi nagłówek („Aplikacje",
  „Launcher"); przy jednej grupie nagłówków nie ma;
- dotknięcie akcji: **Ustawienia launchera** otwiera ustawienia, **Ukryte aplikacje**,
  **Tagi aplikacji**, **Wzór tła** i **Domyślny launcher** otwierają od razu właściwą stronę
  ustawień (wstecz prowadzi do strony nadrzędnej), **Pogoda** otwiera ekran pogody launchera,
  **Zmień tapetę** — systemowy wybór tapety; pole się czyści, klawiatura znika;
- klawisz wyszukiwania przy zapytaniu `tapeta` (bez pasującej aplikacji) otwiera wybór tapety;
  przy zapytaniu, które pasuje i do aplikacji, uruchamia aplikację;
- wiersze akcji mają tę samą zwartą wysokość (36 dp) co wiersze aplikacji, przy czcionce 200%
  nie nachodzą na siebie, a komunikat „Brak aplikacji…" nie
  pojawia się, gdy pasuje tylko akcja launchera.

### Etap 9c — pasek kategorii wyników

Przy wpisanym tekście w miejscu indeksu liter pojawia się pionowy pasek małych ikon (12 dp) —
po jednej na sekcję wyników. Plan i decyzje: `docs/done/SEARCH_CATEGORY_RAIL.md` (lokalnie).

- wpisz `ust` albo inne zapytanie pasujące i do aplikacji, i do akcji launchera: po lewej pojawiają
  się dwie ikony — siatka (Aplikacje) na dole i „V" (Launcher) nad nią; indeks liter znika płynnym,
  krótkim przenikaniem;
- przy zapytaniu z jedną sekcją wyników (np. sama nazwa aplikacji) pas po lewej jest pusty, a lista
  nie przesuwa się w bok;
- dotknięcie ikony przewija listę do początku sekcji; przeciągnięcie palcem po pasku przełącza
  sekcje na bieżąco;
- ikona sekcji widocznej przy polu jest jaśniejsza i ma kreskę obok; po przewinięciu listy
  wyróżnienie przechodzi na kolejną sekcję;
- TalkBack czyta ikony jako „Przejdź do: Aplikacje" / „Przejdź do: Launcher";
- skasowanie tekstu przywraca indeks liter; indeks liter działa jak wcześniej.

## Etap 10 — kontakty w pasku wyszukiwania (`E1`)

Sekcja **Kontakty** (ikona sylwetki) między aplikacjami a akcjami launchera. Kontakty są
domyślnie wyłączone i czytane wyłącznie w pamięci — nic nie trafia na dysk ani do kopii
zapasowej. Plan i decyzje: `docs/done/CONTACTS_PLAN.md` (lokalnie).

Bez zgody na kontakty (działa od razu po instalacji):

- wpisz `600 100 200` (albo `+48 600-100-200`): w sekcji Kontakty są wiersze
  **Zadzwoń pod 600 100 200** i **Dodaj kontakt**; „Zadzwoń" otwiera aplikację telefonu
  z wpisanym numerem (nie dzwoni samo), „Dodaj kontakt" — okno nowego kontaktu z numerem;
- klawisz wyszukiwania przy numerze otwiera wybieranie z numerem;
- `60`, `2+2`, `1920/16`, `1.5` nie pokazują wierszy numeru;
- `dodaj kontakt Jan Kowalski` → **Dodaj kontakt: Jan Kowalski** otwiera okno nowego kontaktu
  z wypełnionym imieniem; `nowy kon` → samo **Dodaj kontakt**;
- `jan` nie pokazuje żadnych kontaktów.

Ustawienia i zgoda:

- `kontakty` albo `wyszukiwanie` w pasku → akcja **Ustawienia wyszukiwania** otwiera stronę
  **Ustawienia → Wyszukiwanie** (jest też na stronie głównej ustawień);
- **Kontakty w wynikach** pokazuje „Wyłączone"; dotknięcie pyta o zgodę (systemowe okno);
- zgoda → „Włączone"; odmowa → nadal „Wyłączone" i zdanie „Brak zgody na dostęp do kontaktów.";
- druga odmowa (system nie pyta już) → przycisk **Otwórz ustawienia aplikacji**; po nadaniu tam
  zgody i powrocie przełącznik jest „Włączone";
- odebranie zgody w ustawieniach Androida i powrót do launchera → „Brak zgody", kontakty znikają
  z wyników, wiersze numeru zostają; dotknięcie przełącznika wyłącza go;
- ponowne dotknięcie przy „Włączone" wyłącza wyszukiwanie kontaktów.

Z włączonymi kontaktami:

- `jan`, `kow`, `jan k`, `jk` (inicjały) znajdują „Jan Kowalski"; polskie znaki i `ł` są
  dopasowywane bez nich (`lukasz` → „Łukasz"); jedna litera nie pokazuje kontaktów;
- najwyżej 15 kontaktów; ulubione (gwiazdka) wyżej przy tym samym dopasowaniu;
- dotknięcie kontaktu i klawisz wyszukiwania przy kontakcie jako pierwszym wyniku otwierają
  kartę kontaktu; pole się czyści;
- przytrzymanie: **Zadzwoń**, **SMS**, **Otwórz kontakt**; kontakt bez numeru ma tylko
  „Otwórz kontakt"; przy kilku numerach „Zadzwoń"/„SMS" zamienia menu w listę numerów z typem
  („Komórka 600 100 200"), numer domyślny pierwszy; „SMS" otwiera rozmowę w aplikacji SMS;
- numer `600 1` pokazuje kontakty z takim numerem nad wierszami „Zadzwoń pod…"; numer zapisany
  dokładnie w kontakcie chowa „Dodaj kontakt";
- dodanie, zmiana nazwy i usunięcie kontaktu w aplikacji kontaktów jest widoczne w wynikach po
  powrocie, bez restartu;
- przy kilku sekcjach pasek kategorii ma ikonę sylwetki; nagłówek „Kontakty" stoi nad grupą;
- pisanie z dużą książką adresową nie zwalnia (brak opóźnienia przy każdym znaku).

## Etap 11 — adresy, ustawienia telefonu i skróty (`B8`, `B2`, `B1`)

Bez nowych uprawnień. Nowe sekcje stoją za akcjami launchera, więc klawisz wyszukiwania przy
kontaktach, kalendarzu i pogodzie działa jak wcześniej.

Adresy stron:

- `github.com`, `www.onet.pl`, `allegro.pl/moje`, `http://192.168.0.1` → **Otwórz …** otwiera
  stronę w przeglądarce albo w aplikacji, która obsługuje ten adres;
- `notatki.md`, `1.5`, `jan@firma.pl` i `!w onet.pl` nie dają takiego wiersza;
- `booking.com` przy zainstalowanej aplikacji: aplikacja jest pierwsza, wiersz „Otwórz" obok;
- otwarty adres jest w ostatnich wyszukiwaniach pod pustym polem.

Ustawienia telefonu:

- `wifi`, `bateria`, `głośność`, `ciemny`, `gps`, `nfc`, `domyślne` (od 3 liter) → wiersz w sekcji
  **Ustawienia telefonu** otwiera właściwy ekran; najwyżej 15 wyników;
- samo `>` pokazuje akcje launchera, a wyżej wszystkie ustawienia telefonu. Przejdź całą listę
  i sprawdź, czy każdy wiersz otwiera swój ekran; brakujące ekrany nie powinny być widoczne.

Skróty aplikacji (VoidWisp musi być domyślnym launcherem):

- `selfie`, `nowa rozmowa` → skrót z nazwą aplikacji w drugiej linii; dotknięcie otwiera to miejsce;
- sama nazwa aplikacji (`aparat`) i `aparat selfie` też pokazują skróty, najwyżej 15;
- imię z komunikatora: kontakt jest pierwszy, a rozmowa niżej, jeśli aplikacja ją udostępnia;
- skróty ukrytej aplikacji się nie pokazują;
- po nowej rozmowie w komunikatorze i powrocie na ekran główny jej skrót jest w wynikach;
- zmiana domyślnego launchera na inny chowa skróty, a powrót do VoidWisp je przywraca;
- Ustawienia → Wyszukiwanie → **Skróty aplikacji**: wyłączenie chowa sekcję od razu.

## Etap 12 — odpowiedzi w pasku (`B3`, `B4`, `B5`, `B7`)

Nowa sekcja **Odpowiedź** (ikona „="), zawsze najbliżej pola. Wszystko działa bez sieci
i bez nowych uprawnień.

- `2+2*3` → **= 8**; `(2+2)*3` → 12; `0,1+0,2` → 0,3; `1920/16*9` → 1080;
- `15% z 200` → 30, `200+10%` → 220; `1.5`, `2026` i niedokończone `2+` nie dają odpowiedzi;
- dotknięcie i klawisz wyszukiwania kopiują wynik (bez odstępów w tysiącach), a pasek
  się składa i czyści; Android 13+ sam potwierdza kopiowanie, na Androidzie 12 jest napis „Skopiowano";
- `100-200` pokazuje odpowiedź **i** „Zadzwoń pod…"; `600-100-200` tylko numer;
  `=600-100-200` tylko odpowiedź; `24/12/2026` nie jest liczone;
- `20 km na mile`, `180 F na C`, `5 kg w lb`, `1 GB na MB`, `120 m na h` i `120 m na km`;
- `która godzina w Tokio`, `godzina w Nowym Jorku`, `czas londyn` → godzina, a w drugiej linii
  miasto i „jutro"/„wczoraj", gdy data jest inna; sprawdź kilka miast z polską nazwą;
- `pogoda` → wiersz Pogoda ma drugą linię „3°C, Deszcz, Kraków" zgodną z widgetem i otwiera
  ekran pogody; bez danych pogodowych wiersz nie ma drugiej linii;
- przy czcionce 200% wiersze z drugą linią nie są ucięte.

## Etap 13 — pamięć i uczenie się paska (`A3`–`A6`, `D2`–`D4`)

- wpisz `ga`, uruchom Gmaila, powtórz jeszcze raz → za trzecim razem Gmail jest pierwszy po `ga`
  i po `g`; uruchamianie z paska aplikacji (docka) niczego nie zmienia;
- literówki: `mesenger`, `kalkulatro` znajdują aplikację, ale tylko gdy pasek nie ma żadnego
  pewnego wyniku; słowa krótsze niż 4 litery muszą się zgadzać; ukryte aplikacje się nie pokazują;
- `gry`, `muzyka`, `mapy`, `zdjęcia` pokazują aplikacje z tej kategorii (tylko te, które ją
  podają), pod trafieniami z nazwy i tagów;
- `zxqv` → „Brak wyników." i **Dodaj alias „zxqv"** → wybór aplikacji → po ponownym wpisaniu
  `zxqv` aplikacja jest w wynikach, a alias jest wśród jej tagów;
- puste pole z klawiaturą: pod polem ostatnie wyszukiwania (teksty wysłane do AI, Google, Sklepu
  Play; nie nazwy aplikacji ani numery); dotknięcie wpisuje tekst, kursor stoi na końcu;
- **Wklej** pojawia się tylko, gdy w schowku jest tekst; komunikat Androida o odczycie schowka
  widać dopiero po dotknięciu;
- Ustawienia → Wyszukiwanie: wyłączenie „Ucz się moich wyborów" albo „Ostatnie wyszukiwania"
  kasuje te dane od razu; „Pamięć paska" czyści wszystko i pokazuje „Pusta";
- szybkie pisanie i poprawianie w środku tekstu działa jak wcześniej (kursor nie skacze).

Pomiar wydajności: benchmark `searchTypingMatch` / `searchTypingTypo` (Etap 7) na commicie
`bedeb2f` („przed") i na końcu etapu („po").

## Etap 14 — wyszukiwarki i prefiksy (`C1`–`C3`, `D1`)

- `!w kraków` → **Wikipedia: kraków**; dotknięcie i klawisz wyszukiwania otwierają wyniki; tak
  samo `!g`, `!d`, `!yt`, `!gh`, `!m`; polskie znaki, `&` i `+` w tekście docierają bez zmian;
- samo `!` → lista wyszukiwarek; dotknięcie wpisuje prefiks i klawiatura zostaje;
- `!xyz kot` szuka zwyczajnie, bez błędu;
- `? jak ugotować ryż` → **Zapytaj AI: …** wysyła tekst do wybranej aplikacji AI;
- `@jan` pokazuje tylko kontakty; przy wyłączonych kontaktach jest zdanie „Wyszukiwanie kontaktów
  jest wyłączone."; `>` pokazuje wszystkie akcje launchera i ustawienia telefonu; `=600-100-200` tylko wynik działania;
- klawisz wyszukiwania przy „Brak wyników." otwiera domyślną wyszukiwarkę z wpisanym tekstem,
  a na pustym polu jej stronę główną;
- Ustawienia → Wyszukiwanie → Wyszukiwarki: wybór domyślnej zmienia nazwę przycisku pod polem;
- **Dodaj wyszukiwarkę**: nazwa `Allegro`, skrót `al`, adres
  `https://allegro.pl/listing?string=%s` → `!al klawiatura` działa; `http://`, brak `%s` albo
  zajęty skrót pokazują zdanie z powodem; edycja i usunięcie działają, a po usunięciu domyślnej
  wraca Google;
- formularz mieści się nad klawiaturą, także przy czcionce 200%.

## Etap 15 — kalendarz (`E2`)

- `dziś`, `jutro`, `pojutrze`, `piątek`, `w środę` (wystarczą trzy litery) → **Otwórz kalendarz:
  jutro** otwiera aplikację kalendarza na tym dniu; działa bez żadnej zgody;
- Ustawienia → Wyszukiwanie → **Kalendarz** (domyślnie wyłączone): włączenie pyta
  o zgodę; odmowa, odmowa na stałe i odebranie zgody w systemie działają tak jak przy kontaktach;
- po włączeniu `jutro` pokazuje do 15 wydarzeń z godziną i miejscem; całodniowe są po tych
  z godziną; `dziś` pomija zakończone;
- wydarzenie całodniowe (np. urodziny) jest tylko w swoim dniu, także po zmianie strefy telefonu;
- odrzucone zaproszenia i kalendarze ukryte w systemie się nie pokazują;
- `dentysta` (od 3 liter, 30 dni naprzód) → wydarzenie z datą; z serii powtarzalnej tylko
  najbliższe wystąpienie;
- dotknięcie otwiera wydarzenie na właściwym dniu, także powtarzalne;
- dodanie albo usunięcie wydarzenia widać w wynikach bez restartu; po północy `dziś` to nowy dzień;
- pasek kategorii przy sześciu sekcjach i otwartej klawiaturze mieści wszystkie ikony, a palec
  trafia w tę, którą wskazuje.

## Etap 16 — wydarzenia pod zegarem

Pociągnięcie widżetu z godziną w dół pokazuje najbliższe wydarzenia z kalendarza. Test ręczny:

- pociągnięcie widżetu w dół: karta idzie za palcem i poszerza się do 90% ekranu, a godzina, data
  i pogoda składają się w jeden rząd w tym samym stylu; bez gestu ekran wygląda jak dotąd;
- wiersze mają postać `26/12 11:30 nazwa`, całodniowe `26/12 nazwa`; najwyżej 7 wydarzeń z 30 dni,
  od najbliższego, w danym dniu całodniowe po tych z godziną; zakończone znikają;
- dotknięcie wydarzenia otwiera je w wybranej aplikacji kalendarza;
- godzina, data i pogoda w jednym rzędzie otwierają to samo co zwykle;
- kartę zamyka: dotknięcie obok (aplikacja pod palcem się nie uruchamia), pociągnięcie w górę,
  Wstecz, Home i wyjście z launchera;
- pociągnięcie w dół nad listą aplikacji nadal otwiera wyszukiwanie;
- Ustawienia → Wyszukiwanie → **Kalendarz** (dawniej „Kalendarz w wynikach”) włącza wydarzenia
  tu i w wynikach; wyłączony albo bez zgody: **Włącz kalendarz w ustawieniach** otwiera tę stronę;
- bez wydarzeń: „Brak wydarzeń w ciągu 30 dni”;
- przy czcionce 200% wszystkie 7 wierszy jest czytelnych; na małym ekranie karta może zasłonić
  górę listy aplikacji;
- TalkBack: widżet ma czynności „Pokaż wydarzenia” i „Ukryj wydarzenia”.

## Podstawowe ustalenia

Tło bedzie optymalizowane pod kilka nowoczesnych wzrów które bedą w wikszości czarne aby umożliwić systemowi wyłączenie nie uzywanych pixeli.

### Ekran główny - widget

Będziemy trzymali całość systemu w minimalistycznym futurystycznym schemacie. Ekran główny będzie posiadał godzinę date i pogodę w minimalistycznym widgecie wielofunkcyjnym przenoszącym do wszystkich wymieninych tutaj funkcji (kalendarz zegar pogoda). na obecny stan zmockujj pogode a dostawca tego zajmiemy się w następnych zmianach.

wygląd ma przedstawiać dużą godzinę a pod nią krótką datę po lewej i pogodę po prawej. Data w formacie "23/12/26" a pogoda jako ikonka pogady oraz stopnie. te trzy elementy będą po kliknięciu przenosić do podanych aplikacji.

### Ekran główny - strefa kciuka

Tak jak w podstawowym androidzie przedstawia lisß ę wybranych aplikacji z ikonami możliwą do scrollowania w obie strony oryginalnie pokazująca 5 apliakcji ale z możliwościa przesunięcia do po 5 w każda stronę (dając 15 efektywnych aplikacji). Możliwe do wstawienia mniej

### Ekran główny - lista aplikacji

Lista aplikacji będzie w pełni tekstowa i sortowana alfabetycznie z wyszukiwarką na górze. Wyszukiwarka będzie pełniła funkcję ogólną i o wpisaniu tam teksu pojawią się dodatkowo 3 opcje otwarcia w Ai (podpieta prze użytkownika aplikcja Ai jesli możliwe) w google oraz w sklepie play.

lista ma znajdowac się między widgetem a strefą kciuka i rozszerzać się gdy się ją scrolluje.