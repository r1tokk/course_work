# Дослідження методів індексування для підвищення швидкодії запитів до БД

Вебсистема корпоративної бази знань із вбудованим модулем безруйнівного транзакційного бенчмаркінгу індексів СКБД **PostgreSQL**.

---

## Паспорт курсової роботи

| Реквізит | Значення |
| :--- | :--- |
| **Назва теми** | Дослідження методів індексування для підвищення швидкодії запитів до БД |
| **Тип проєкту** | Клієнт-серверна вебсистема корпоративної бази знань із модулем бенчмаркінгу СКБД |
| **Заклад вищої освіти** | Львівський національний університет імені Івана Франка |
| **Факультет** | Факультет електроніки та комп’ютерних технологій |
| **Кафедра** | Кафедра системного проєктування |
| **Спеціальність** | F2 «Інженерія програмного забезпечення» |
| **Виконав** | Студент групи ФеП-21 Бардак Д. Т. |
| **Науковий керівник** | ас. Кулик П. Р. |
| **Дата виконання** | Грудень 2026 р. |
| **Репозиторій проєкту** | [https://github.com/r1tokk/course_work](https://github.com/r1tokk/course_work) |

---

## Ключові можливості системи

- **Повнотекстовий та метаданний пошук:** повнотекстовий пошук по блоках статей за допомогою функціонального індексу `GIN` (`to_tsvector('simple', content) @@ to_tsquery('simple', ...)`) з логуванням запитів у `search_history` (`Hash`-індекс), а також візуальний конструктор JSONB-фільтрів із пресетами за операторами входження `@>` та наявності ключа `??` (`GIN JSONB`).
- **Блоковий редактор та картка документа:** створення й редагування статей зі структурованих блоків (`H1–H3`, `TEXT`, `CODE`, `QUOTE`) із режимом попереднього перегляду та вибіркою блоків без сортування в пам'яті (`Composite B-Tree`), персональна вкладка **«Мої документи»** (`/my-documents`), система тегів, двонапрямний граф посилань (вхідні та вихідні зв'язки), перегляд вкладень із фільтрацією PDF-документів (`Partial B-Tree`) та історія змін документа з фільтром за типом події.
- **Ієрархічна навігація категорій:** побудова дерева розділів на базі розширення PostgreSQL `ltree` та індексу `GiST` із переглядом прямих підкатегорій, пошуком піддерев за шаблонами `lquery` (`*{1}`, `IT.Databases.*`) та інтерактивними хлібними крихтами (`breadcrumbs`).
- **Безпека та контроль доступу:** безстанова автентифікація за стандартом JWT (`HMAC-SHA256`, `SessionCreationPolicy.STATELESS`), хешування паролів алгоритмом `BCrypt`, рольова модель доступу RBAC (`USER` / `ADMIN`) та захист від brute-force атак (автоматичне блокування на 15 хвилин після 5 невдалих спроб входу з відповіддю `HTTP 429 Too Many Requests`).
- **Єдина Адмін-панель (`/admin`):**
  - телеметрія активної репліки бекенду в реальному часі через HTTP-заголовок `X-Backend-Server` та `ServerInfoDto` (ідентифікатор вузла, hostname контейнера, порт, версія Java, аптайм);
  - графічне керування 7 керованими індексами PostgreSQL (перевірка наявності в `pg_indexes`, контроль фізичного розміру індексів і таблиць, відновлення відсутніх індексів разом із оновленням статистики `ANALYZE`);
  - адміністрування користувачів (створення облікових записів із ролями `USER` або `ADMIN`, пошук за email і `username`, інспекція документів автора);
  - глобальний журнал аудиту за часовим діапазоном з використанням компактного індексу `BRIN`;
  - безруйнівний транзакційний модуль бенчмаркінгу читання (`SELECT`) та запису (`INSERT` / `UPDATE`) у режимах `READ`, `WRITE`, `BOTH`: ізоляція кожного прогону через `PROPAGATION_REQUIRES_NEW`, точки збереження `SAVEPOINT`, автоматичний відкат змін `ROLLBACK` і відновлення лічильників послідовностей `setval()`, розбір планів `EXPLAIN (ANALYZE, BUFFERS)` та експорт звітів у форматах **JSON** і **CSV** (з UTF-8 BOM).

---

## Архітектура та технологічний стек

### Технологічний стек

| Рівень | Технологія / Бібліотека | Версія | Призначення |
| :--- | :--- | :--- | :--- |
| **Backend** | Java (Eclipse Temurin) | `21` | Мова програмування та середовище виконання JVM |
| **Backend** | Spring Boot (`spring-boot-starter-parent`) | `4.1.2` | Базовий фреймворк серверного застосунку |
| **Backend** | Spring WebMVC / Data JPA / Security | `4.1.2` | REST API, Hibernate ORM, пул HikariCP, безстанова JWT-безпека |
| **Backend** | PostgreSQL JDBC Driver (`org.postgresql:postgresql`) | керована Spring Boot `4.1.2` | Взаємодія з PostgreSQL, виконання `EXPLAIN (ANALYZE, BUFFERS)` |
| **Backend** | Project Lombok (`org.projectlombok:lombok`) | керована Spring Boot `4.1.2` | Генерація шаблонного коду сутностей, DTO та сервісів |
| **Backend (Test)** | JUnit 5 / MockMvc (`spring-boot-starter-*-test`) | `4.1.2` | Модульне та інтеграційне тестування контролерів і сервісів |
| **Frontend** | React / React DOM | `^19.3.1` | Побудова користувацького SPA-інтерфейсу |
| **Frontend** | React Router DOM | `^7.18.5` | Клієнтська маршрутизація та захист роутів (`RequireAuth`, `RequireAdmin`) |
| **Frontend** | Axios | `^1.21.1` | HTTP-клієнт із перехоплювачами JWT та заголовка `X-Backend-Server` |
| **Frontend** | Vite (`@vitejs/plugin-react` `^6.1.2`) | `^8.3.6` | Збірка та сервер розробки фронтенду (Node.js `22-alpine` у Docker) |
| **Frontend** | ESLint (`@eslint/js` `^10.0.1`) | `^10.14.0` | Статичний аналіз JavaScript та React Hooks (`^7.1.1`) |
| **СКБД** | PostgreSQL + розширення `ltree` | `PostgreSQL 16 / 17` | Реляційне та напівструктуроване (`JSONB`) сховище даних, індексування |
| **Інфраструктура** | Nginx (`nginx:alpine`) + Docker Compose | `alpine` / Compose v2 | Балансування навантаження L7 (`least_conn`, round-robin) та контейнеризація |

### Топологія кластера Docker Compose (`kb_net`)

Інфраструктура розгортається у внутрішній bridge-мережі `kb_net` у складі **6 контейнерів**, підключених до зовнішнього сервера PostgreSQL:

1. **`frontend-lb`** (`kb_frontend_lb`, `nginx:alpine`, порт `${FRONTEND_PORT:-80}:80`) — вхідний зворотний проксі-сервер: балансує запити до статики між `frontend-1` та `frontend-2` (додає заголовок `X-Frontend-Upstream`), а всі виклики `/api/*` перенаправляє на `backend-lb:8080` із підвищеним таймаутом `900s` для тривалих серій бенчмаркінгу.
2. **`frontend-1` та `frontend-2`** (`kb_frontend_1`, `kb_frontend_2`, `kb-frontend:latest`) — дві репліки статичного SPA-клієнта на базі Nginx.
3. **`backend-lb`** (`kb_backend_lb`, `nginx:alpine`, порт `${BACKEND_PORT:-8100}:8080`) — внутрішній балансувальник API з алгоритмом найменшої кількості активних з'єднань (`least_conn`, заголовок `X-Backend-Upstream`).
4. **`backend-1` та `backend-2`** (`kb_backend_1`, `kb_backend_2`, `kb-backend:latest`, внутрішній порт `8080`) — дві безстанові репліки Spring Boot, що ідентифікують себе заголовком `X-Backend-Server`. Ініціалізація керованих індексів на старті (`BENCHMARK_INDEXES_INIT_ON_STARTUP=true`) виконується виключно вузлом `backend-1`, після чого стартує `backend-2`. Обидві репліки підключаються через пул `KnowledgeBaseHikariPool` до зовнішнього PostgreSQL за адресою `host.docker.internal:${POSTGRES_PORT}`.

### Керовані індекси PostgreSQL (`ManagedIndex`)

| Ім'я індексу | Таблиця | Тип індексу | Вираз / Умова | Призначення в системі |
| :--- | :--- | :--- | :--- | :--- |
| `idx_blocks_doc_sort` | `blocks` | `B-Tree (Composite)` | `(document_id, sort_order)` | Вибірка блоків статті у правильному порядку без операції `Sort` |
| `idx_search_history_term_hash` | `search_history` | `Hash` | `USING HASH (search_term)` | Пошук точного збігу (`=`) пошукового запиту за сталий час `O(1)` |
| `idx_blocks_content_fts` | `blocks` | `GIN (Full-Text Search)` | `USING GIN (to_tsvector('simple', content))` | Повнотекстовий пошук по вмісту блоків за оператором `@@` |
| `idx_documents_properties_gin` | `documents` | `GIN (JSONB)` | `USING GIN (properties)` | Фільтрація JSONB-метаданих документів за операторами `@>` та `?` |
| `idx_audit_logs_created_at_brin` | `audit_logs` | `BRIN` | `USING BRIN (created_at)` | Надкомпактна часова фільтрація (`BETWEEN`) у хронологічному журналі аудиту |
| `idx_attachments_pdf_partial` | `attachments` | `Partial B-Tree` | `(document_id) WHERE mime_type = 'application/pdf'` | Часткова індексація лише PDF-вкладень документа без витрат на інші MIME-типи |
| `idx_categories_path_gist` | `categories` | `GiST (ltree)` | `USING GIST (path)` | Ієрархічні запити пошуку піддерев і предків у дереві категорій `ltree` |

---

## Структура репозиторію

```text
course_work/
├── backend/                          # Серверна частина (Spring Boot 4.1.2, Java 21)
│   ├── src/main/java/com/r1tokk/backend/   # 71 вихідний Java-файл:
│   │   ├── config/                   # 4 класи конфігурації (Security, CORS, ініціалізатори, фільтр репліки)
│   │   ├── controllers/              # 12 REST-контролерів (/api/v1/*)
│   │   ├── dto/                      # 18 DTO та enum-класів (ManagedIndex, BenchmarkScenario тощо)
│   │   ├── entities/                 # 11 JPA-сутностей та перелічень моделі БД
│   │   ├── exceptions/               # 2 класи централізованої обробки помилок
│   │   ├── repositories/             # 10 Spring Data JPA репозиторіїв
│   │   ├── security/                 # 2 класи JWT-автентифікації (JwtService, JwtAuthenticationFilter)
│   │   ├── services/                 # 11 сервісів бізнес-логіки та транзакційного бенчмаркінгу
│   │   └── BackendApplication.java   # Точка входу застосунку
│   ├── src/main/resources/
│   │   └── application.yaml          # Конфігурація DataSource, HikariCP, Hibernate (validate) та JWT
│   ├── src/test/java/com/r1tokk/backend/   # 31 тестовий клас (65 модульних і веб-тестів JUnit 5)
│   ├── Dockerfile                    # Багатоетапна збірка образу kb-backend (Maven 3.9 -> JRE 21 Alpine)
│   ├── mvnw / mvnw.cmd               # Maven Wrapper
│   └── pom.xml                       # Опис залежностей та плагінів збірки Maven
├── frontend/                         # Клієнтський SPA-застосунок (React 19, Vite 8)
│   ├── src/                          # 18 вихідних файлів клієнта:
│   │   ├── api/                      # 2 модулі HTTP-клієнта (apiClient.js, apiServices.js)
│   │   ├── components/               # 1 спільний модуль відображення блоків і JSONB (DocumentContentView.jsx)
│   │   ├── context/                  # 1 провайдер контексту авторизації (AuthContext.jsx)
│   │   ├── pages/                    # 10 компонентів сторінок UI (Search, MyDocuments, Document, Editor,
│   │   │                             #   Categories, Login, AdminPanel, Benchmarks, Users, AuditLogs)
│   │   ├── utils/                    # 1 модуль утиліт форматування (documentFormatters.js)
│   │   ├── App.jsx / App.css         # Маршрутизація, навігація та стилі інтерфейсу
│   │   └── main.jsx                  # Ініціалізація кореневого дерева React
│   ├── Dockerfile                    # Багатоетапна збірка образу kb-frontend (Node 22 -> Nginx Alpine)
│   ├── nginx.conf                    # Внутрішня конфігурація Nginx для SPA-реплік
│   ├── package.json                  # Залежності та скрипти фронтенду
│   └── vite.config.js                # Налаштування Vite (envPrefix: 'API_')
├── nginx/                            # Конфігурації балансувальників навантаження (2 файли)
│   ├── backend-lb.conf               # L7-балансувальник бекенду (least_conn, X-Backend-Upstream)
│   └── frontend-lb.conf              # Вхідний балансувальник фронтенду та проксі /api/
├── db/                               # Каталог SQL-скриптів ініціалізації схеми та генерації даних
│   └── schema.sql                    # Створення ltree, 10 таблиць, ~12,9 млн рядків (~2,3 ГБ) та 7 індексів
├── benchmarks/                       # Каталог для експортованих JSON та CSV звітів бенчмаркінгу
├── screenshots/                      # Окремий каталог для зберігання матеріалів інтерфейсу
├── docker-compose.yml                # Оркестрація кластера із 6 контейнерів у мережі kb_net
├── .env.example                      # Шаблон змінних середовища без секретів
├── .gitignore                        # Правила виключення тимчасових файлів, збірок та .env
└── README.md                         # Документація проєкту, інструкція розгортання та результати дослідження
```

### Опис основних класів та файлів

| Клас / Файл | Призначення |
| :--- | :--- |
| `backend/.../BackendApplication.java` | Точка входу серверного застосунку Spring Boot |
| `backend/.../config/SecurityConfig.java` | Конфігурація Spring Security: безстанові JWT-сесії (`STATELESS`), правила доступу RBAC (`USER` / `ADMIN`), хешування `BCrypt` і CORS |
| `backend/.../config/BackendInstanceHeaderFilter.java` | Servlet-фільтр найвищого пріоритету, що додає заголовок `X-Backend-Server` із назвою активної репліки бекенду |
| `backend/.../services/AuthService.java` | Реєстрація, автентифікація за email/`username` з генерацією JWT та захист від brute-force (`HTTP 429` на 15 хв після 5 спроб) |
| `backend/.../services/DocumentService.java` | Транзакційне керування документами, блоками вмісту (`H1–H3`, `TEXT`, `CODE`, `QUOTE`), тегами, JSONB-пошуком (`@>`, `??`) та аудитом |
| `backend/.../dto/ManagedIndex.java` | Перелік 7 керованих індексів СКБД PostgreSQL із цільовими таблицями, типами індексів та DDL-командами `CREATE INDEX` |
| `backend/.../services/IndexManagementService.java` | Перевірка стану та фізичних розмірів індексів і таблиць (`pg_indexes`, `pg_relation_size`), відновлення індексів і запуск `ANALYZE` |
| `backend/.../services/BenchmarkService.java` | Модуль безруйнівного транзакційного бенчмаркінгу (`PROPAGATION_REQUIRES_NEW`, `SAVEPOINT`, `ROLLBACK`, `setval()`) із парсингом `EXPLAIN (ANALYZE, BUFFERS)` |
| `backend/.../controllers/AdminController.java` | REST-контролер телеметрії активного вузла бекенду (`/api/v1/admin/server-info`, `ServerInfoDto`) |
| `frontend/src/App.jsx` | Головний компонент SPA: панель навігації, швидкий перехід за ID документа та захищена маршрутизація (`RequireAuth`, `RequireAdmin`) |
| `frontend/src/api/apiClient.js` | HTTP-клієнт Axios із перехоплювачами підставлення JWT (`Authorization: Bearer`) та зчитування заголовка `X-Backend-Server` |
| `frontend/src/pages/AdminPanelPage.jsx` | Єдина Адмін-панель (`/admin`), що інтегрує телеметрію сервера, керування індексами, бенчмаркінг (`BenchmarksPage`), користувачів і журнал аудиту |
| `frontend/src/pages/MyDocumentsPage.jsx` | Персональний кабінет автора з клієнтською фільтрацією, сортуванням та швидким переглядом блоків і JSONB-метаданих власних статей |
| `frontend/src/pages/DocumentEditorPage.jsx` | Інтерактивний блоковий редактор створення та оновлення документів із конструктором JSONB-властивостей і попереднім переглядом |
| `docker-compose.yml` | Декларативний опис кластера з 6 Docker-контейнерів (`frontend-lb`, `frontend-1/2`, `backend-lb`, `backend-1/2`) у мережі `kb_net` |

---

## Інструкція запуску

### Вимоги до програмного забезпечення

- **Docker** `24.0+` та **Docker Compose** `v2+` (для контейнерного розгортання кластера);
- **PostgreSQL** `16 / 17` із пакетом розширень `postgresql-contrib` (для типу даних `ltree`);
- *(Опційно для локальної розробки без Docker)*: **JDK 21** та **Node.js 22+** із пакетним менеджером **npm**.

### Крок 1. Клонування репозиторію

```bash
git clone https://github.com/r1tokk/course_work.git
cd course_work
```

### Крок 2. Налаштування змінних середовища (`.env`)

Скопіюйте шаблон конфігурації у робочий файл `.env` у корені репозиторію та задайте власні паролі й секретний ключ JWT (мінімум 32 символи):

**Linux / macOS:**

```bash
cp .env.example .env
```

**Windows (PowerShell / CMD):**

```powershell
copy .env.example .env
```

Приклад вмісту файлу `.env` (безпечні шаблонні значення):

```dotenv
DB_HOST=host.docker.internal
POSTGRES_PORT=5432
POSTGRES_DB=knowledge_base
POSTGRES_USER=postgres
POSTGRES_PASSWORD=change_me_db_password

JWT_SECRET=CHANGE_ME_STRONG_SECRET_MIN_32_CHARS
JWT_EXPIRATION_MS=86400000
LOGIN_MAX_ATTEMPTS=5
LOGIN_LOCK_MINUTES=15

ADMIN_USERNAME=admin
ADMIN_EMAIL=admin@example.com
ADMIN_PASSWORD=change_me_admin_password

FRONTEND_PORT=80
BACKEND_PORT=8100
API_URL=/api/v1
```

- Для однохостового запуску через Docker Compose із базою даних на хост-машині залиште значення за замовчуванням `DB_HOST=host.docker.internal`; для двовузлового стенда вкажіть у `.env` внутрішню IP-адресу вузла з PostgreSQL (`VM-1`) та дозвольте підключення у `postgresql.conf` і `pg_hba.conf`.
- Для локального запуску бекенду через Maven без Docker змініть значення на `DB_HOST=localhost`.

### Крок 3. Ініціалізація схеми БД та генерація тестових даних (`db/schema.sql`)

Оскільки в `backend/src/main/resources/application.yaml` активовано строгу перевірку схеми `spring.jpa.hibernate.ddl-auto: validate`, базу даних необхідно ініціалізувати в СКБД PostgreSQL перед першим стартом застосунку. Скрипт `db/schema.sql` розрахований на виконання на порожній БД `knowledge_base` і послідовно створює розширення `ltree`, усі 10 реляційних таблиць, генерує синтетичний набір даних обсягом ~2,3 ГБ (~12,9 млн записів) та будує всі 7 індексів дослідження:

```bash
psql -h localhost -U postgres -c "CREATE DATABASE knowledge_base;"
# Створення ltree, 10 таблиць, генерація ~12,9 млн рядків (~2,3 ГБ) та побудова 7 індексів:
psql -h localhost -U postgres -d knowledge_base -f db/schema.sql
```

Під час старту `backend-1` (`BENCHMARK_INDEXES_INIT_ON_STARTUP=true`) компонент `IndexInitializer` додатково перевіряє наявність усіх 7 індексів із переліку `ManagedIndex` (`CREATE INDEX IF NOT EXISTS`) та оновлює статистику `ANALYZE`.

### Крок 4. Запуск системи

**Варіант А — Повний кластер у Docker Compose (рекомендовано):**

```bash
docker compose up -d --build
```

Після запуску вебінтерфейс доступний за адресою `http://localhost` (або на порту `FRONTEND_PORT`), а балансувальник REST API — на `http://localhost:8100/api/v1`. Для зупинки кластера виконайте `docker compose down`.

**Варіант Б — Локальний запуск для розробки:**

**Linux / macOS:**

```bash
# Термінал 1 — запуск Spring Boot бекенду (автоматично імпортує ../.env, порт 8080)
cd backend
./mvnw spring-boot:run

# Термінал 2 — запуск клієнта Vite у режимі розробки (порт 5173)
cd frontend
npm install && npm run dev
```

**Windows (PowerShell / CMD):**

```powershell
# Термінал 1 — запуск Spring Boot бекенду (автоматично імпортує ../.env, порт 8080)
cd backend
.\mvnw.cmd spring-boot:run

# Термінал 2 — запуск клієнта Vite у режимі розробки (порт 5173)
cd frontend
npm install
npm run dev
```

### Крок 5. Перевірка тестів та збірки

**Linux / macOS:**

```bash
# Запуск модульних та веб-тестів серверної частини (31 тестовий клас, 65 тестів)
cd backend && ./mvnw test

# Перевірка компіляції production-бандла клієнтської частини
cd frontend && npm run build
```

**Windows (PowerShell / CMD):**

```powershell
# Запуск модульних та веб-тестів серверної частини (31 тестовий клас, 65 тестів)
cd backend
.\mvnw.cmd test

# Перевірка компіляції production-бандла клієнтської частини
cd ..\frontend
npm run build
```

---

## Довідник REST API (`/api/v1`)

Усі захищені запити очікують HTTP-заголовок `Authorization: Bearer <jwt_token>`. Відповіді бекенду містять заголовок `X-Backend-Server` з іменем вузла, що обробив виклик.

| Контролер | Метод | Шлях ендпоінта | Призначення | Рівень доступу |
| :--- | :--- | :--- | :--- | :--- |
| `AuthController` | `POST` | `/api/v1/auth/login` | Вхід за email або `username` та паролем, видача JWT (ліміт brute-force `HTTP 429`) | `permitAll` |
| `AuthController` | `POST` | `/api/v1/auth/register` | Реєстрація нового облікового запису з роллю `USER` та видача JWT | `permitAll` |
| `AuthController` | `GET` | `/api/v1/auth/me` | Отримання профілю поточного користувача за чинним JWT-токеном | `authenticated` |
| `SearchController` | `GET` | `/api/v1/search` | Повнотекстовий пошук по блоках статей (`?query=...&userId=...`, `GIN FTS`) | `authenticated` |
| `DocumentController` | `POST` | `/api/v1/documents` | Створення нового документа разом із блоками вмісту, `JSONB` та тегами | `authenticated` |
| `DocumentController` | `PUT` | `/api/v1/documents/{id}` | Редагування документа та перезапис його блоків (автор або `ADMIN`) | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/my` | Список документів поточного авторизованого користувача | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/author/{authorId}` | Список усіх документів за ідентифікатором автора (`UUID`) | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/{id}` | Отримання основних реквізитів та `JSONB`-метаданих документа | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/{id}/blocks` | Отримання впорядкованих блоків документа (`Composite B-Tree`) | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/search-meta` | Пошук документів за фрагментом `JSONB`-метаданих (`?json=...`, оператор `@>`) | `authenticated` |
| `DocumentController` | `GET` | `/api/v1/documents/search-key` | Пошук документів за наявністю ключа у `properties` (`?key=...`, оператор `??`) | `authenticated` |
| `CategoryController` | `GET` | `/api/v1/categories` | Отримання повного списку категорій бази знань | `authenticated` |
| `CategoryController` | `GET` | `/api/v1/categories/{id}/children` | Отримання прямих підкатегорій за `parent_category_id` | `authenticated` |
| `CategoryController` | `GET` | `/api/v1/categories/tree` | Вибірка піддерева категорій за шаблоном `?lquery=...` (`ltree` + `GiST`) | `authenticated` |
| `TagController` | `GET` | `/api/v1/tags` | Перелік усіх доступних у системі тегів | `authenticated` |
| `TagController` | `GET` | `/api/v1/tags/document/{documentId}` | Отримання тегів, прив'язаних до документа | `authenticated` |
| `TagController` | `POST` | `/api/v1/tags/document/{documentId}/{tagId}` | Призначення тегу документу з фіксацією дії в журналі аудиту | `authenticated` |
| `AttachmentController` | `GET` | `/api/v1/attachments/document/{documentId}` | Список усіх файлових вкладень документа | `authenticated` |
| `AttachmentController` | `GET` | `/api/v1/attachments/document/{documentId}/pdfs` | Вибірка виключно PDF-вкладень документа (`Partial B-Tree`) | `authenticated` |
| `DocumentLinkController` | `GET` | `/api/v1/links/incoming/{targetDocId}` | Список вхідних посилань на вказаний документ | `authenticated` |
| `DocumentLinkController` | `GET` | `/api/v1/links/outgoing/{sourceDocId}` | Список вихідних посилань із вказаного документа | `authenticated` |
| `DocumentLinkController` | `POST` | `/api/v1/links` | Створення зв'язку між документами (`?sourceId=...&targetId=...&type=...`) | `authenticated` |
| `AuditLogController` | `GET` | `/api/v1/audit-logs/document/{documentId}` | Повна історія дій над конкретним документом | `authenticated` |
| `AuditLogController` | `GET` | `/api/v1/audit-logs` | Глобальна вибірка журналу аудиту за діапазоном `?start=...&end=...` (`BRIN`) | `ROLE_ADMIN` |
| `AdminController` | `GET` | `/api/v1/admin/server-info` | Телеметрія поточного бекенд-інстансу (`ServerInfoDto`) | `ROLE_ADMIN` |
| `IndexController` | `GET` | `/api/v1/indexes` | Статус, тип і фізичний розмір усіх 7 керованих індексів та їхніх таблиць | `ROLE_ADMIN` |
| `IndexController` | `POST` | `/api/v1/indexes/ensure` | Створення відсутніх індексів за замовчуванням та запуск `ANALYZE` | `ROLE_ADMIN` |
| `BenchmarkController` | `GET` | `/api/v1/benchmarks/scenarios` | Опис доступних сценаріїв бенчмаркінгу та їхніх SQL-шаблонів | `ROLE_ADMIN` |
| `BenchmarkController` | `GET, POST` | `/api/v1/benchmarks/run/{scenario}` | Запуск окремого сценарію бенчмаркінгу з налаштованими параметрами | `ROLE_ADMIN` |
| `BenchmarkController` | `GET, POST` | `/api/v1/benchmarks/run-all` | Пакетне виконання всіх 7 сценаріїв бенчмаркінгу | `ROLE_ADMIN` |
| `UserController` | `POST` | `/api/v1/users` | Адміністративне створення користувача із групою `USER` або `ADMIN` | `ROLE_ADMIN` |
| `UserController` | `GET` | `/api/v1/users/search` | Пошук користувачів за підрядком `?email=...` або `?username=...` | `ROLE_ADMIN` |
| `UserController` | `GET` | `/api/v1/users/by-email` | Пошук користувача за точним значенням `?email=...` | `ROLE_ADMIN` |
| `UserController` | `GET` | `/api/v1/users/by-username` | Пошук користувача за точним значенням `?username=...` | `ROLE_ADMIN` |
| `UserController` | `GET` | `/api/v1/users/{id}` | Отримання профілю користувача за його `UUID` | `ROLE_ADMIN` |

### Параметри запуску бенчмаркінгу (`/api/v1/benchmarks/run/{scenario}` та `/api/v1/benchmarks/run-all`)

| Параметр | Обов'язковий | За замовчуванням | Опис |
| :--- | :---: | :---: | :--- |
| `mode` | Ні | `BOTH` | Режим виконання бенчмарку: `READ` (лише `SELECT`), `WRITE` (лише `INSERT` / `UPDATE`) або `BOTH` (обидві фази) |
| `iterations` | Ні | `5` | Кількість вимірюваних ітерацій для кожної фази з індексом та без індексу (допустимий діапазон `1–50`) |
| `writeRows` | Ні | `500` | Кількість рядків у пакеті модифікації даних на одну ітерацію запису у фазі `WRITE` (діапазон `1–5000`) |
| `includeExplain` | Ні | `true` | Виконання `EXPLAIN (ANALYZE, BUFFERS)` із розбором `Planning Time` та `Execution Time` на стороні PostgreSQL |

Маршрут `/api/v1/benchmarks/run/{scenario}` додатково підтримує необов'язкові параметри фільтрації конкретного сценарію: `documentId`, `searchTerm`, `ftsQuery`, `jsonFilter`, `start`, `end` (формат ISO `DATE_TIME`).

### Приклади запитів до API

**Практичні приклади викликів через `curl`:**

```bash
# 1. Автентифікація адміністратора та отримання JWT-токена
curl -X POST http://localhost:8100/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"identifier":"admin@example.com","password":"change_me_admin_password"}'

# 2. Перевірка стану та фізичних розмірів усіх 7 керованих індексів
curl -X GET http://localhost:8100/api/v1/indexes \
  -H "Authorization: Bearer <JWT_TOKEN>"

# 3. Пакетний запуск усіх сценаріїв бенчмаркінгу (читання + запис + EXPLAIN)
curl -X GET "http://localhost:8100/api/v1/benchmarks/run-all?mode=BOTH&iterations=5&writeRows=500&includeExplain=true" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

**Автентифікація (`POST /api/v1/auth/login`):**

```json
{
  "identifier": "admin@example.com",
  "password": "change_me_admin_password"
}
```

Відповідь (`200 OK`):

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "username": "admin",
    "email": "admin@example.com",
    "userGroup": "ADMIN"
  }
}
```

**Створення документа з блоками та JSONB-метаданими (`POST /api/v1/documents`):**

```json
{
  "title": "Оптимізація GIN-індексів у PostgreSQL",
  "categoryId": 2,
  "properties": "{\"status\": \"published\", \"priority\": 1, \"version\": 1}",
  "tagIds": [1, 3],
  "blocks": [
    { "blockType": "H1", "content": "Принцип роботи інвертованих списків", "sortOrder": 1 },
    { "blockType": "TEXT", "content": "Індекс GIN ефективно індексує складені значення tsvector та JSONB.", "sortOrder": 2 }
  ]
}
```

---

## Результати бенчмаркінгу (~2,3 ГБ, ~12,9 млн рядків)

Експериментальне дослідження проведено на наповненій базі знань загальним обсягом **~2,3 ГБ** (**~12,9 млн записів** сумарно у таблицях) із використанням планів виконання `EXPLAIN (ANALYZE, BUFFERS)` у транзакційно ізольованому середовищі:

| Сценарій | Індекс (`Таблиця`) | Обсяг індексу | Час PG без → з індексом | Прискорення (`PG Execution`) | Накладні витрати запису |
| :--- | :--- | ---: | ---: | ---: | :--- |
| `COMPOSITE_BTREE` | `idx_blocks_doc_sort` (`blocks`) | `49 MB` | `74 211,39 → 0,052 мс` | **`1 427 142x`** | `+308,60 %` (медіана Java; `shared hit +45,24 %`) |
| `BRIN_TIME_RANGE` | `idx_audit_logs_created_at_brin` (`audit_logs`) | `32 kB` | `36 938,15 → 2,031 мс` | **`18 187x`** | `+5,56 %` (`INSERT`) |
| `GIN_FTS` | `idx_blocks_content_fts` (`blocks`) | `132 MB` | `31 490,01 → 9,768 мс` | **`3 224x`** | `+846,09 %` (медіана Java; `shared hit +25,87 %`) |
| `PARTIAL_PDF` | `idx_attachments_pdf_partial` (`attachments`) | `1008 kB` | `53,93 → 0,035 мс` | **`1 541x`** | `+2,38 %` (`INSERT`) |
| `HASH_EXACT_MATCH` | `idx_search_history_term_hash` (`search_history`) | `94 MB` | `111,39 → 3,155 мс` | **`35,3x`** | `+12,10 %` (`INSERT`) |
| `GIN_JSONB` | `idx_documents_properties_gin` (`documents`) | `4624 kB` | `36,27 → 5,082 мс` | **`7,14x`** | `+7,26 %` (`INSERT`) |
| `LIKE_FTS_BASELINE` | `ILIKE` при наявному `idx_blocks_content_fts` (`blocks`) | `132 MB` | `10 075,54 → 10 009,74 мс` | **`1,01x`** | **`+183,95 %`** PG / **`+491,63 %`** медіана (`UPDATE`) |

### Ключові висновки дослідження

- **Максимальний приріст швидкодії (`COMPOSITE_BTREE` — `1 427 142x`):** складений B-Tree індекс `(document_id, sort_order)` замінює паралельне послідовне сканування мільйонів блоків та зовнішнє сортування (`Sort`) на точковий `Index Scan` за `0,052 мс` при помірному зростанні вартості пакетної вставки (`+308,60 %` за медіаною Java; `shared hit +45,24 %`).
- **Найвища просторова ефективність (`BRIN_TIME_RANGE` — `32 kB`, `18 187x`):** для хронологічно впорядкованого журналу аудиту індекс `BRIN` займає лише `32 kB` і додає мінімальні `+5,56 %` накладних витрат на вставку, відсікаючи нерелевантні фізичні блоки сторінок.
- **Компроміс повнотекстового пошуку (`GIN_FTS` — `3 224x` проти `+846,09 %` на записі):** функціональний `GIN`-індекс забезпечує пошук за лексемами за `9,768 мс` замість `31,49 с`, однак потребує найбільших накладних витрат під час масової вставки (`+846,09 %` за медіаною Java; `shared hit +25,87 %`) через токенізацію `to_tsvector` та оновлення інвертованого дерева.
- **Економія ресурсів частковою індексацією (`PARTIAL_PDF` — `1008 kB`, `1 541x`):** предикат `WHERE mime_type = 'application/pdf'` зменшує обсяг індексу та знижує накладні витрати запису до `+2,38 %`, оскільки нецільові вкладення не оновлюють дерево індексу.
- **Антипатерн нецільового індексування (`LIKE_FTS_BASELINE` — `1,01x` при `UPDATE +183,95 %` PG / `+491,63 %` медіана):** пошук підрядка через `ILIKE '%...%'` не здатен використати функціональний `GIN`-індекс на `to_tsvector`, виконуючи повний `Parallel Seq Scan` за `~10 с`, але водночас змушує СКБД витрачати значно більше ресурсів під час модифікації тексту блоків.

---

## Інструкція для користувача

1. **Вхід та реєстрація (`/login`, `/register`):** увійдіть за допомогою облікового запису адміністратора (заданого в `.env`) або зареєструйте новий профіль із роллю `USER`.
2. **Пошук по базі знань (`/`):** використовуйте вкладку повнотекстового пошуку по блоках статей або перемкніться на візуальний конструктор `JSONB`-метаданих із готовими пресетами фільтрів (`published`, `draft`, пріоритет, версія).
3. **Робота зі статтями (`/my-documents`, `/documents/new`, `/documents/:id`):** створюйте документи з блоків `H1`, `TEXT`, `CODE`, `QUOTE`, переглядайте власні публікації у вкладці «Мої документи», додавайте теги, міждокументні посилання, фільтруйте PDF-вкладення та перевіряйте історію змін у вкладці «Зміни».
4. **Дерево категорій (`/categories`):** переглядайте кореневі розділи, прямі підкатегорії або виконуйте пошук піддерев за шаблонами `lquery` із навігацією через хлібні крихти.
5. **Адміністрування та бенчмаркінг (`/admin`, лише `ADMIN`):** контролюйте поточний вузол кластера (`backend-1` / `backend-2`), керуйте станом 7 індексів PostgreSQL (`+ ANALYZE`), створюйте користувачів, фільтруйте глобальний аудит та запускайте ізольовані транзакційні тести швидкодії з експортом результатів у **JSON** або **CSV**.

---

## Типові проблеми та їх вирішення

| Проблема | Причина та спосіб вирішення |
| :--- | :--- |
| `SchemaManagementException` під час запуску бекенду | Активний режим `ddl-auto: validate`: попередньо виконайте на порожній БД `knowledge_base` скрипт `db/schema.sql` (створює `ltree`, 10 таблиць, тестові дані та 7 індексів) |
| Помилка підключення контейнерів до PostgreSQL | Перевірте `DB_HOST` у `.env` (`host.docker.internal` для одного хоста або IP-адреса `VM-1` на двовузловому стенді), а також дозвіл у `postgresql.conf` (`listen_addresses`) і `pg_hba.conf` |
| Відповідь `HTTP 429 Too Many Requests` при вході | Спрацював захист від brute-force після 5 невдалих спроб: зачекайте завершення 15-хвилинного блокування (`LOGIN_LOCK_MINUTES`) |
| Помилка ініціалізації ключа підпису JWT | Переконайтеся, що змінна `JWT_SECRET` у `.env` містить щонайменше 32 символи (256 біт для алгоритму `HMAC-SHA256`) |

---

## Довідка та перевірка стану

Перевірка працездатності контейнерів кластера, перегляд логів реплік бекенду та контроль балансування запитів між `backend-1` і `backend-2` через HTTP-заголовок `X-Backend-Server`:

```bash
# Перевірка стану усіх 6 контейнерів кластера kb_net
docker compose ps

# Перегляд логів обох реплік Spring Boot у реальному часі
docker compose logs -f backend-1 backend-2

# Перевірка HTTP-заголовків активної репліки (X-Backend-Server та X-Backend-Upstream)
curl -I -H "Authorization: Bearer <JWT_TOKEN>" http://localhost:8100/api/v1/admin/server-info
```

---

## Використані джерела

- Офіційна документація PostgreSQL 17: розділи *Indexes* (`B-Tree`, `Hash`, `GiST`, `GIN`, `BRIN`, `Partial Indexes`, `Indexes on Expressions`), *Full Text Search*, *JSON Types* та модуль `ltree`.
- Документація Spring Boot 4.1.2, Spring Data JPA та Spring Security.
- Документація React 19, React Router v7 та інструмента збірки Vite.
- Посібник із конфігурації зворотного проксі та балансування навантаження HTTP у Nginx (`least_conn`).
- Документація Docker Engine та специфікація Docker Compose.
