# Finora — Personal Finance & Cashflow Intelligence Platform

Finora adalah aplikasi manajemen keuangan pribadi (multi-account, transaksi, budget, recurring transaction, cashflow forecast) dengan sentuhan gamifikasi ringan.

## Tech Stack
- **Language**: Java 21
- **Framework**: Spring Boot 3.3.x
- **Build tool**: Maven
- **Database**: PostgreSQL 16
- **Migration**: Flyway
- **ORM**: Spring Data JPA (Hibernate)
- **Security**: Spring Security + JWT
- **Validation**: Jakarta Bean Validation
- **Testing**: JUnit 5, Mockito
- **Docs**: springdoc-openapi (Swagger UI)
- **Mapper**: MapStruct

---

## Cara Menjalankan Aplikasi

### Prerequisites
1. **Java 21** terpasang.
2. **PostgreSQL** aktif di port `5432` dengan database `finora_dev`.
   - Username: `finora`
   - Password: `finora123`

### Menjalankan Unit Test
Untuk menjalankan unit test tanpa memerlukan koneksi database (menggunakan mock):
```bash
cd backend
./mvnw test
```
*(Untuk Windows PowerShell/CMD, gunakan `.\mvnw test`)*

### Menjalankan Aplikasi Secara Lokal
Untuk menjalankan server Spring Boot dengan profile `dev` (Swagger UI aktif di `http://localhost:8080/api/swagger-ui.html`):
```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```
*(Untuk Windows PowerShell/CMD, gunakan `.\mvnw spring-boot:run -Dspring-boot.run.profiles=dev`)*

---

## Struktur Folder Project (Ringkas)
- `backend/`: Source code Spring Boot backend.
- `docs/`: Dokumentasi arsitektur, database, API spec, dan fitur Fase 1.
- `README.md`: Panduan umum project.
- `CLAUDE.md`: Panduan & absolute rules untuk AI coding agent.
