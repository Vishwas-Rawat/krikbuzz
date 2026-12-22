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
| GET /api/matches | Matches | planned |
| GET /api/matches/:id/balls?since= | Live feed | planned |
| WebSocket /ws?matchId=&since= | Realtime | planned |
| POST /api/matches/:id/predictions | Predictions | planned |
| GET /api/matches/:id/leaderboard | Predictions | planned |
| POST /api/matches/:id/chat | Chat | planned |
| POST /api/matches/:id/ask | AI | planned |
| POST /api/matches/:id/simulate | Simulator | planned |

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
| DTO | `dto/AuthResponse.java`, `dto/UserDto.java` | `UserDto.from()` | Reply without the password hash |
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
