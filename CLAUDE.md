# CLAUDE.md — Project Rules

## About this project
- Krikbuzz Live: a real-time cricket match centre with AI, for India AI Open Round 2
  (AccioJob, Full Stack Developer, Build level).
- Deadline: Sun 27 Dec, 11:59 PM IST. Solo.
- Marking: 50% project (tested on my LIVE link, step-wise; mandatory items count only
  if they work live) + 50% a 20-minute AI walkthrough of my code.
- Rule from the organisers: "You must understand every line you ship."
  I am a Java/Spring Boot developer learning while building, so teaching me is as
  important as writing the code.

## Tech stack (do not change without asking me)
- Backend: Java 17 (pom.xml java.version=17), Spring Boot 3.5.x, Spring Security (JWT Bearer), Spring Data JPA
- Database: PostgreSQL
- Realtime: NATIVE WebSockets (Spring TextWebSocketHandler). NOT STOMP: the judges'
  tests connect with a plain WebSocket to /ws?matchId=<id>&since=<seq>.
- Redis pub/sub only for G1 (2 instances), later.
- AI: Spring AI with Gemini / Groq / OpenRouter
- Frontend: React (mobile-first), simple
- Tests: JUnit 5, Mockito, Spring Boot Test

## REQUIRED CONTRACT (judges' tests use this exactly; never change paths or shapes)
- GET  /api/health → { "status": "ok" }
- POST /api/auth/signup {email,password,name} → { "token": "...", "user": {...} }
- POST /api/auth/login  {email,password}      → { "token": "...", "user": {...} }
- Auth is "Authorization: Bearer <token>"
- GET  /api/matches
- GET  /api/matches/:id/balls?since=<seq> → { "balls": [...] } every ball AFTER seq
- WebSocket /ws?matchId=<id>&since=<seq>: first send every missed ball after `since`
  in order, then live balls. Every ball message is JSON with "type": "ball" and an
  increasing integer "seq". Must work WITHOUT a token (watching is public).
- POST /api/matches/:id/predictions {innings, over, bucket}, bucket is "0-5", "6-10" or "11+"
- GET  /api/matches/:id/leaderboard
- POST /api/matches/:id/chat {text}  (429 when rate limited, 422 when AI blocks it)
- POST /api/matches/:id/ask {question} → { "answer": "..." }
- POST /api/matches/:id/simulate  → ADMIN only
- Match ids are strings. The always-live demo match has id "demo".

## Config, profiles and secrets
- Profiles: `dev` (default, my laptop) and `prod` (live link).
  - application.properties: common settings, `spring.profiles.default=dev`
  - application-dev.properties: loads `.env.dev`, DEBUG logs, full error details
  - application-prod.properties: loads `.env.prod` if present, INFO logs, never
    shows stack traces or messages to users
- On the server, set `SPRING_PROFILES_ACTIVE=prod` and all secrets as real
  environment variables in Railway/Render.
- Env variable names (use these exact names in properties files, e.g. `${DB_URL}`):
  PORT, FRONTEND_URL, DB_URL, DB_USERNAME, DB_PASSWORD, JWT_SECRET,
  JWT_EXPIRATION_MS, ADMIN_EMAIL, ADMIN_PASSWORD, AI_API_KEY, AI_MODEL
- If a new secret is needed, add its NAME to .env.dev.example and .env.prod.example
  and tell me to add the real value to my .env files. Never put real secrets in code,
  properties files or commits, and never read or print my .env files.
- Tests must not need real secrets (use test properties / mocks).

## Mandatory requirements
- M1 Auth and roles: signup/login; roles FAN and ADMIN enforced on the server.
- M2 Live feed: every delivery stored with a sequence number; scoreboard with runs,
  wickets, overs (LEGAL balls only: wides and no-balls do not count) and run rate,
  correct to the ball.
- M3 Realtime: fan-out to every fan of a match within 1 second; a reconnecting client
  sends its last seq and gets every missed ball, in order, before live ones.
- M4 Predictions: before each over fans predict the runs bucket for the next over.
  Locked when the over starts, one prediction per fan per over, scored after the over
  (10 points for the right bucket, 3 for the adjacent bucket), live leaderboard.
- M5 Fan chat: realtime per match, rate limit 5 messages per 10 seconds, AI
  moderation that blocks abuse with HTTP 422.
- M6 AI: (a) one line of AI commentary for every ball, from the ball data only, and it
  must NEVER block or delay the live feed (run it async, send it as a separate
  message); (b) "Ask the match" answers from stored data only, never invents a
  number, and refuses what the data can't answer.
- M7 Product quality: responsive mobile UI, loading/empty/error states, keyboard and
  screen-reader basics.
- Ball simulator: drives match "demo" forever, at least one ball every 3 seconds,
  looping. When it loops to a new innings/match, seq must KEEP INCREASING (never reset).

## Good to have / Bonus (only after all mandatory items work live)
- G1 WebSocket hub on 2 instances with Redis pub/sub
- G2 AI innings summary with 3 highlights when an innings ends
- Bonus: wicket push notifications, offline PWA scorecard, voice "Ask the match"

## Scoring
| Area | Points |
|---|---|
| Auth and roles | 10 |
| Live feed and data model | 12 |
| Realtime (50 clients on the live link, every ball within 1 s, reconnect replay) | 20 |
| Predictions and leaderboard | 15 |
| Fan chat | 10 |
| AI features | 18 |
| Engineering (contract tests, unit tests, docs, commits, UX) | 15 |
| Bonus | +30 |

The walkthrough will ask:
1. How does a reconnecting fan get the balls they missed?
2. How do you stop the AI from inventing stats?
3. What breaks first at 100,000 fans?

## How we work on every feature
1. BEFORE coding: explain the plan in 5-6 simple lines (what you will build, which
   files you will create/change, any new concept I need to know). Wait for my OK.
2. Build ONE feature at a time.
3. Write unit tests for it, plus contract tests for any contract endpoint.
4. Run the tests and fix failures before saying it is done.
5. After finishing:
   a. Update LEARNING.md.
   b. Update WALKTHROUGH.md.
   b2. Update API_FLOW.md for every API added or changed.
   c. Suggest one clear git commit message.
   d. Stop and wait for me.

## LEARNING.md rules (my study guide)
- Very simple English, short sentences; explain any technical word the first time.
- Keep a FOLDER TREE at the top with a one-line purpose for every folder and important
  file. Update it whenever files change.
- For each feature: what it does (2-3 lines), files created/changed and why, the
  step-by-step flow (request → controller → service → repository/DB → response; for
  realtime: simulator → service → hub → clients), a real example request/response or
  message, the 2-3 key methods to read, and common mistakes.

## WALKTHROUGH.md rules (my interview prep)
- Same simple, human style as DESIGN.md. Each answer: 'the idea in one line', a
  small Mermaid diagram, then 'Say it like this' in spoken English.
- Likely questions per feature with short, spoken-style answers.
- Always keep full answers for the 3 walkthrough questions, updated as design changes.
- Include "why X over Y" answers (native WebSocket vs STOMP, DB constraint vs code
  check, async commentary vs inline).

## API_FLOW.md rules (my API map)
- For EVERY API (and the WebSocket) add or update an entry after it is built:
  - what it does in one line
  - a Mermaid flowchart from the React page to the database and back
    (for realtime: simulator → service → hub → fans)
  - a table: layer | file | function | what it does (one short line each)
- Keep the quick index table at the top up to date (planned → done).
- Simple English, short lines.

## DESIGN.md
- Write it in very simple, human English, short sentences, readable in one flow.
  Explain any technical idea with a small example. No heavy jargon.
- Features, data model, API list, WebSocket message types, AI guardrail design,
  deployment. Update when a decision changes.

## Code rules
- Standard Spring Boot structure: controller / service / repository / entity / dto /
  config / security / websocket / simulator / ai / exception.
- Thin controllers, logic in services, DTOs (never return entities).
- Roles checked on the server (@PreAuthorize).
- DB constraints for correctness: unique (match_id, seq) for balls; unique
  (user_id, match_id, innings, over) for predictions.
- AI only sees data we pass from our database. Never let it guess stats.
- No hardcoded secrets: env variables, .env not in git.
- Comments only where logic is not obvious.
- Database tables are created ONLY by Flyway SQL files in
  src/main/resources/db/migration (V1__..., V2__...). Never edit a migration that
  already ran; add a new numbered file. Hibernate uses ddl-auto=validate.
- Tests use the "test" profile (@ActiveProfiles("test")) with in-memory H2 in
  PostgreSQL mode, so they never need my real DB or secrets. Keep SQL compatible
  with both PostgreSQL and H2.
- Contract endpoints must stay public where the contract needs it (health, signup,
  login, GET matches/balls, ask, /ws). Check SecurityConfig when adding APIs.
- Admin-only APIs use @PreAuthorize("hasRole('ADMIN')").

## Order of features
1. Skeleton + /api/health + folder tree explanation
2. Auth (signup/login, JWT, FAN/ADMIN)
3. Matches + ball model + scoreboard calculation (legal balls, run rate)
4. Ball simulator for "demo" + GET balls?since
5. WebSocket hub with since-replay → DEPLOY and test 50 clients
6. Predictions per over + locking + scoring + leaderboard
7. Chat + rate limit + AI moderation (422)
8. Async AI commentary + "Ask the match" with guardrails
9. Frontend polish (M7), tests, README
10. G1 / G2 / bonus if time remains
