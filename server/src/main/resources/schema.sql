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
    origin      TEXT NOT NULL DEFAULT 'wlasny',  -- 'repo' = z katalogu material/ (R-68), 'wlasny' = zestaw rodzica
    repo_hash   TEXT,                    -- skrót pliku z repozytorium: zmiana = aktualizacja przy starcie
    level       TEXT,                    -- klasa / poziom (np. „kl. 5”, „A2”)
    tags        TEXT NOT NULL DEFAULT '[]'  -- JSON: ["gramatyka"]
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

-- 7. Konta: uczniowie (rodzic = administrator ze zmiennych środowiskowych)
CREATE TABLE IF NOT EXISTS student (
    id       INTEGER PRIMARY KEY,
    name     TEXT NOT NULL,
    pin_hash TEXT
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
    status     TEXT    NOT NULL DEFAULT 'aktywny' CHECK (status IN ('aktywny','osiągnięty','zakończony','zaplanowany')),
    created_at TEXT    NOT NULL,
    say_tries  INTEGER NOT NULL DEFAULT 0, -- wymóg wymowy (R-27): maks. prób rozpoznania, 0 = bez wymogu
    item_keys  TEXT,                     -- R-71: cel z wybranych pytań, JSON [{"setId":"be","key":"…"}]; NULL = całe zestawy
    queue_pos  INTEGER                   -- R-70: miejsce w kolejce celów obszaru (status 'zaplanowany')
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
