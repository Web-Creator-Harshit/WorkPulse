# WorkPulse – Employee Daily Activity & Work Log Management System

    workpulse/
      backend/    Spring Boot 3 + PostgreSQL  ->  cd backend && docker compose up --build   (http://localhost:8000)   |  tests: mvn test
      frontend/   React + Vite + Tailwind     ->  cd frontend && cp .env.example .env && npm install && npm run dev   (http://localhost:5173)

First admin comes from SEED_ADMIN_EMAIL / SEED_ADMIN_PASSWORD in backend/.env (see HOW_TO_RUN.md). Public sign-up files a request that an admin must approve; no credentials in source.
Phase 1 + 2 + security hardening (see SECURITY.md) + Phase 3 essentials (analytics dashboard, employee performance snapshot, admin notification centre).
