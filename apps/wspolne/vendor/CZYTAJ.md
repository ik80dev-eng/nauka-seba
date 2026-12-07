# Biblioteki dołączone do repozytorium (R-59)

Bez npm i bez budowania: przeglądarka wczytuje te pliki wprost jako moduły ES.

| Plik | Źródło | Licencja |
|---|---|---|
| `preact-htm.js` | `htm@3.1.1`, plik `preact/standalone.module.js` (Preact 10 + hooks + htm w jednym pliku) | Apache-2.0 (`LICENSE-htm.txt`), Preact: MIT (`LICENSE-preact.txt`) |

Integralność paczki npm `htm@3.1.1`: `sha512-983Vyg8NwUE7JkZ6NmOqpCZ+sh1bKv2iYTlUkzlWmA5JD2acKoxd4KVxbMmxX/85mtfdnDmTFoNKcg5DGAvxNQ==`

Aktualizacja: `npm pack htm@<wersja>`, skopiować `package/preact/standalone.module.js` jako `preact-htm.js`, przejść testy end-to-end (R-57).
