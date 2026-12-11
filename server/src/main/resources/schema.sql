-- Struktura danych: WYMAGANIA.md, analiza A-02.

-- 0. Ustawienia ogólne (JSON, R-34)
CREATE TABLE IF NOT EXISTS settings (
    id         INTEGER PRIMARY KEY CHECK (id = 1),
    json       TEXT    NOT NULL,
    updated_at TEXT    NOT NULL
);

-- 1. Obszary i tematy
CREATE TABLE IF NOT EXISTS area (
    id   TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    sort INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE IF NOT EXISTS topic (
    id      TEXT PRIMARY KEY,
    area_id TEXT NOT NULL REFERENCES area(id),
    name    TEXT NOT NULL,
    app     TEXT NOT NULL,              -- która aplikacja ćwiczy ten temat (apps/<app>/)
    sort    INTEGER NOT NULL DEFAULT 0
);

-- 2. Materiał: zestawy i pytania
CREATE TABLE IF NOT EXISTS item_set (
    id          TEXT PRIMARY KEY,
    topic_id    TEXT NOT NULL REFERENCES topic(id),
    name        TEXT NOT NULL,
    reverse     INTEGER NOT NULL DEFAULT 0,
    source_text TEXT,                    -- tekst w formacie importu, NULL = materiał generowany
    version     INTEGER NOT NULL DEFAULT 1,
    sort        INTEGER NOT NULL DEFAULT 0,
    updated_at  TEXT NOT NULL,
    seed_text   TEXT                     -- R-75: treść z materiału startowego; = source_text, dopóki rodzic nie zmienił zestawu
);
CREATE TABLE IF NOT EXISTS item (
    set_id   TEXT    NOT NULL REFERENCES item_set(id),
    item_key TEXT    NOT NULL,           -- „pytanie→odpowiedź”, zgodny z kluczem postępu w aplikacjach
    ord      INTEGER NOT NULL,
    question TEXT    NOT NULL,
    answers  TEXT    NOT NULL,           -- JSON: ["odp1","odp2"]
    wrong    TEXT    NOT NULL,           -- JSON: ["błędna1"]
    hint     TEXT    NOT NULL DEFAULT '',
    reversed INTEGER NOT NULL DEFAULT 0,
    PRIMARY KEY (set_id, item_key)
);

-- Trudność pytań 1–100 (R-70): ocena Claude z seed/trudnosc.json albo z panelu; osobno od item,
-- żeby przetrwała edycję zestawu (klucz pytania się nie zmienia, gdy linijka zostaje ta sama)
CREATE TABLE IF NOT EXISTS item_difficulty (
    set_id     TEXT    NOT NULL,
    item_key   TEXT    NOT NULL,
    difficulty INTEGER NOT NULL CHECK (difficulty BETWEEN 1 AND 100),
    PRIMARY KEY (set_id, item_key)
);

-- 7. Konta: uczniowie (rodzic = administrator ze zmiennych środowiskowych)
CREATE TABLE IF NOT EXISTS student (
    id       INTEGER PRIMARY KEY,
    name     TEXT NOT NULL,
    pin_hash TEXT,
    theme    TEXT NOT NULL DEFAULT 'zwykly'   -- R-79: klocki | zwykly
);

-- 4. Cele (R-37), aktywny cel decyduje o ekranie ucznia (R-38)
CREATE TABLE IF NOT EXISTS goal (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    student_id INTEGER NOT NULL REFERENCES student(id),
    area_id    TEXT    NOT NULL REFERENCES area(id),
    name       TEXT    NOT NULL,
    set_ids    TEXT    NOT NULL,         -- JSON: ["be","s"]
    pool_size  INTEGER,                  -- NULL = wszystkie pytania z zakresu
    need       INTEGER NOT NULL DEFAULT 3,
    targets    TEXT    NOT NULL,         -- JSON: {"masteredPct":80,"testScore":90,"practiceDays":4,"maxErrorPct7d":20}
    due_date   TEXT,
    status     TEXT    NOT NULL DEFAULT 'aktywny' CHECK (status IN ('aktywny','osiągnięty','zakończony')),
    created_at TEXT    NOT NULL,
    say_tries  INTEGER NOT NULL DEFAULT 0, -- wymóg wymowy (R-27): maks. prób rozpoznania, 0 = bez wymogu
    mastered_level INTEGER NOT NULL DEFAULT 3, -- od którego poziomu pytanie jest opanowane we wskaźniku celu (R-54)
    learn_first    INTEGER NOT NULL DEFAULT 1, -- 1 = test dopiero po poznaniu całej puli w nauce (R-39), 0 = od razu (R-54)
    options        TEXT    NOT NULL DEFAULT '{}', -- JSON: kolejność, długość testu, sposób odpowiadania, porównanie odpowiedzi (R-55, R-56)
    selection      TEXT,                       -- R-70: JSON {topicIds, minDifficulty, maxDifficulty}; NULL = cel z zestawów
    pool_keys      TEXT                        -- R-70: JSON ["zestaw\u0000klucz", …] — pula ustalona przy tworzeniu, od najłatwiejszych
);

-- 5. Postęp: uczeń × pytanie (R-19, R-25)
CREATE TABLE IF NOT EXISTS progress (
    student_id INTEGER NOT NULL,
    set_id     TEXT    NOT NULL,
    item_key   TEXT    NOT NULL,
    level      INTEGER NOT NULL DEFAULT 0,
    ok         INTEGER NOT NULL DEFAULT 0,
    bad        INTEGER NOT NULL DEFAULT 0,
    last_at    TEXT,
    PRIMARY KEY (student_id, set_id, item_key)
);

-- 8. Zdarzenia odpowiedzi, id nadaje aplikacja, więc ponowne wysłanie po pracy offline nie dubluje (R-36)
CREATE TABLE IF NOT EXISTS answer_event (
    id         TEXT    PRIMARY KEY,
    student_id INTEGER NOT NULL,
    set_id     TEXT    NOT NULL,
    item_key   TEXT    NOT NULL,
    correct    INTEGER NOT NULL,
    at         TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS answer_event_at ON answer_event(student_id, at);

-- 6. Sesje i testy (R-18, R-37)
CREATE TABLE IF NOT EXISTS session (
    id         TEXT    PRIMARY KEY,
    student_id INTEGER NOT NULL,
    set_ids    TEXT    NOT NULL,
    mode       TEXT    NOT NULL CHECK (mode IN ('nauka','test')),
    questions  INTEGER NOT NULL,
    correct    INTEGER NOT NULL,
    started_at TEXT    NOT NULL,
    ended_at   TEXT    NOT NULL
);

-- 9. Pytania poznane w trybie nauki (R-39): zaliczone `need` razy pod rząd w sesji nauki.
--    Dopiero gdy cała pula celu jest poznana, odblokowuje się test.
CREATE TABLE IF NOT EXISTS learned (
    student_id INTEGER NOT NULL,
    set_id     TEXT    NOT NULL,
    item_key   TEXT    NOT NULL,
    at         TEXT    NOT NULL,
    PRIMARY KEY (student_id, set_id, item_key)
);

-- Samouczki do Scratcha (R-61, R-62, R-65)
CREATE TABLE IF NOT EXISTS tut_category (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    name       TEXT    NOT NULL,
    icon       TEXT    NOT NULL DEFAULT '',
    sort       INTEGER NOT NULL DEFAULT 0,
    sequential INTEGER NOT NULL DEFAULT 1   -- 1 = następny samouczek po zrobieniu poprzedniego (R-63)
);

CREATE TABLE IF NOT EXISTS tutorial (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    category_id   INTEGER NOT NULL REFERENCES tut_category(id),
    title         TEXT    NOT NULL,
    description   TEXT    NOT NULL DEFAULT '',
    level         INTEGER NOT NULL DEFAULT 1,   -- 1–3 gwiazdki
    sort          INTEGER NOT NULL DEFAULT 0,
    hidden        INTEGER NOT NULL DEFAULT 0,   -- szkic, widzi tylko rodzic
    needs_project INTEGER NOT NULL DEFAULT 0,   -- wymaga projektu do sprawdzenia (R-64)
    created_at    TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS tut_file (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    tutorial_id INTEGER NOT NULL REFERENCES tutorial(id),
    kind        TEXT    NOT NULL,   -- instrukcja | start | rozwiazanie
    name        TEXT    NOT NULL,   -- oryginalna nazwa (do pobrania)
    ext         TEXT    NOT NULL,
    size        INTEGER NOT NULL,
    stored      TEXT    NOT NULL,   -- nazwa na dysku w TUTORIALS_DIR
    created_at  TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS tut_file_tutorial ON tut_file(tutorial_id);

-- Przerwana runda nauki i przerwany test, do dokończenia na innym urządzeniu (R-66)
CREATE TABLE IF NOT EXISTS resume_state (
    student_id INTEGER NOT NULL,
    goal_id    INTEGER NOT NULL,
    kind       TEXT    NOT NULL,   -- runda | test
    data       TEXT    NOT NULL,   -- JSON stanu z aplikacji „Ćwicz”
    updated_at TEXT    NOT NULL,
    PRIMARY KEY (student_id, goal_id, kind)
);
