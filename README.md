# OneCommunity

OneCommunity is a smart property management system that combines a Spring Boot backend with multiple frontends for property admins, owners, and staff.

## What This Repo Contains

- `src/main/java` - Spring Boot backend for business logic, APIs, scheduling tasks, auditing, and integrations
- `src/main/resources/db/migration` - Flyway database migrations
- `frontend/admin-web` - React + Vite + Ant Design admin console
- `frontend/owner-app` - WeChat mini program for owners
- `frontend/staff-app` - WeChat mini program for property staff

## Core Business Modules

- `Admin auth and staff management`
  - password and WeChat login
  - staff CRUD, status control, password reset, batch operations
  - role and department management
  - staff operation logs and audit events
- `Owner management`
  - owner profile data and management fields
  - blacklist, favorite, and remark support
- `Notice management`
  - publish, draft, revoke, republish, clone, delete
  - target scope management and attachments
  - read and confirm receipts, notice statistics, operation logs
- `Work order lifecycle`
  - owner submission, detail, timeline, claim, assign, process, complete
  - evaluation, appeal, evaluation tags, attachments
  - dashboard, kanban, supervision, evidence export
- `IM and reminders`
  - work-order-linked chat sessions and messages
  - unread tracking and message reminders
  - WebSocket support for real-time notifications
- `Vehicle and parking management`
  - vehicle registration, audit, blacklist, alerts
  - parking space management, reservations, records, fee rules, orders, discounts
- `Scheduling and attendance`
  - shift definitions, shift templates, scheduling rules
  - calendar assignment, batch assignment, copy week, overtime marking
  - attendance punching, leave requests, shift swaps, holiday config
- `Owner feedback module`
  - complaint, report, suggestion, praise
  - progress records, processing SLA config, reply templates
- `Audit and risk control`
  - audit events, login events, risk alerts, archive and integrity support

## Backend Stack

- Java 21 runtime with Maven compiler release 17
- Spring Boot `3.4.3`
- Spring AI BOM `1.0.0`
- Flyway for schema migration
- MySQL-oriented schema and migration design
- WebSocket support for real-time push

See `pom.xml` for the main dependency setup.

## Frontend Apps

### Admin Web

Path: `frontend/admin-web`

- React 18
- Vite 5
- Ant Design 6
- current pages include admin login, notice management, staff management, and work-order kanban

Common commands:

```bash
cd frontend/admin-web
npm install
npm run dev
npm run build
```

Default local dev URL is `http://localhost:3001` and `/api` is proxied to the backend.

### Owner Mini Program

Path: `frontend/owner-app`

- WeChat mini program project
- covers owner login, home, notices, work-order submission, work-order list/detail, and profile

Open `frontend/owner-app` in WeChat DevTools to run it locally.

### Staff Mini Program

Path: `frontend/staff-app`

- WeChat mini program project for property employees
- includes workbench-oriented scenarios such as work-order processing and vehicle audit

Open `frontend/staff-app` in WeChat DevTools to run it locally.

## Database and Migrations

Flyway migrations live in `src/main/resources/db/migration`.

Current migration history covers:

- initial schema
- auth-related user fields
- notice operation logs and IM/alert extensions
- departments and roles
- work-order attachment blob storage
- owner management enhancements
- audit events, login events, risk alerts, archive support
- scheduling
- reminders
- vehicle and parking modules
- parking pricing
- owner feedback and feedback configuration

## Suggested Local Startup

### Backend

```bash
mvn spring-boot:run
```

### Admin Web

```bash
cd frontend/admin-web
npm install
npm run dev
```

### Mini Programs

- open `frontend/owner-app` with WeChat DevTools
- open `frontend/staff-app` with WeChat DevTools

## Current Product Direction

This project is already structured as a unified property service platform rather than a single feature demo. It supports collaboration between:

- property administrators
- property staff
- community owners

The current codebase is especially strong in these areas:

- work-order lifecycle management
- notice publishing and traceability
- staff and permission operations
- scheduling and attendance
- parking and vehicle operations
- auditability and operational traceability

## Notes

- The backend already contains strong data foundations for future AI reporting and summary features.
- The repo includes both web and mini-program clients, making it suitable for multi-role closed-loop workflows.
- When extending the schema, new tables and columns should be added through Flyway migration files under `src/main/resources/db/migration`.
