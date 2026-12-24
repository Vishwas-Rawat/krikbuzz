# Krikbuzz Live — API Flow Map

> For every API: how a request travels from the frontend to the database and back,
> which files it passes through, and which function runs in each file.
> Updated after every feature. Flowcharts use Mermaid (they render in GitHub and IntelliJ).

## How to read each entry
- **What it does**: one line.
- **Flowchart**: the path of the request.
- **Files and functions**: the file, the function, and what it does, in one line each.

## Quick index
| API | Feature | Status |
|---|---|---|
| GET /api/health | Health check | done ✅ |
| POST /api/auth/signup | Auth | done ✅ |
| POST /api/auth/login | Auth | done ✅ |
| GET /api/auth/me | Auth (helper) | done ✅ |
| GET /api/matches | Matches | done ✅ |
| GET /api/matches/:id | Matches (helper) | done ✅ |
| GET /api/matches/:id/balls?since= | Live feed | done ✅ |
| WebSocket /ws?matchId=&since= | Realtime | done ✅ |
| POST /api/matches/:id/predictions | Predictions | planned |
| GET /api/matches/:id/leaderboard | Predictions | planned |
| POST /api/matches/:id/chat | Chat | planned |
| POST /api/matches/:id/ask | AI | planned |
| POST /api/matches/:id/simulate | Simulator | done ✅ |

---

## The common path (almost every API follows this)

```mermaid
flowchart LR
    A[React page] -->|fetch with token| B[JwtAuthFilter]
    B -->|checks token and role| C[Controller]
    C -->|calls| D[Service]
    D -->|calls| E[Repository]
    E -->|SQL| F[(PostgreSQL)]
    F --> E --> D --> C
    C -->|JSON response| A
```

- **React page**: the screen; calls the API using a helper in `src/api/`.
  Frontend path: page (`pages/`) → `api/auth.js` → `api/client.js` (adds the token,
  reads errors) → `fetch` → Vite proxy (dev only, 5173 → 8080) → backend.
- **JwtAuthFilter**: reads the token, finds who the user is.
- **Controller**: receives the request, checks the input, calls the service. No logic here.
- **Service**: the real logic (rules, calculations).
- **Repository**: talks to the database.

---

## GET /api/health — done ✅
**What it does**: tells the judges the server is alive → `{ "status": "ok" }`.

```mermaid
flowchart LR
    A[Judges' test / browser] -->|GET /api/health| B[HealthController]
    B -->|returns| C["{ status: ok }"]
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Controller | `controller/HealthController.java` | `health()` | Returns `{ "status": "ok" }` |
| Test | `controller/HealthControllerTest.java` | `healthReturnsStatusOk()` | Calls the API, checks 200 and status = ok |

No service or database: it only proves the app is running.

---

## POST /api/auth/signup — done ✅
**What it does**: creates a fan account and returns a token.

```mermaid
flowchart LR
    P[AuthPage.submit] -->|validateSignup ok| Q[authApi.signup]
    Q --> R[client.js api: fetch]
    R -->|POST email, password, name, nickname, avatar| B[JwtAuthFilter: no token, public]
    B --> C[AuthController.signup]
    C -->|@Valid ok| D[AuthService.signup]
    D -->|email taken?| E[UserRepository]
    D -->|BCrypt password| F[PasswordEncoder]
    D -->|save FAN| E
    E -->|INSERT| G[(users table)]
    D -->|make token| H[JwtService.createToken]
    H --> C -->|token + user| R
    R --> S[useAuth.signIn: save token in localStorage]
    S --> T[HomePage: Hi, name]
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Frontend | `src/pages/AuthPage.jsx` | `submit()` | Reads the form, checks it, calls the API, shows errors |
| Frontend | `src/utils/validate.js` | `validateSignup()` | Same rules as SignupRequest, checked in the browser first |
| Frontend | `src/api/auth.js` | `authApi.signup()` | Sends POST /api/auth/signup |
| Frontend | `src/api/client.js` | `api()` | fetch + JSON; turns error replies into `ApiError` |
| Frontend | `src/useAuth.js` | `signIn()` | Saves the token, stores the user, shows the home screen |
| Security | `security/JwtAuthFilter.java` | `doFilterInternal()` | No token here; signup is public |
| Controller | `controller/AuthController.java` | `signup()` | Checks input with @Valid, calls the service |
| DTO | `dto/SignupRequest.java` | (record) | Shape and rules of the input |
| Service | `service/AuthService.java` | `signup()` | Lowercase email, duplicate checks, BCrypt, role FAN, save |
| Service | `service/AvatarOptions.java` | `isValid()` | Avatar must be from the allowed list |
| Repository | `repository/UserRepository.java` | `existsByEmail()`, `existsByNicknameIgnoreCase()`, `save()` | Talks to `users` |
| Security | `security/JwtService.java` | `createToken()` | Makes the signed token |
| DTO | `dto/AuthResponse.java`, `dto/UserDto.java` | (records) | Shape of the reply |
| Service | `service/AuthService.java` | `toUserDto()` | Copies User → UserDto, leaves the password hash out |
| Errors | `exception/GlobalExceptionHandler.java` | handlers | 400 bad input, 409 already taken |

---

## POST /api/auth/login — done ✅
**What it does**: checks email and password, returns a token.

```mermaid
flowchart LR
    P[AuthPage.submit] -->|validateLogin ok| Q[authApi.login]
    Q --> R[client.js api: fetch]
    R -->|POST email, password| B[AuthController.login]
    B --> C[AuthService.login]
    C -->|findByEmail| D[UserRepository]
    D -->|SELECT| E[(users table)]
    C -->|BCrypt matches?| F[PasswordEncoder]
    F -->|no| X[401 Invalid email or password]
    X -->|ApiError| P2[AuthPage: red box at top]
    F -->|yes| G[JwtService.createToken]
    G --> B -->|token + user| R
    R --> S[useAuth.signIn: save token]
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Frontend | `src/pages/AuthPage.jsx` | `submit()`, `showServerError()` | Calls login; 401 shows the red box |
| Frontend | `src/api/auth.js` | `authApi.login()` | Sends POST /api/auth/login |
| Frontend | `src/useAuth.js` | `signIn()` | Saves the token in localStorage |
| Controller | `controller/AuthController.java` | `login()` | Checks input, calls the service |
| Service | `service/AuthService.java` | `login()` | Finds user, compares password, same 401 for both mistakes |
| Repository | `repository/UserRepository.java` | `findByEmail()` | Gets the user row |
| Security | `security/JwtService.java` | `createToken()` | Makes the token |

---

## GET /api/auth/me — done ✅ (helper, not in contract)
**What it does**: returns the logged-in user. Shows how a protected API works.
The frontend calls it **when the page loads**, to check the saved token is still good.

```mermaid
flowchart LR
    L[Page load: useAuth useEffect] -->|token in localStorage?| M[authApi.me]
    M --> A[client.js: adds Bearer token]
    A -->|Authorization: Bearer token| B[JwtAuthFilter]
    B -->|parseToken| C[JwtService]
    C -->|bad/expired| X[401]
    C -->|valid: id, email, role| D[AuthController.me]
    D --> E[AuthService.me]
    E -->|findById| F[UserRepository] --> G[(users table)]
    E --> D -->|user| A
    A --> N[status signedIn: HomePage]
    X -->|ApiError| O[clear token: login screen]
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Frontend | `src/useAuth.js` | `useEffect` on load | If a token is saved, calls /me; bad token → delete it |
| Frontend | `src/api/client.js` | `api()` | Adds `Authorization: Bearer <token>` |
| Security | `config/SecurityConfig.java` | `securityFilterChain()` | Says /me needs a token |
| Security | `security/JwtAuthFilter.java` | `doFilterInternal()` | Reads and checks the token |
| Security | `security/JwtService.java` | `parseToken()` | Checks signature and expiry |
| Controller | `controller/AuthController.java` | `me()` | Gets the user via @AuthenticationPrincipal |
| Service | `service/AuthService.java` | `me()` | Loads the user by id |

---

## GET /api/matches — done ✅
**What it does**: lists matches with their live score. Public, no token.
Reply: `{ "matches": [ { id, teamA, teamB, status, oversPerInnings, lastSeq, score } ] }`

```mermaid
flowchart LR
    A[React app] -->|GET /api/matches| B[JwtAuthFilter: public GET]
    B --> C[MatchController.list]
    C --> D[MatchService.listMatches]
    D -->|findAll| E[MatchRepository] --> F[(matches)]
    D -->|balls of current game| G[BallRepository] --> H[(balls)]
    D --> I[ScoreCalculator.score]
    I -->|runs, wickets, overs, run rate| D --> C -->|JSON| A
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Security | `config/SecurityConfig.java` | `securityFilterChain()` | GET /api/matches/** is public |
| Controller | `controller/MatchController.java` | `list()` | Wraps the list as `{ "matches": [...] }` |
| Service | `service/MatchService.java` | `listMatches()`, `toDto()` | Loads matches, their balls and last seq |
| Repository | `repository/BallRepository.java` | `findByMatchIdAndGameNoOrderBySeqAsc()`, `findTopByMatchIdOrderBySeqDesc()` | Balls of the current game; newest ball |
| Logic | `util/ScoreCalculator.java` | `score()` | Legal balls only for overs; run rate 2 decimals |
| DTO | `dto/MatchDto.java`, `dto/ScoreboardDto.java` | (records) | The JSON shape; `MatchService.toDto()` fills it |

`GET /api/matches/:id` is the same path for one match (`MatchController.get()` →
`MatchService.getMatch()`), and gives 404 `{"error":"Match not found"}` for a wrong id.

---

## GET /api/matches/:id/balls?since=&lt;seq&gt; — done ✅
**What it does**: every ball AFTER `since`, oldest first. Public. `since` missing = 0 (all balls).
Reply: `{ "balls": [ { "type": "ball", "seq": 41, ... } ] }`

```mermaid
flowchart LR
    A[Fan / judges' test] -->|GET balls?since=40| B[MatchController.balls]
    B --> C[BallService.ballsSince]
    C -->|match exists?| D[MatchService.findMatch]
    D -->|no| X[404 Match not found]
    C -->|seq > 40 ORDER BY seq| E[BallRepository] --> F[(balls)]
    C -->|toBallDto for each ball| B -->|"{ balls: [...] }"| A
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Controller | `controller/MatchController.java` | `balls()` | Reads `since` (default 0), wraps as `{ "balls": [...] }` |
| Service | `service/BallService.java` | `ballsSince()` | 404 check, negative since → 0 |
| Repository | `repository/BallRepository.java` | `findByMatchIdAndSeqGreaterThanOrderBySeqAsc()` | `WHERE match_id=? AND seq>? ORDER BY seq` (uses the unique index) |
| Service | `service/BallService.java` | `toBallDto()` | Ball → BallDto: adds `"type": "ball"`, extra as `"wd"`/`"nb"`/null |
| DTO | `dto/BallDto.java` | (record) | The JSON shape of one ball |

**How balls get in (used by the simulator next):** `BallService.addBall()` →
`MatchRepository.findByIdForUpdate()` (locks the match row) → last seq + 1 → save.

---

## POST /api/matches/:id/simulate — done ✅ (ADMIN only)
**What it does**: admin controls the simulator. Body optional: `{"action": "start" | "stop" | "reset" | "step"}`, no body = `step`.
Reply: `{ "action": "step", "running": true, "gameNo": 3, "ball": { "type": "ball", "seq": 215, ... } }`

```mermaid
flowchart LR
    A[Admin] -->|POST simulate + Bearer token| B[JwtAuthFilter]
    B -->|no token| X1[401]
    B --> C[MatchController.simulate]
    C -->|"@PreAuthorize ADMIN"| X2[403 for a fan]
    C --> D[SimulatorService.handle]
    D -->|step| E[BallSimulator.playNextBall]
    D -->|reset| F[BallSimulator.startNewGame]
    D -->|start / stop| G[SimulatorControl]
    E --> H[GameState.next] --> I[BallService.addBall] --> J[(balls)]
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Controller | `controller/MatchController.java` | `simulate()` | `@PreAuthorize("hasRole('ADMIN')")`, body optional |
| Service | `service/SimulatorService.java` | `handle()` | Picks the action; 404 bad match, 400 bad action |
| Logic | `service/BallSimulator.java` | `playNextBall()`, `startNewGame()` | Locks the match, makes a random ball, new game when over |
| Logic | `util/GameState.java` | `next()` | Innings, over and striker from the saved balls |
| Switch | `component/SimulatorControl.java` | `start()`, `stop()` | On/off for the timer |

**The automatic part (no API):** `component/SimulatorScheduler.tick()` runs every 2.5 s →
`BallSimulator.playNextBall("demo")`, same path as `step`.

---

## WebSocket /ws?matchId=&lt;id&gt;&since=&lt;seq&gt; — done ✅
**What it does**: missed balls first (seq > since, in order), then live balls. Public, no token.
Each message is one ball: `{ "type": "ball", "seq": 41, "matchId": "demo", ... }`.
Wrong matchId → closed (1008). since not a number → closed (1003). No since → live only.

```mermaid
flowchart LR
    A[Fan] -->|connect /ws?matchId=demo&since=40| B[WebSocketConfig: /ws]
    B --> C[MatchSocketHandler.afterConnectionEstablished]
    C -->|1 join| D[MatchSocketHub.join]
    C -->|2 missed| E[BallService.ballsSince] --> F[(balls)]
    C -->|3| G[FanConnection.finishCatchUp]
    H[BallService.addBall] -->|BallSavedEvent| I[MatchSocketHub.onBallSaved after commit]
    I -->|same JSON, 8 sender threads| J[FanConnection.sendLive] --> A
```

| Layer | File | Function | What it does |
|---|---|---|---|
| Config | `config/WebSocketConfig.java` | `registerWebSocketHandlers()` | Plain WebSocket at /ws, any origin |
| Security | `config/SecurityConfig.java` | `securityFilterChain()` | `/ws` is public |
| Handler | `component/MatchSocketHandler.java` | `afterConnectionEstablished()` | Checks query, joins hub, sends missed, goes live |
| Handler | `component/MatchSocketHandler.java` | `afterConnectionClosed()` | Removes the fan |
| Hub | `component/MatchSocketHub.java` | `onBallSaved()` | After commit: JSON once, send to every fan in parallel (8 sender threads, same thread per fan), log the time |
| Fan | `component/FanConnection.java` | `sendMissed()`, `sendLive()`, `finishCatchUp()` | Queue during catch-up; only seq > last sent |
| Service | `service/BallService.java` | `addBall()` | Saves the ball, publishes `BallSavedEvent` |
