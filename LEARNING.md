# Krikbuzz Live — My Learning Guide

> Simple notes so I understand every part of my project. Updated after every feature.

## Folder tree (current)

```
Krikbuzz app/
├── CLAUDE.md, DESIGN.md, LEARNING.md, WALKTHROUGH.md, API_FLOW.md   (docs)
├── Krikbuzz-frontend/   React app (Vite)
│   ├── package.json     Libraries + scripts (npm run dev / build)
│   ├── vite.config.js   Dev server; sends /api and /ws to the backend on 8080
│   ├── index.html       The one HTML page; React fills <div id="root">
│   └── src/
│       ├── main.jsx         Starting point: puts <App/> on the page
│       ├── App.jsx          Picks the screen: login, home or guest
│       ├── useAuth.js       Who is logged in; saves/clears the token
│       ├── api/client.js    fetch helper: adds Bearer token, reads errors
│       ├── api/auth.js      signup(), login(), me()
│       ├── pages/AuthPage.jsx   Log in / Sign up form
│       ├── pages/HomePage.jsx   "Hi, name" card after login (Live screen later)
│       ├── components/      Header, TextField, AvatarPicker, Icons
│       ├── utils/validate.js    Same input rules as the backend
│       └── styles/          theme.css (colours) + app.css (layout)
└── Krikbuzz-backend/
    ├── pom.xml          Maven file: Java version + libraries
    ├── .env.dev         My local secrets (NOT in git)
    └── src/
        ├── main/java/com/krikbuzz/
        │   ├── KrikbuzzApplication.java   Starting point (main method)
        │   ├── config/
        │   │   ├── SecurityConfig.java    Which APIs are public, which need a token
        │   │   └── AdminSeeder.java       Creates the admin account at startup
        │   ├── controller/
        │   │   ├── HealthController.java  GET /api/health
        │   │   └── AuthController.java    signup, login, me
        │   ├── dto/                       Shapes of request and response JSON
        │   │   ├── SignupRequest.java, LoginRequest.java
        │   │   └── AuthResponse.java, UserDto.java
        │   ├── entity/
        │   │   ├── User.java              One row of the users table
        │   │   └── Role.java              FAN or ADMIN
        │   ├── exception/
        │   │   ├── ApiException.java          An error with an HTTP status
        │   │   └── GlobalExceptionHandler.java Turns errors into clean JSON
        │   ├── repository/
        │   │   └── UserRepository.java    Talks to the users table
        │   ├── security/
        │   │   ├── JwtService.java        Makes and checks tokens
        │   │   ├── JwtAuthFilter.java     Reads the token on every request
        │   │   └── AuthUser.java          "Who is calling" (id, email, role)
        │   └── service/
        │       ├── AuthService.java       Signup and login logic
        │       └── AvatarOptions.java     The list of allowed avatars
        ├── main/resources/
        │   ├── application.properties      Common settings (DB, JWT, admin)
        │   ├── application-dev.properties  Laptop settings
        │   ├── application-prod.properties Live server settings
        │   └── db/migration/
        │       └── V1__create_users_table.sql  SQL that creates the users table
        ├── test/java/com/krikbuzz/        Tests (unit + contract)
        └── test/resources/
            └── application-test.properties  Tests use a fake in-memory database
```

## Feature 0: Project setup ✅

### What it is
An empty Spring Boot project that starts, with two settings modes (dev and prod)
and a safe place for secrets.

### Concepts in simple words
- **Maven**: a tool that downloads the libraries listed in `pom.xml` and builds the app.
- **pom.xml**: the shopping list of the project. It says "Java 17" and which
  Spring libraries we need. The parent `spring-boot-starter-parent` picks
  matching versions for all Spring libraries, so we don't write versions ourselves.
- **Starter**: a bundle of libraries for one job. `starter-web` = REST APIs + Tomcat server.
- **@SpringBootApplication**: tells Spring "start here, scan this package for my classes".
- **Profile**: a set of settings for one place. `dev` = my laptop, `prod` = live server.
  `application-dev.properties` is used only when the dev profile is active.
- **spring.profiles.default=dev**: if nobody chooses a profile, use dev. On the
  server we set `SPRING_PROFILES_ACTIVE=prod`.
- **.env file**: a text file of secrets like `DB_PASSWORD=...`. Spring Boot does not
  read .env by itself, so we added
  `spring.config.import=optional:file:.env.dev[.properties]`.
  `optional:` = don't crash if the file is missing. `[.properties]` = read it like a
  properties file.
- **${PORT:8080}**: use the env variable PORT; if it's not there, use 8080.
  Hosting sites give the port this way.
- **.gitignore**: real secret files never go to GitHub. Only `.example` files do.

### Flow when the app starts
1. `main()` runs `SpringApplication.run(...)`.
2. Spring reads `application.properties` → sees default profile `dev`.
3. Spring reads `application-dev.properties` → imports `.env.dev`.
4. Tomcat starts on port 8080 → "Started KrikbuzzApplication".

### Key files to read
- `pom.xml`
- `src/main/resources/application*.properties`

### Common mistakes
- Running from the wrong working directory → `.env.dev` not found (it's optional,
  so no error, but values are missing).
- Putting real secrets in `.properties` files or in git.
- IntelliJ language level higher than 17 → code works in IDE, fails in deploy.

## Feature 1: Health API ✅

### What it does
A tiny API that says "I'm alive". The judges call `GET /api/health` first to see
if our server is running. It must return exactly `{ "status": "ok" }`.

### Files
- `controller/HealthController.java`: the API itself.
- `controller/HealthControllerTest.java`: a test that calls the API and checks the answer.

### Concepts in simple words
- **@RestController**: this class answers web requests, and whatever a method returns
  is sent back as JSON.
- **@RequestMapping("/api")**: every API in this class starts with `/api`.
- **@GetMapping("/health")**: this method runs for `GET /api/health`.
- **Map.of("status", "ok")**: a tiny key-value object. Spring turns it into
  `{ "status": "ok" }` automatically (using a library called Jackson).
- **Why no service or database?** There's no logic and nothing to save. It only
  proves the app is up.
- **@WebMvcTest**: starts only the web part of Spring for the test (fast), not the
  whole app.
- **MockMvc**: a fake browser inside the test. It sends `GET /api/health` without a
  real server.
- **jsonPath("$.status")**: reads the `status` field from the JSON reply.

### Flow
1. Request: `GET /api/health`
2. Spring finds the method with `@GetMapping("/health")` in `HealthController`.
3. `health()` returns `Map.of("status", "ok")`.
4. Spring sends back `{ "status": "ok" }` with HTTP 200.

### Example
```
GET http://localhost:8080/api/health
→ 200 OK
{ "status": "ok" }
```

### Try it yourself
Run the app, open `http://localhost:8080/api/health` in the browser.

### Common mistakes
- Returning the plain text `ok` instead of JSON. The judges expect the exact JSON.
- Wrong path like `/health` without `/api`.
- Later, when we add Spring Security, this API must stay public, or the judges
  get 401 (not allowed).

## Feature 2: Signup, login and roles ✅

### What it does
A fan can sign up and log in. After that they get a **token**, a kind of digital
ID card. The phone sends this token with every request, so the server knows who
they are and whether they're a fan or an admin.

### The users table

| Column | What it stores | Rule |
|---|---|---|
| id | A number, goes up by itself | Primary key |
| email | Login email, saved in lowercase | Required, no duplicates |
| password_hash | Scrambled password (BCrypt) | Required. Never the real password |
| name | Real name | Required |
| nickname | Fun name shown in chat and leaderboard | Optional, no duplicates |
| avatar | Key of a ready-made avatar, like `helmet` | Optional |
| role | `FAN` or `ADMIN` | Signup always gives `FAN` |
| created_at | When they signed up | Set automatically |

The table is created by the SQL file `V1__create_users_table.sql`.

### Big ideas in simple words
- **BCrypt (password hash)**: turns `secret123` into something like `$2a$10$Xy...`.
  You can't turn it back. At login, BCrypt scrambles the typed password the same way
  and compares. Even if someone steals the database, they can't read passwords.
- **JWT token**: a long string with 3 parts: header, data (user id, email, role,
  expiry time) and a **signature**. The signature is made with our secret key
  (`JWT_SECRET`). If anyone changes even one letter, the signature no longer
  matches and we reject it. Our tokens expire after 1 day.
- **Bearer token**: the phone sends `Authorization: Bearer <token>` in every request.
- **Stateless**: the server remembers nothing between requests. The token itself says
  who you are. That makes it easy to run many servers later.
- **Filter**: code that runs before every controller. Our `JwtAuthFilter` reads the
  token and tells Spring "this is user 7, role FAN".
- **SecurityConfig**: the rule book. Health, signup, login, watching matches, ask and
  WebSocket are public. Everything else needs a token, else **401**.
- **Roles on the server**: admin APIs will use `@PreAuthorize("hasRole('ADMIN')")`.
  Even if someone hacks the screen, the server still says no (**403**).
- **AdminSeeder**: when the app starts, it creates the admin from `ADMIN_EMAIL` and
  `ADMIN_PASSWORD` if the admin doesn't exist. Nobody can sign up as admin.
- **Flyway**: runs our SQL files in order (V1, V2...) and remembers which ones already
  ran, in its own table `flyway_schema_history`. Never edit an old file; add a new one.
- **ddl-auto=validate**: Hibernate doesn't create tables. It only checks that our Java
  `User` class matches the real table, and stops the app if they don't.
- **DTO**: separate classes for what goes in and out. `UserDto` never has the password hash.
- **@Valid**: checks the input first (real email, password 6+ chars). Bad input → **400**
  with the list of wrong fields.
- **Same error for wrong email and wrong password**: "Invalid email or password", so an
  attacker can't find out which emails are registered.
- **H2 for tests**: tests use a fake database in memory, acting like PostgreSQL. So
  tests don't need my real database or secrets.

### Flow: signup
1. Phone sends `POST /api/auth/signup` with `{email, password, name}` (+ optional nickname, avatar).
2. `JwtAuthFilter`: no token, fine, signup is public.
3. `AuthController.signup()`: `@Valid` checks the input.
4. `AuthService.signup()`: lowercase email → check email not taken → check nickname
   not taken → check avatar is allowed → BCrypt the password → role FAN → save.
5. `UserRepository.save()` → row inserted into `users`.
6. `JwtService.createToken()` makes the token.
7. Reply: `{ "token": "...", "user": {...} }`.

### Flow: login
1. `POST /api/auth/login` with `{email, password}`.
2. `AuthService.login()`: find user by email → BCrypt compares passwords.
3. Wrong email or password → **401**. Right → token + user.

### Flow: any protected request (example `GET /api/auth/me`)
1. Phone sends `Authorization: Bearer <token>`.
2. `JwtAuthFilter` → `JwtService.parseToken()` checks signature and expiry.
3. Valid → Spring knows the user. Not valid → stays anonymous → **401**.
4. `AuthController.me()` gets the user via `@AuthenticationPrincipal`.

### Example
```
POST /api/auth/signup
{ "email": "ravi@gmail.com", "password": "secret123", "name": "Ravi",
  "nickname": "SixerKing", "avatar": "helmet" }

→ 200
{ "token": "eyJhbGciOi...",
  "user": { "id": 2, "email": "ravi@gmail.com", "name": "Ravi",
            "nickname": "SixerKing", "displayName": "SixerKing",
            "avatar": "helmet", "role": "fan" } }
```

### Allowed avatars
`bat, ball, helmet, stumps, gloves, trophy, cap, pads`. We only store the word. The
frontend will show an icon or emoji for each. No image upload.

### Key code to read
- `service/AuthService.java`: `signup()` and `login()`
- `security/JwtService.java`: `createToken()` and `parseToken()`
- `security/JwtAuthFilter.java`: `doFilterInternal()`
- `config/SecurityConfig.java`: the public vs protected rules

### Error codes
| Code | When |
|---|---|
| 400 | Bad input (not an email, short password, unknown avatar) |
| 401 | Wrong login, or missing / fake / expired token |
| 403 | Logged in but wrong role (e.g. a fan calling an admin API) |
| 409 | Email or nickname already taken |

### Common mistakes
- `JWT_SECRET` shorter than 32 characters → app won't start (on purpose).
- Forgetting to keep `/api/health` public → the judges get 401.
- Editing `V1__create_users_table.sql` after it ran → Flyway error. Add `V2__...` instead.
- Returning the `User` entity directly → the password hash would leak. Always use `UserDto`.

## Feature 3: Login and Sign up screens (frontend) ✅

### What it does
The first React screens, in the light cricket theme. A fan can sign up (name, email,
password, optional nickname and avatar), log in, see their profile, log out, or
continue as a guest. It talks to the real auth APIs from Feature 2.

### Big ideas in simple words
- **Component** = a function that returns a piece of screen. `TextField` draws one input,
  `AuthPage` puts many pieces together.
- **Props** = values a parent gives a child. `App` gives `onSignedIn` to `AuthPage`.
- **State** (`useState`) = a value that redraws the screen when it changes. The form
  values, the errors and "is it loading" are state.
- **Hook** (`useAuth`) = a reusable function holding state. It keeps the logged-in user
  for the whole app.
- **Token in localStorage**: after login we save the token in the browser, so a page
  refresh keeps you logged in. On load we call `GET /api/auth/me` to check it is still
  valid; if not, we delete it. (Trade-off: a script on the page could read localStorage.
  Fine for this project; big apps often use httpOnly cookies.)
- **Check twice**: `validate.js` checks input in the browser (fast feedback), and the
  backend checks again with `@Valid` (the real protection, the browser can be faked).
- **Vite proxy**: the browser calls `/api/...` on port 5173 and Vite passes it to 8080.
  So no CORS setup is needed while developing.

### Flow: sign up
```mermaid
flowchart LR
  A[AuthPage form] -->|validateSignup ok| B[authApi.signup]
  B --> C[api client: fetch POST /api/auth/signup]
  C --> D[Backend AuthController.signup]
  D -->|token + user| E[useAuth.signIn]
  E -->|save token| F[localStorage]
  E --> G[HomePage shows Hi, name]
```

### How each error is shown
| Backend reply | Where the fan sees it |
|---|---|
| 400 with `fields` | Red text under that input |
| 401 Invalid email or password | Red box at the top of the form |
| 409 Email / Nickname taken | Red text under email or nickname |
| Server down | Red box: "Cannot reach the server" |

### Accessibility (rule M7)
- Every input has a real `<label>`. Errors are linked with `aria-describedby`.
- Avatars work like radio buttons for screen readers. Buttons are at least 44 px tall.
- Inputs use font size 16 px, so iPhones don't zoom in when you tap them.

### Try it yourself
```
# terminal 1: start the backend (IntelliJ run, port 8080)
# terminal 2:
cd Krikbuzz-frontend
npm install
npm run dev
```
Open http://localhost:5173, sign up, refresh the page (you stay logged in), log out.
Log in with the admin email from `.env.dev` to see the ADMIN badge.

### Common mistakes
- Backend not running → "Cannot reach the server".
- Changing colours inside components → change them in `styles/theme.css` instead.
- Committing `node_modules/` or `dist/` → both are in `.gitignore`.

## Next features (filled in as we build)
2. Matches, balls, scoreboard
3. Simulator + replay
4. WebSocket hub
5. Predictions + leaderboard
6. Chat + moderation
7. AI commentary + ask
