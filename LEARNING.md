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
        │   ├── component/                 Helper beans that are not services
        │   │   ├── SimulatorScheduler.java  Every 2.5 s: play a ball in "demo"
        │   │   ├── SimulatorControl.java    On/off switch for the simulator
        │   │   ├── MatchSocketHandler.java  /ws: a fan connects, gets missed balls, then live
        │   │   ├── MatchSocketHub.java      List of fans per match; sends each new ball to all
        │   │   └── FanConnection.java       One fan: last seq sent, waiting queue during catch-up
        │   ├── config/
        │   │   ├── SecurityConfig.java    Which APIs are public, which need a token
        │   │   ├── AdminSeeder.java       Creates the admin account at startup
        │   │   ├── SchedulingConfig.java  Turns on @Scheduled (the simulator timer)
        │   │   └── WebSocketConfig.java   Turns on WebSocket at /ws
        │   ├── controller/
        │   │   ├── HealthController.java  GET /api/health
        │   │   ├── AuthController.java    signup, login, me
        │   │   └── MatchController.java   matches list, one match, balls?since
        │   ├── dto/                       Shapes of request and response JSON
        │   │   ├── SignupRequest.java, LoginRequest.java
        │   │   ├── AuthResponse.java, UserDto.java
        │   │   ├── MatchDto.java, MatchesResponse.java, ScoreboardDto.java
        │   │   ├── BallDto.java, BallsResponse.java, NewBall.java
        │   │   └── BallSavedEvent.java    "A ball was saved" message for the WebSocket hub
        │   ├── entity/
        │   │   ├── User.java              One row of the users table
        │   │   ├── Role.java              FAN or ADMIN
        │   │   ├── Match.java             One row of the matches table
        │   │   ├── Ball.java              One row of the balls table (one delivery)
        │   │   ├── MatchStatus.java, ExtraType.java   LIVE/ENDED, WD/NB
        │   │   ├── Commentary.java        One row of the commentary table (one line per ball)
        │   │   └── CommentarySource.java  AI or FALLBACK
        │   ├── exception/
        │   │   ├── ApiException.java          An error with an HTTP status
        │   │   └── GlobalExceptionHandler.java Turns errors into clean JSON
        │   ├── repository/
        │   │   ├── UserRepository.java    Talks to the users table
        │   │   ├── MatchRepository.java   Talks to matches (+ row lock for new balls)
        │   │   ├── BallRepository.java    Talks to balls (since, by game, last ball)
        │   │   └── CommentaryRepository.java  Talks to commentary (by ball, many balls)
        │   ├── security/
        │   │   ├── JwtService.java        Makes and checks tokens
        │   │   ├── JwtAuthFilter.java     Reads the token on every request
        │   │   └── AuthUser.java          "Who is calling" (id, email, role)
        │   ├── service/
        │   │   ├── AuthService.java       Signup and login logic
        │   │   ├── MatchService.java      Matches + their live score
        │   │   ├── BallService.java       Save a ball with the next seq; balls since
        │   │   ├── BallSimulator.java     Makes one random ball and saves it
        │   │   └── SimulatorService.java  Admin actions: start, stop, reset, step
        │   └── util/                      Plain helper classes (no Spring annotation)
        │       ├── AvatarOptions.java     The list of allowed avatars
        │       ├── ScoreCalculator.java   Score maths: runs, wickets, overs, run rate
        │       ├── GameState.java         Where the next ball goes (innings, over, batter)
        │       └── Squads.java            India and Australia squads (real names, simulated match)
        ├── main/resources/
        │   ├── application.properties      Common settings (DB, JWT, admin)
        │   ├── application-dev.properties  Laptop settings
        │   ├── application-prod.properties Live server settings
        │   └── db/migration/
        │       ├── V1__create_users_table.sql  SQL that creates the users table
        │       ├── V2__create_matches_and_balls.sql  matches + balls tables, demo match
        │       ├── V3__create_commentary_table.sql   commentary table
        │       └── V4__rename_demo_teams.sql   demo match = India vs Australia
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

## Feature 4: Matches, balls and scoreboard ✅

### What it does
Saves every ball with a number (`seq`), works out the scoreboard from the balls, and
gives two public APIs: the matches list and "balls after seq". The simulator (next
feature) will be the one creating balls.

### The tables
```mermaid
erDiagram
    matches ||--o{ balls : "one match, many balls"
    balls ||--o| commentary : "one ball, at most one line"
```
**matches**: `id` (text, e.g. `demo`), `team_a`, `team_b`, `status` (LIVE/ENDED),
`overs_per_innings` (5), `current_game_no` (the demo loops: 1, 2, 3...), `created_at`.
The migration also adds the `demo` row.

**balls** (one row = one delivery): `id`, `match_id`, `seq`, `game_no`, `innings`,
`over_no` (starts at 1), `runs` (extras included), `extra_type` (NULL, WD or NB),
`is_wicket`, `batter`, `bowler`, `created_at`.
Rule: `UNIQUE (match_id, seq)`, so the same number can never appear twice.

**commentary** (one row = the line for one ball, table ready, filled by the AI feature):
`id`, `ball_id` (UNIQUE, so at most one line per ball), `text` (max 300), `source`
(`AI` or `FALLBACK`), `created_at`.
- Why a separate table: the ball is saved and sent to fans first; the line comes a
  moment later. So a ball row is never changed.
- **FALLBACK**: if the AI fails, is too slow (about 2 s) or writes a number that isn't in
  the ball, we use a template filled from the ball data, e.g. "FOUR! Virat Kohli hits Pat Cummins
  for four." `source` remembers which one was used.

### Big ideas in simple words
- **The score is never stored.** It is added up from the balls every time. One source
  of truth, so it can't go out of sync.
- **Legal balls only for overs.** A wide or no-ball gives runs but doesn't move the
  over: 10.3 → wide → still 10.3. `Ball.isLegal()` decides this.
- **seq = last seq + 1.** `BallService.addBall()` first locks the match row
  (`SELECT ... FOR UPDATE`), so two balls saved at the same moment wait in a line and
  can't get the same number. The UNIQUE rule is the safety net.
- **seq never resets.** When the demo starts game 2, `game_no` goes up but `seq` keeps
  going (…120, 121…). The scoreboard only counts the current game.
- **Why the match id is text:** the judges' tests call `/api/matches/demo/...`.
- **Why `match_id` is a plain column, not `@ManyToOne`:** loading 500 balls never
  loads the match again and again. Simple and fast.

### Flow: GET /api/matches/demo/balls?since=40
```mermaid
flowchart LR
  A[Fan] -->|GET balls?since=40| B[MatchController.balls]
  B --> C[BallService.ballsSince]
  C -->|404 if no match| D[MatchService.findMatch]
  C --> E[BallRepository: seq > 40 ORDER BY seq]
  E --> F[(balls table)]
  C -->|toBallDto for each ball| B -->|"{ balls: [41, 42, ...] }"| A
```

### Example
```
GET /api/matches/demo/balls?since=1
{ "balls": [ { "type": "ball", "seq": 2, "matchId": "demo", "gameNo": 1,
               "innings": 1, "over": 1, "runs": 4, "extra": null, "wicket": false,
               "batter": "Rohit Sharma", "bowler": "Pat Cummins", "createdAt": "..." } ] }
```
`GET /api/matches` gives `{ "matches": [ { "id": "demo", ..., "lastSeq": 3,
"score": { "runs": 5, "wickets": 1, "overs": "0.2", "runRate": 15.0, ... } } ] }`

### Folder rule
`service/` holds only `@Service` classes. Plain helper classes with no Spring annotation
(ScoreCalculator, GameState, Squads, AvatarOptions) live in `util/`. Small `@Component`
beans (the simulator timer and switch) live in `component/`.

### How a database row becomes JSON
DTOs are plain records (just the shape). The service copies the fields with a small
method: `AuthService.toUserDto()`, `BallService.toBallDto()`, `MatchService.toDto()`.
Lists use a normal `for` loop: make an empty list, add one DTO per row.

### Key code to read
- `util/ScoreCalculator.java`: `score()` (the M2 rules)
- `service/BallService.java`: `addBall()` and `ballsSince()`
- `repository/BallRepository.java`: method names that become SQL

### Common mistakes
- Counting a wide as a ball → overs and run rate go wrong.
- Resetting seq for a new game → reconnecting fans miss balls. Use `game_no` instead.
- Editing V1 or V2 after they ran → Flyway error. Always add a new V3 file.

## Feature 5: Ball simulator ✅

### What it does
Plays the `demo` match forever: one random but realistic ball every 2.5 seconds
(contract: at least one every 3 s). 5 overs per innings, 2 innings, then a new game
starts by itself. The admin can control it with `POST /api/matches/:id/simulate`.

### The loop
```mermaid
flowchart LR
  A[SimulatorScheduler.tick every 2.5 s] -->|switch on?| B[BallSimulator.playNextBall]
  B -->|lock match row| C[(matches)]
  B -->|balls of this game| D[GameState.next]
  D -->|innings, over, batter| E[randomBall]
  D -->|game over| F[match.startNextGame: game_no + 1]
  F --> E
  E --> G[BallService.addBall: seq = last + 1]
  G --> H[(balls)]
```

### Big ideas in simple words
- **`@Scheduled(fixedDelay)`**: Spring runs `tick()` again 2.5 s after the last one
  finished. `@EnableScheduling` in `SchedulingConfig` turns this on.
- **State comes from the database, not memory.** `GameState.next()` looks at the saved
  balls of this game: how many legal balls, wickets, who is on strike. So after an app
  restart it carries on from the right over and batter.
- **Innings ends** at 5 overs (30 legal balls), 10 wickets, or when innings 2 passes
  innings 1's score. After innings 2 → new game: `game_no + 1`, **seq keeps going**.
- **Who is on strike**: 1 or 3 runs → batters swap ends. End of over → swap. Wicket →
  next batter in the order comes in.
- **Random but realistic**: out of 100 → dot 34, single 30, two 10, three 2, four 10,
  six 4, wicket 5, wide 3, no-ball 2.
- **One transaction + row lock** for the whole ball, so the scheduler and an admin
  "step" at the same moment can't both make ball 41.
- **Teams**: the demo is India vs Australia with real squad names (`Squads.java`), but every
  ball is random: it is a simulated match. Migration V4 renamed the demo teams.
- **Never crash the timer**: `tick()` catches errors and logs them; the next tick tries again.
- **Tests turn it off** (`app.simulator.enabled=false`) so each test controls its own balls.

### Admin API: POST /api/matches/:id/simulate (ADMIN only)
| Body | What happens |
|---|---|
| none or `{"action":"step"}` | Plays one ball now, returns it |
| `{"action":"stop"}` | Automatic balls stop |
| `{"action":"start"}` | Automatic balls start again |
| `{"action":"reset"}` | Next ball starts a new game (score 0). Old balls are kept |
| anything else | 400 |
No token → 401. Fan token → 403 (`@PreAuthorize("hasRole('ADMIN')")`).

### Settings (application.properties)
`app.simulator.enabled=true`, `app.simulator.interval-ms=2500`, `app.simulator.initial-delay-ms=3000`

### Common mistakes
- Calling a `@Transactional` method from inside the same class → Spring skips the
  transaction. That's why the timer (`SimulatorScheduler`) and the ball maker
  (`BallSimulator`) are separate classes.
- Deleting old balls on reset → replay breaks for fans with an old `since`.

## Feature 6: WebSocket live feed + replay ✅

### What it does
`ws://host/ws?matchId=demo&since=40`: the fan first gets every missed ball (41, 42…) in
order, then every new ball live, within 1 second (rule M3). No token: watching is public.
No `since` = live balls only.

### The flow
```mermaid
sequenceDiagram
  participant Fan
  participant Handler as MatchSocketHandler
  participant Hub as MatchSocketHub
  participant DB as balls table
  Fan->>Handler: connect /ws?matchId=demo&since=40
  Handler->>Hub: join (live balls now wait in the fan's queue)
  Handler->>DB: balls with seq > 40
  Handler->>Fan: 41, 42, 43 (missed)
  Handler->>Fan: balls that waited in the queue
  Note over Fan,Hub: now live
  Hub->>Fan: 44 (as soon as it is saved)
```

### How a new ball reaches every fan
`BallService.addBall()` saves the ball and publishes `BallSavedEvent` →
`MatchSocketHub.onBallSaved()` runs **after the transaction commits** (`@TransactionalEventListener`)
→ makes the JSON **once** → hands each fan to one of **8 sender threads**, so many fans get the
ball at the same time (not one by one). After the last send it logs
`Ball 2755 sent to 50 fans in 30 ms`.

### Big ideas in simple words
- **Join first, then catch up.** If we read the database first and joined later, a ball
  saved in between would be lost. So the fan joins first; live balls wait in a queue.
- **No duplicates, always in order.** `FanConnection` remembers the last seq it sent and
  only sends a bigger one.
- **After commit.** A fan never gets a ball that isn't in the database yet, so a reconnect
  with `since` always finds it.
- **Slow fans are dropped, not waited for.** `ConcurrentWebSocketSessionDecorator`: a fan
  that can't take messages for 5 s (or has 512 KB waiting) is closed. They reconnect with
  `since` and lose nothing. One slow phone never slows the others.
- **Serialize once.** 1,000 fans = 1 JSON string, not 1,000.
- **Send in parallel, keep order.** 8 single-thread senders. A fan always uses the same
  sender (`senderFor(fan)`), and each sender works in order, so ball 41 always reaches a fan
  before 42. (If 42 went first, `sendIfNew` would drop 41 and the fan would miss it.)
- **Load test.** `node loadtest/ws-load-test.mjs <backend> 50 30` opens 50 fans and checks
  missing, duplicate, out-of-order balls and the first-fan-to-last-fan spread (must be < 1 s).
- **Thread-safe.** Fans join on web threads, balls arrive on the simulator thread:
  `ConcurrentHashMap` + `synchronized` methods in `FanConnection`.

### Try it yourself
In the browser console (F12):
```js
const ws = new WebSocket("ws://localhost:8080/ws?matchId=demo&since=0");
ws.onmessage = e => console.log(JSON.parse(e.data));
```
Close it, note the last seq, open again with `since=<that seq>`: you get only what you missed.

### Common mistakes
- Sending from two threads to one raw `WebSocketSession` → errors. Always use the decorator.
- Sending inside the transaction → a fan may get a ball, reconnect, and not find it.

## Next features (filled in as we build)
5. Predictions + leaderboard
6. Chat + moderation
7. AI commentary + ask
