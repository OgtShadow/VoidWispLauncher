# VoidWispLauncher: zasady stylu

Obowiązują przy każdej zmianie interfejsu. Słowa **zawsze** i **nigdy** nie mają wyjątków bez zgody autora.

## 0. Jak pracować z tym plikiem
1. Przeczytaj go przed każdą zmianą w UI.
2. Używaj wyłącznie tokenów z tego pliku, zdefiniowanych w `ui/theme/`.
3. Nigdy nie wpisuj kolorów, rozmiarów ani czasów na sztywno w komponentach.
4. Brakuje tokenu lub zasady? Zapytaj i zaproponuj wartość, nie wymyślaj po cichu.
5. Po zmianie przejdź listę kontrolną z punktu 10.

## 1. Kierunek
Pustka i delikatne światło: nowocześnie, futurystycznie, spokojnie.
- **Przestrzeń przed ozdobą.** Elementy oddzielaj odstępem, nie ramką.
- **Treść przed dekoracją.** Każdy element musi mieć funkcję.
- **Jeden punkt skupienia** na ekranie (na głównym: godzina).
- **W razie wątpliwości usuń**, zamiast dodawać.

## 2. Kolory
| Token | Wartość | Użycie |
|---|---|---|
| `background` | `#000000` | tła ekranów poza ekranem głównym |
| `panelBackground` | `#000000`, krycie 85% | panel zegara i okno listy aplikacji |
| `transparent` | przezroczysty | elementy, przez które ma być widoczne tło panelu |
| `surface` | `#0D0D0D` | tylko menu i okna dialogowe |
| `textPrimary` | `#EAEAEA` | godzina, nazwy aplikacji |
| `textSecondary` | `#9E9E9E` | data, pogoda, opisy |
| `textMuted` | `#787878` | podpowiedzi w polach |
| `divider` | `#222222` | rzadkie linie podziału |
| `error` | `#FF6B7A` | tylko błędy |

- Interfejs jest czarno-biały, w neutralnych szarościach, bez koloru akcentu.
- Na ekranie głównym widoczna jest systemowa tapeta; nie ogranicza jej paleta interfejsu.
- Jedyny kolor to `error`, używany wyłącznie przy błędach.
- Fokus, zaznaczenie i kursor: `textPrimary`. Wyróżniaj jasnością, grubością linii lub tłem.
- Nigdy czysta biel `#FFFFFF` dla tekstu.
- Tylko ciemny motyw. Bez dynamicznych kolorów Material You.
- Stan nigdy nie jest przekazywany samym kolorem.

## 3. Typografia
Jedna rodzina: systemowy sans-serif.
| Token | Rozmiar / interlinia | Grubość | Użycie |
|---|---|---|---|
| `clock` | 80 / 88 sp | 200 | godzina |
| `title` | 24 / 32 sp | 300 | nagłówki |
| `appName` | 20 / 28 sp | 300 | lista aplikacji |
| `body` | 16 / 24 sp | 400 | tekst, wyszukiwarka |
| `label` | 14 / 20 sp | 400 | data, pogoda, opisy |

- Zawsze `sp`; układ musi działać przy czcionce 200%.
- Wyjątek zaakceptowany dla listy aplikacji: całe zwinięte okno jest skalowane do 90%.
- Godzina i temperatura mają cyfry o stałej szerokości (`tnum`).
- Bez WERSALIKÓW i kursywy. Nic mniejszego niż 14 sp.

## 4. Przestrzeń i układ
Skala (dp): `xs 4`, `s 8`, `m 16`, `l 24`, `xl 32`, `xxl 48`.
- Margines boczny ekranu: `l`.
- Odstęp między sekcjami: co najmniej `xl`.
- Wiersz listy: min. 56 dp wysokości.
- Obszar dotyku: min. 48 × 48 dp.
- Tekst wyrównany do lewej, na wspólnej linii.
- Uwzględniaj wcięcia systemowe i klawiaturę.

## 5. Kształty i głębia
- Promienie: `12 dp` (menu, pola), `24 dp` (okna).
- Linie: `1 dp`, kolor `divider`.
- Bez cieni, gradientów na dużych powierzchniach, rozmycia i poświat w pętli.
- Bez kart wokół elementów listy.

## 6. Ikony
- Własne ikony interfejsu: liniowe, grubość 1,5 dp, rozmiar 24 dp, jeden zestaw.
- Ikony aplikacji w pasku: 48 dp, wyświetlane w odcieniach szarości (nasycenie 0).
- Lista aplikacji nie ma ikon.
- Ikona bez podpisu zawsze ma `contentDescription`.

## 7. Ruch
| Token | Czas | Użycie |
|---|---|---|
| `fast` | 100 ms | reakcja na dotyk |
| `normal` | 220 ms | pojawianie i znikanie |
| `slow` | 320 ms | przejścia układu |

- Krzywa: `FastOutSlowInEasing`. Gesty podążają za palcem.
- Animuj tylko w odpowiedzi na działanie użytkownika.
- Nigdy animacji w pętli ani w tle.
- Szanuj systemowe wyłączenie animacji.

## 8. Komponenty i stany
- **Lista:** sam tekst; po dotknięciu delikatne tło `surface`.
- **Wyszukiwarka:** bez ramki, cienka linia pod spodem, w fokusie linia `textPrimary` o grubości 2 dp.
- **Pasek:** bez tła i bez podpisów.
- **Menu:** `surface`, promień 12 dp, krótkie pozycje.
- Każdy komponent ma stany: zwykły, wciśnięty, fokus, pusty, błąd (jeśli dotyczy).
- Pusty stan to jedno spokojne zdanie, bez ilustracji.

## 9. Teksty
- Krótko i po imieniu: „Dodaj do paska”, nie „Czy chcesz dodać…?”.
- Bez wykrzykników i emoji.
- Wszystkie napisy w `strings.xml`.

## 10. Lista kontrolna
- [ ] Tylko tokeny, zero wartości na sztywno
- [ ] Tapeta na ekranie głównym, czarne tło pozostałych ekranów
- [ ] Obszary dotyku min. 48 dp
- [ ] Kontrast tekstu min. 4,5:1
- [ ] Działa przy czcionce 200% i z klawiaturą
- [ ] Brak animacji w tle
- [ ] Czy coś można jeszcze usunąć?