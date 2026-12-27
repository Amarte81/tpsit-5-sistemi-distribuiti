# Sfida UDA 4 (Modulo T10) — Caccia ai 5 Bug dell'IA

Questa cartella contiene due file **generati volutamente con 5 difetti tipici degli assistenti IA** su sistemi distribuiti.
Il tuo compito (in coppia, su un branch Git `fix/ai-audit`) è:
1. Analizzare `endpoint_audit_buggy.php` e `ModuloAuditBuggy.java`.
2. Individuare tutti i **5 difetti** (sicurezza, SQLi, CORS/HTTP status, credenziali hardcoded, concorrenza Swing EDT e robustezza rete/JSON).
3. Spiegare **quale rischio concreto produce ciascun bug** in produzione.
4. Applicare la patch corretta, testare e compilare `AI_REVIEW_LOG.template.md` rinominandolo in `AI_REVIEW_LOG.md`.
