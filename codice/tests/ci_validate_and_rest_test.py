#!/usr/bin/env python3
"""
CI Suite per tpsit-5-sistemi-distribuiti:
1. Audit strutturale delle 13 Dispense (Tabella Fonti KSM, Primaria+Secondaria, zero Grado D, zero placeholder)
   e delle 13 Slide LIM + Hub index.html (data-index sequenziale, regola 2 colonne, parità TOC/counter,
   coerenza flag Generatore Esercizi, assenza bibliografia sulle slide, sintassi JS inline via Node).
2. Test funzionali HTTP live delle 3 Micro-API REST PHP (aule.php, letture.php, soglie.php):
   avvia il built-in server PHP in una cartella temporanea /tmp con uno shim PDO SQLite in-file
   (senza modificare il codice MySQL di produzione) e verifica 13 asserzioni su
   200, 201, 204 (OPTIONS CORS), 400, 401, 404, 405, 422, Bearer Token e X-API-Key.
"""

from __future__ import annotations

import json
import os
import re
import shutil
import socket
import sqlite3
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
from html.parser import HTMLParser
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
VOID_TAGS = {
    "area", "base", "br", "col", "embed", "hr", "img", "input",
    "link", "meta", "param", "source", "track", "wbr",
}


class SlideDeckParser(HTMLParser):
    def __init__(self) -> None:
        super().__init__()
        self.slides: list[dict] = []
        self._in_slide = False
        self._slide_depth = 0
        self._current: dict | None = None
        self._in_two_col = False
        self._two_col_depth = 0
        self._counter_capture = False
        self.step_counter_text = ""

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        attr_map = {k: (v or "") for k, v in attrs}
        classes = set(attr_map.get("class", "").split())
        is_void = tag.lower() in VOID_TAGS

        if tag == "span" and attr_map.get("id") == "slideStepCounter":
            self._counter_capture = True

        if tag == "section" and "slide" in classes and not self._in_slide:
            self._in_slide = True
            self._slide_depth = 1
            self._current = {
                "index": attr_map.get("data-index"),
                "type": attr_map.get("data-slide-type"),
                "has_two_col": False,
                "two_col_children": 0,
                "has_ex_gen": False,
            }
            return

        if self._in_slide and self._current is not None:
            if not is_void:
                self._slide_depth += 1

            if attr_map.get("data-widget") == "exercise-generator":
                self._current["has_ex_gen"] = True

            if not self._in_two_col and tag == "div" and "two-col" in classes:
                self._in_two_col = True
                self._two_col_depth = self._slide_depth
                self._current["has_two_col"] = True
            elif self._in_two_col and self._slide_depth == self._two_col_depth + 1:
                self._current["two_col_children"] += 1

    def handle_endtag(self, tag: str) -> None:
        if tag.lower() in VOID_TAGS:
            return
        if self._counter_capture and tag == "span":
            self._counter_capture = False
        if self._in_slide:
            if self._in_two_col and self._slide_depth == self._two_col_depth:
                self._in_two_col = False
            self._slide_depth -= 1
            if self._slide_depth == 0 and self._current is not None:
                self.slides.append(self._current)
                self._in_slide = False
                self._current = None

    def handle_data(self, data: str) -> None:
        if self._counter_capture:
            self.step_counter_text += data


def parse_generator_flags(struttura_md: str) -> dict[str, bool]:
    flags: dict[str, bool] = {}
    for line in struttura_md.splitlines():
        m = re.match(r"^\|\s*`(T\d+)`\s*\|.*\|\s*(Sì|No)\s*\|\s*Pronto\s*\|", line)
        if m:
            flags[m.group(1)] = m.group(2) == "Sì"
    return flags


def audit_course() -> None:
    print("=== [1/2] Audit strutturale Dispense KSM + Slide LIM + JS ===")
    struttura_path = REPO_ROOT / "STRUTTURA_PROGETTO.md"
    assert struttura_path.is_file(), "STRUTTURA_PROGETTO.md mancante"
    gen_flags = parse_generator_flags(struttura_path.read_text(encoding="utf-8"))
    assert len(gen_flags) == 13, f"Attesi 13 nodi in STRUTTURA_PROGETTO.md, trovati {len(gen_flags)}"

    module_dirs = sorted(
        d for d in REPO_ROOT.iterdir() if d.is_dir() and re.match(r"^\d+_T\d+_", d.name)
    )
    assert len(module_dirs) == 13, f"Attese 13 cartelle modulo, trovate {len(module_dirs)}"

    inline_scripts_to_check: list[tuple[str, str]] = []
    index_src = (REPO_ROOT / "index.html").read_text(encoding="utf-8")
    for m in re.finditer(r"<script(?![^>]*src=)[^>]*>([\s\S]*?)</script>", index_src, re.I):
        inline_scripts_to_check.append(("index.html", m.group(1)))

    for mod_dir in module_dirs:
        node_id = mod_dir.name.split("_")[1]
        disp_path = mod_dir / f"{node_id}_Dispensa.md"
        lim_path = mod_dir / f"{node_id}_LIM.html"
        assert disp_path.is_file(), f"Manca {disp_path}"
        assert lim_path.is_file(), f"Manca {lim_path}"

        disp_txt = disp_path.read_text(encoding="utf-8")
        assert "Valutazione delle Fonti secondo il Criterio KSM" in disp_txt, f"{disp_path.name}: manca sezione KSM"
        assert re.search(r"\|\s*Primaria\s*\|", disp_txt), f"{disp_path.name}: manca fonte Primaria"
        assert re.search(r"\|\s*Secondaria\s*\|", disp_txt), f"{disp_path.name}: manca fonte Secondaria"
        assert not re.search(r"(?m)^\|.*\|\s*\*{0,2}Grado D\*{0,2}\s*\|", disp_txt), (
            f"{disp_path.name}: Grado D vietato nella tabella KSM"
        )
        assert "example.org" not in disp_txt, f"{disp_path.name}: link placeholder example.org presente"

        lim_txt = lim_path.read_text(encoding="utf-8")
        assert "Valutazione delle Fonti" not in lim_txt and "Grado KSM" not in lim_txt, (
            f"{lim_path.name}: bibliografia/KSM vietata sulle slide"
        )

        parser = SlideDeckParser()
        parser.feed(lim_txt)
        slides = parser.slides
        assert len(slides) >= 6, f"{lim_path.name}: troppe poche slide ({len(slides)})"
        assert slides[0]["type"] == "cover", f"{lim_path.name}: prima slide deve essere cover"
        assert slides[-1]["type"] == "checklist", f"{lim_path.name}: ultima slide deve essere checklist"

        for expected_idx, sl in enumerate(slides):
            assert sl["index"] == str(expected_idx), (
                f"{lim_path.name}: data-index errato ({sl['index']} != {expected_idx})"
            )
            if sl["type"] == "content":
                assert sl["has_two_col"] and sl["two_col_children"] == 2, (
                    f"{lim_path.name} slide {expected_idx}: deve avere .two-col con 2 figli diretti "
                    f"(trovati {sl['two_col_children']})"
                )

        expected_counter = f"1 / {len(slides)}"
        assert parser.step_counter_text.strip() == expected_counter, (
            f"{lim_path.name}: slideStepCounter '{parser.step_counter_text.strip()}' != '{expected_counter}'"
        )

        toc_targets = [int(x) for x in re.findall(r'onclick="show\((\d+)\)"', lim_txt)]
        assert toc_targets == list(range(1, len(slides))), (
            f"{lim_path.name}: TOC show() {toc_targets} non allineato a 1..{len(slides) - 1}"
        )

        has_gen_in_html = any(sl["has_ex_gen"] for sl in slides)
        expected_gen = gen_flags[node_id]
        assert has_gen_in_html == expected_gen, (
            f"{lim_path.name}: exercise-generator={has_gen_in_html}, atteso={expected_gen}"
        )
        if expected_gen:
            assert "function mountExerciseGenerator" in lim_txt and "mountExerciseGenerator(" in lim_txt, (
                f"{lim_path.name}: mountExerciseGenerator non definito o non invocato"
            )

        for m in re.finditer(r"<script(?![^>]*src=)[^>]*>([\s\S]*?)</script>", lim_txt, re.I):
            inline_scripts_to_check.append((lim_path.name, m.group(1)))

    if shutil.which("node"):
        js_payload = json.dumps(inline_scripts_to_check)
        subprocess.run(
            [
                "node",
                "-e",
                "const items = JSON.parse(process.argv[1]);"
                "for (const [name, code] of items) { new Function(code); }",
                js_payload,
            ],
            check=True,
        )
        subprocess.run(
            ["node", "--check", str(REPO_ROOT / "codice/client-web/app.js")],
            check=True,
        )
        subprocess.run(
            ["node", "--check", str(REPO_ROOT / "assets/course-common.js")],
            check=True,
        )

    print("✓ Audit strutturale superato: 13 Dispense KSM + 13 Slide LIM + Hub + JS validi!")


def find_free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def http_call(url: str, method: str = "GET", headers: dict[str, str] | None = None, body: str | None = None):
    data = body.encode("utf-8") if body is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    for k, v in (headers or {}).items():
        req.add_header(k, v)
    try:
        with urllib.request.urlopen(req, timeout=5) as resp:
            raw = resp.read().decode("utf-8")
            return resp.status, dict(resp.headers), (json.loads(raw) if raw.strip() else None)
    except urllib.error.HTTPError as err:
        raw = err.read().decode("utf-8")
        return err.code, dict(err.headers), (json.loads(raw) if raw.strip() else None)


def run_php_rest_functional_tests() -> None:
    print("=== [2/2] Test funzionali HTTP live delle 3 Micro-API REST PHP ===")
    token = "SMART-CAMPUS-CI-TEST-TOKEN"

    with tempfile.TemporaryDirectory(prefix="sc_php_ci_") as tmp_str:
        tmp_dir = Path(tmp_str)
        api_dir = tmp_dir / "api"
        shutil.copytree(REPO_ROOT / "codice/api-php", api_dir)

        db_file = tmp_dir / "smart_campus_test.sqlite"
        conn = sqlite3.connect(db_file)
        conn.executescript(
            """
            CREATE TABLE aule (
                codice TEXT PRIMARY KEY,
                nome TEXT NOT NULL,
                piano INTEGER NOT NULL DEFAULT 1,
                soglia_co2 INTEGER NOT NULL DEFAULT 1000,
                soglia_temp REAL NOT NULL DEFAULT 27.0,
                stato TEXT NOT NULL DEFAULT 'OK',
                aggiornato_il TEXT DEFAULT CURRENT_TIMESTAMP
            );
            CREATE TABLE letture (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                codice_aula TEXT NOT NULL,
                sensore TEXT NOT NULL,
                valore REAL NOT NULL,
                unita TEXT NOT NULL DEFAULT 'ppm',
                in_allarme INTEGER NOT NULL DEFAULT 0,
                report_md TEXT,
                rilevato_il TEXT DEFAULT CURRENT_TIMESTAMP
            );
            INSERT INTO aule (codice, nome, piano, soglia_co2, soglia_temp, stato) VALUES
                ('LAB-INFO-1', 'Laboratorio Informatica 1', 1, 1000, 27.0, 'OK'),
                ('LAB-INFO-2', 'Laboratorio Sistemi e TPSIT', 1, 1000, 26.5, 'OK'),
                ('AULA-MAGNA', 'Aula Magna', 0, 1200, 26.0, 'OK');
            INSERT INTO letture (codice_aula, sensore, valore, unita, in_allarme, report_md) VALUES
                ('LAB-INFO-2', 'CO2', 640.0, 'ppm', 0, '### Rilevazione CO2');
            """
        )
        conn.close()

        # Configurazione locale in /tmp e shim DSN SQLite solo nella copia temporanea
        (api_dir / "config.php").write_text(
            f"<?php\nreturn [\n"
            f"  'db_host' => '127.0.0.1',\n"
            f"  'db_port' => '3306',\n"
            f"  'db_name' => 'smart_campus',\n"
            f"  'db_user' => 'root',\n"
            f"  'db_pass' => '',\n"
            f"  'api_token' => '{token}',\n"
            f"  'allowed_origin' => 'http://localhost:5500',\n"
            f"];\n",
            encoding="utf-8",
        )
        common_src = (api_dir / "common.php").read_text(encoding="utf-8")
        common_patched = re.sub(
            r"\$dsn\s*=\s*sprintf\([\s\S]*?\);",
            f"$dsn = 'sqlite:{db_file.as_posix()}';",
            common_src,
            count=1,
        )
        assert "sqlite:" in common_patched, "Patch DSN SQLite non applicata nella copia temporanea"
        (api_dir / "common.php").write_text(common_patched, encoding="utf-8")

        port = find_free_port()
        proc = subprocess.Popen(
            ["php", "-S", f"127.0.0.1:{port}", "-t", str(tmp_dir)],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
        base = f"http://127.0.0.1:{port}/api"

        try:
            for _ in range(25):
                try:
                    with socket.create_connection(("127.0.0.1", port), timeout=0.2):
                        break
                except OSError:
                    time.sleep(0.1)

            # 1. OPTIONS preflight CORS -> 204
            st, hdrs, _ = http_call(
                f"{base}/soglie.php",
                method="OPTIONS",
                headers={"Origin": "http://localhost:5500"},
            )
            assert st == 204, f"[1] Atteso 204 OPTIONS, ottenuto {st}"

            # 2. GET /aule.php -> 200 (3 aule)
            st, _, data = http_call(f"{base}/aule.php")
            assert st == 200 and data["totale"] == 3, f"[2] GET aule fallito: {st} {data}"

            # 3. GET /aule.php?codice=LAB-INFO-2 -> 200
            st, _, data = http_call(f"{base}/aule.php?codice=LAB-INFO-2")
            assert st == 200 and data["aula"]["soglia_co2"] == 1000, f"[3] Dettaglio aula fallito: {st} {data}"

            # 4. GET /aule.php?codice=INESISTENTE -> 404
            st, _, _ = http_call(f"{base}/aule.php?codice=LAB-999")
            assert st == 404, f"[4] Atteso 404 su aula inesistente, ottenuto {st}"

            # 5. DELETE /aule.php -> 405
            st, _, _ = http_call(f"{base}/aule.php", method="DELETE")
            assert st == 405, f"[5] Atteso 405 su DELETE aule.php, ottenuto {st}"

            # 6. POST /letture.php senza token -> 401
            st, _, _ = http_call(
                f"{base}/letture.php",
                method="POST",
                headers={"Content-Type": "application/json"},
                body=json.dumps({"aula": "LAB-INFO-2", "sensore": "CO2", "valore": 1200}),
            )
            assert st == 401, f"[6] Atteso 401 senza token, ottenuto {st}"

            # 7. POST /letture.php con JSON corrotto -> 400
            st, _, _ = http_call(
                f"{base}/letture.php",
                method="POST",
                headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"},
                body='{"aula":"LAB-INFO-2",',
            )
            assert st == 400, f"[7] Atteso 400 su JSON corrotto, ottenuto {st}"

            # 8. POST /letture.php con sensore non valido -> 422
            st, _, _ = http_call(
                f"{base}/letture.php",
                method="POST",
                headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"},
                body=json.dumps({"aula": "LAB-INFO-2", "sensore": "VENTO", "valore": 50}),
            )
            assert st == 422, f"[8] Atteso 422 su sensore invalido, ottenuto {st}"

            # 9. PUT /soglie.php fuori range (<400) -> 422
            st, _, _ = http_call(
                f"{base}/soglie.php",
                method="PUT",
                headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"},
                body=json.dumps({"aula": "LAB-INFO-2", "soglia_co2": 150}),
            )
            assert st == 422, f"[9] Atteso 422 su soglia_co2=150, ottenuto {st}"

            # 10. PUT /soglie.php valida e idempotente (2 invii consecutivi a 850 ppm) -> 200
            for _ in range(2):
                st, _, data = http_call(
                    f"{base}/soglie.php",
                    method="PUT",
                    headers={"Content-Type": "application/json", "Authorization": f"Bearer {token}"},
                    body=json.dumps({"aula": "LAB-INFO-2", "soglia_co2": 850}),
                )
                assert st == 200 and data["soglia_co2"] == 850, f"[10] PUT soglie fallita: {st} {data}"

            # 11. POST /letture.php con X-API-Key e valore 920 (> nuova soglia 850) -> 201 con in_allarme=True
            st, _, data = http_call(
                f"{base}/letture.php",
                method="POST",
                headers={"Content-Type": "application/json", "X-API-Key": token},
                body=json.dumps({"aula": "LAB-INFO-2", "sensore": "CO2", "valore": 920}),
            )
            assert st == 201 and data["in_allarme"] is True, f"[11] POST lettura allarme fallita: {st} {data}"

            # 12. GET /letture.php?aula=LAB-INFO-2&limit=5 -> 200 con nuova lettura in testa
            st, _, data = http_call(f"{base}/letture.php?aula=LAB-INFO-2&limit=5")
            assert st == 200 and data["totale"] == 2 and data["letture"][0]["valore"] == 920.0, (
                f"[12] GET letture filtrate fallita: {st} {data}"
            )

            # 13. GET /aule.php?codice=LAB-INFO-2 verifica stato aggiornato a ALLARME
            st, _, data = http_call(f"{base}/aule.php?codice=LAB-INFO-2")
            assert st == 200 and data["aula"]["stato"] == "ALLARME" and data["aula"]["soglia_co2"] == 850, (
                f"[13] Stato aula non aggiornato ad ALLARME: {st} {data}"
            )

            print("✓ Test funzionali REST PHP superati: 13/13 asserzioni HTTP (200/201/204/400/401/404/405/422)!")
        finally:
            proc.terminate()
            proc.wait(timeout=5)


if __name__ == "__main__":
    audit_course()
    run_php_rest_functional_tests()
