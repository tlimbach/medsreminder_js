# Meds-Reminder

Spring Boot-basierter Reminder-Service mit React/Vite Frontend und Web-Push-Unterstützung.

## Backend

- REST-API unter `/api/**` (Spring Boot 3 / Jakarta EE 10)
- Persistenz via Spring Data JPA
- Scheduler sendet Push-Benachrichtigungen, sobald Slots fällig werden

### Starten

```bash
./mvnw spring-boot:run
```

## Frontend

- React + TypeScript (Vite)
- State-Management mit TanStack Query
- Service Worker für Web-Push

### Entwicklung

```bash
cd frontend
npm install
npm run dev
```

Der Dev-Server proxyt API-Aufrufe nach `http://localhost:8080`.

### Build

```bash
cd frontend
npm run build
```

Der Produktionsbuild landet in `src/main/resources/static` und wird von Spring Boot ausgeliefert.
