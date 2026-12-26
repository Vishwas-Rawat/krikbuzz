# Krikbuzz Live

A live cricket match centre with AI, built for **India AI Open Round 2** (AccioJob, Full Stack Developer, Build level).

Fans watch a simulated India vs Australia match ball by ball, read AI commentary, guess the runs of the next over, chat with other fans, and ask questions about the match.

- **Live app:** https://krikbuzz-sfmq.onrender.com
- **Backend API:** https://krikbuzz-api-ce0k.onrender.com (health: `/api/health`)

> The backend is on Render's free plan. If it was asleep, the first page load can take up to a minute.

## What I built (3 lines)

1. A Spring Boot + PostgreSQL backend that plays a match called `demo` forever (one ball every 2.5 s), stores every ball with an increasing `seq`, and sends it to every fan over a native WebSocket, with replay of missed balls on reconnect.
2. Predictions for every over (locked when the over starts, scored 10 / 3 / 0, live leaderboard) and a fan chat with a rate limit and AI moderation.
3. AI commentary for every ball (on the side, never slowing the feed) and "Ask the match", which answers only from stored data; a number guard throws away any AI text with a number that isn't in our data.

## Features

| Feature | What it does |
|---|---|
| Auth and roles | Sign up / log in, JWT Bearer token, roles FAN and ADMIN checked on the server |
| Live feed | Every delivery stored with `seq`; scoreboard counts only legal balls (wides and no-balls don't count as one of the 6) |
| Realtime | Native WebSocket `/ws?matchId=demo&since=<seq>`: missed balls first, in order, then live. 8 sender threads, slow fans can't hold up others |
| Predictions | Guess `0-5`, `6-10` or `11+` for the next over. One guess per fan per over (checked in code and by a database rule). During innings 2 fans can also guess over 1 of the next game |
| Fan chat | Realtime, 5 messages per 10 s per fan (429), bad-word list + AI moderation (422) |
| AI commentary | One line per ball from that ball's data only. Gemini Flash Lite; template line if the AI is slow, down, over budget, or nobody is watching |
| Ask the match | Answers from this match's data only (Groq, temperature 0), refuses everything else, 10 questions per 30 s per IP |
| Voice Ask (bonus) | Tap the mic and ask by voice; the answer is shown and read aloud. Uses the browser's own speech support (Chrome, Edge, Safari); the mic is hidden where it isn't supported |
| Offline scorecard / PWA (bonus) | Installable app (manifest + icons). A network-first service worker keeps the app's files for when there is no internet, and the last score is saved in the browser, so offline the page opens with that score and an "offline" note. It reloads by itself when the internet is back |
| UI | React, mobile first, works on laptop; loading, empty and error states; keyboard and screen-reader basics |

## Tech stack

- **Backend:** Java 17, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, Flyway, native WebSocket
- **Database:** PostgreSQL (H2 in tests)
- **AI:** Groq (moderation, Ask) and Gemini (commentary), both through their OpenAI-style API
- **Frontend:** React 18 + Vite, plain CSS
- **Deploy:** Render (backend in Docker, static frontend, PostgreSQL)

## Run it on your laptop

You need Java 17, Maven, Node 18+ and a PostgreSQL database.

**1. Backend**

```bash
cd Krikbuzz-backend
cp .env.example .env.dev      # then fill in your own values
mvn spring-boot:run           # starts on http://localhost:8080
```

The `dev` profile reads `.env.dev` from the `Krikbuzz-backend` folder. Flyway creates the tables on first start. Without AI keys the app still works: chat uses the bad-word list only and commentary uses template lines.

**2. Frontend**

```bash
cd Krikbuzz-frontend
npm install
npm run dev                   # opens http://localhost:5173
```

In dev, `/api` and `/ws` are sent to `localhost:8080` (see `vite.config.js`), so no frontend env file is needed.

## Tests

```bash
cd Krikbuzz-backend
mvn test
```

Tests use the `test` profile with in-memory H2, the simulator turned off and AI keys empty, so they never need a real database or real secrets. They cover the contract endpoints (auth, balls, WebSocket replay, predictions, chat, ask) and the rules (scoreboard, prediction scoring, rate limits, bad words, number guard).

**Load test** for realtime (50 fans for 30 seconds):

```bash
node loadtest/ws-load-test.mjs https://krikbuzz-api-ce0k.onrender.com 50 30
```

## API

The paths and shapes marked "contract" are fixed by the judges' tests.

| Method | Path | Who | Notes |
|---|---|---|---|
| GET | `/api/health` | public | contract, `{ "status": "ok" }` |
| POST | `/api/auth/signup` | public | contract, `{ token, user }` |
| POST | `/api/auth/login` | public | contract, `{ token, user }` |
| GET | `/api/matches` | public | contract |
| GET | `/api/matches/:id` | public | match with its current score |
| GET | `/api/matches/:id/balls?since=<seq>` | public | contract, every ball after `seq` |
| WS | `/ws?matchId=<id>&since=<seq>` | public | contract, messages `ball`, `commentary`, `chat`, `leaderboard` |
| POST | `/api/matches/:id/predictions` | fan | contract, `{ innings, over, bucket }` |
| GET | `/api/matches/:id/predictions/me` | fan | my last 20 guesses |
| GET | `/api/matches/:id/leaderboard` | public | contract |
| GET | `/api/matches/:id/leaderboard/me` | fan | my own rank and points, also below the top 20 |
| POST | `/api/matches/:id/chat` | fan | contract, 429 rate limit, 422 blocked |
| GET | `/api/matches/:id/chat` | public | last 50 messages |
| GET | `/api/matches/:id/commentary?since=<seq>` | public | commentary lines after `seq` |
| POST | `/api/matches/:id/ask` | public | contract, `{ answer }` |
| POST | `/api/matches/:id/simulate` | admin | contract, `start`, `stop`, `reset`, `step` |

## Architecture

See [ARCHITECTURE.md](ARCHITECTURE.md): how the parts fit together, with diagrams.

## Secrets

No secret is in the code or in git. `.env`, `.env.dev` and `.env.prod` are git-ignored; only `.env.example` is committed. On Render every secret is a real environment variable.
