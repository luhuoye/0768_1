import sqlite3
from datetime import datetime, timezone
from .config import DB_PATH, ensure_dirs

SCHEMA = '''
CREATE TABLE IF NOT EXISTS terms (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 chinese TEXT NOT NULL,
 nuosu TEXT NOT NULL DEFAULT '',
 category TEXT DEFAULT '',
 term_type TEXT DEFAULT 'existing',
 definition TEXT DEFAULT '',
 root_analysis TEXT DEFAULT '',
 formation_method TEXT DEFAULT '',
 literal_meaning TEXT DEFAULT '',
 semantic_meaning TEXT DEFAULT '',
 source TEXT DEFAULT '',
 confidence REAL DEFAULT 0.0,
 status TEXT DEFAULT 'active',
 created_at TEXT NOT NULL,
 updated_at TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_terms_chinese ON terms(chinese);
CREATE INDEX IF NOT EXISTS idx_terms_nuosu ON terms(nuosu);
CREATE TABLE IF NOT EXISTS corpus (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 source_name TEXT NOT NULL,
 text TEXT NOT NULL,
 language TEXT DEFAULT 'unknown',
 license_note TEXT DEFAULT '',
 imported_at TEXT NOT NULL
);
CREATE TABLE IF NOT EXISTS translations (
 id INTEGER PRIMARY KEY AUTOINCREMENT,
 source_text TEXT NOT NULL,
 target_text TEXT NOT NULL,
 direction TEXT NOT NULL,
 explanation TEXT DEFAULT '',
 created_at TEXT NOT NULL
);
'''

class Database:
    def __init__(self, path=None):
        ensure_dirs()
        self.path = str(path or DB_PATH)
        with self.connect() as con:
            con.executescript(SCHEMA)

    def connect(self):
        con = sqlite3.connect(self.path)
        con.row_factory = sqlite3.Row
        return con

    def add_term(self, item):
        now = datetime.now(timezone.utc).isoformat()
        with self.connect() as con:
            con.execute('''
                INSERT INTO terms
                (chinese, nuosu, category, term_type, definition, root_analysis,
                 formation_method, literal_meaning, semantic_meaning, source,
                 confidence, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ''', (
                item.get("chinese","").strip(), item.get("nuosu","").strip(),
                item.get("category",""), item.get("term_type","ai_generated"),
                item.get("definition",""), item.get("root_analysis",""),
                item.get("formation_method",""), item.get("literal_meaning",""),
                item.get("semantic_meaning",""), item.get("source","AI 自动生成"),
                float(item.get("confidence", 0.0)), item.get("status","active"),
                now, now
            ))
            return con.execute("SELECT last_insert_rowid()").fetchone()[0]

    def search_terms(self, query="", limit=200):
        with self.connect() as con:
            if query:
                return con.execute(
                    "SELECT * FROM terms WHERE chinese LIKE ? OR nuosu LIKE ? ORDER BY id DESC LIMIT ?",
                    (f"%{query}%", f"%{query}%", limit)
                ).fetchall()
            return con.execute("SELECT * FROM terms ORDER BY id DESC LIMIT ?", (limit,)).fetchall()

    def add_translation(self, source, target, direction, explanation=""):
        now = datetime.now(timezone.utc).isoformat()
        with self.connect() as con:
            con.execute(
                "INSERT INTO translations(source_text,target_text,direction,explanation,created_at) VALUES(?,?,?,?,?)",
                (source, target, direction, explanation, now)
            )

    def add_corpus(self, source_name, text, language="unknown", license_note=""):
        now = datetime.now(timezone.utc).isoformat()
        with self.connect() as con:
            con.execute(
                "INSERT INTO corpus(source_name,text,language,license_note,imported_at) VALUES(?,?,?,?,?)",
                (source_name, text, language, license_note, now)
            )
