# Frontend

Angular-Oberfläche für den Kreditantrag-Service. Allgemeine Informationen stehen in der [README im Hauptverzeichnis](../README.md).

```bash
npm ci
npm start                    # http://localhost:4200, /api wird an http://localhost:8081 weitergeleitet
npx ng test --watch=false    # Unit-Tests (Vitest)
npx ng build                 # Produktions-Build nach dist/frontend
```

Für `npm start` muss das Backend auf Port 8081 laufen, z. B. mit `docker compose up postgres backend`.
