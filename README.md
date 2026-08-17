# Kreditantrag-Service

[![CI](https://github.com/faridzaidev/kreditantrag/actions/workflows/ci.yml/badge.svg)](https://github.com/faridzaidev/kreditantrag/actions/workflows/ci.yml)

> **Demo-Projekt mit fiktiven Daten.** Alle Namen, Beträge und Benutzer sind erfunden. Es gibt keinen Bezug zu einer realen Bank.

Ein kleines System für Kreditanträge: Sachbearbeiter legen Anträge an und reichen sie ein, Prüfer prüfen und entscheiden. Das Vier-Augen-Prinzip wird im Backend durchgesetzt. Backend mit Java 21 und Spring Boot 4, Frontend mit Angular 22, Datenbank PostgreSQL mit Liquibase.

![Screenshot der Anwendung](docs/screenshot.png)

## Starten

Voraussetzung: Docker mit Docker Compose.

```bash
docker compose up --build
```

| Was | URL |
|---|---|
| Frontend | http://localhost:8080 |
| Swagger UI | http://localhost:8081/swagger-ui.html |
| Health | http://localhost:8081/actuator/health |

| Benutzer | Passwort | Rollen | Zweck |
|---|---|---|---|
| `clerk` | `demo` | CLERK | legt Anträge an und reicht sie ein |
| `approver` | `demo` | APPROVER | prüft und entscheidet |
| `manager` | `demo` | CLERK, APPROVER | zeigt das Vier-Augen-Prinzip |

## Rundgang in 2 Minuten

1. Als **`clerk`** anmelden, „Neuer Antrag“ wählen, das Formular ausfüllen und speichern. Im Detailbereich „Einreichen“ klicken.
2. Abmelden und als **`manager`** anmelden. Antrag **KA-2026-000006** (Klara Musterfrau) öffnen: `manager` hat ihn selbst angelegt, deshalb gibt es keine Schaltflächen zum Prüfen oder Entscheiden.
3. Auch die API lehnt das ab (Antwort `403` mit `"code": "FOUR_EYES_VIOLATION"`):
   ```bash
   curl -u manager:demo -X POST http://localhost:8080/api/v1/loan-applications/d0000000-0000-0000-0000-000000000006/transitions \
        -H 'Content-Type: application/json' -d '{"action": "START_REVIEW", "version": 1}'
   ```
4. Als `manager` den in Schritt 1 angelegten Antrag öffnen, „Prüfung beginnen“ und dann „Ablehnen“ klicken. Ohne Begründung lässt sich die Ablehnung nicht bestätigen. Der Statusverlauf zeigt jeden Schritt mit Person und Zeitpunkt.
5. Als **`approver`** Antrag KA-2026-000006 öffnen, „Prüfung beginnen“ und „Genehmigen“ klicken.

## Tests

```bash
cd backend && ./mvnw verify                                    # braucht ein laufendes Docker (Testcontainers)
cd frontend && npm ci && npx ng test --watch=false && npx ng build
```

- **Unit-Tests ohne Spring:** jede Kombination aus Status und Aktion, Vier-Augen-Prinzip, Pflichtkommentar bei Ablehnung.
- **Service (Mockito):** Historie bei jeder Änderung, nichts wird gespeichert, wenn eine Regel verletzt ist.
- **Web (MockMvc):** Validierung, Problem-Details-Format, 401/403, Rollen-Mapping für Entra-JWTs.
- **Integration (Testcontainers, PostgreSQL):** Liquibase inkl. Rollback, Schema-Validierung durch Hibernate, kompletter Ablauf, Filter und Paging, Demo-Daten, zwei gleichzeitige Entscheidungen.
- **Frontend (Vitest):** Login, Schaltflächen gemäß `allowedActions`, Formularvalidierung.

Die CI führt das Backend auf Java 21 und 25 aus, testet und baut das Frontend und baut beide Docker-Images.

## Grenzen und was für die Produktion fehlt

- **Profil `entra`** (OAuth2 Resource Server für Microsoft Entra ID) ist nur mit gemockten Tokens getestet, nicht gegen einen echten Tenant. Das Frontend unterstützt nur das Profil `demo`; ein MSAL-Login fehlt.
- **Profil `demo`** nutzt HTTP Basic mit fest eingebauten Benutzern. Das Passwort wird bei jeder Anfrage mit BCrypt geprüft und nach einem Neuladen der Seite erneut abgefragt.
- Für die Produktion fehlen u. a.: TLS, Secrets-Management statt Passwörtern in `docker-compose.yml`, Security-Header (CSP), Monitoring und Tracing, Backups, ein Lösch- und Aufbewahrungskonzept (DSGVO) sowie ein Penetrationstest.

Architekturentscheidungen: [docs/DECISIONS.md](docs/DECISIONS.md). Lizenz: [MIT](LICENSE).
