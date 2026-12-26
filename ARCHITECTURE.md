# Krikbuzz Live — Architecture

This page shows how the parts fit together. Short words, small diagrams.

## 1. The big picture

```mermaid
flowchart LR
    Fan["Fan's browser<br/>React + Vite"]
    subgraph Render
        FE["Static site<br/>krikbuzz-sfmq"]
        BE["Spring Boot app<br/>krikbuzz-api"]
        DB[("PostgreSQL")]
    end
    Groq["Groq AI<br/>moderation + Ask"]
    Gemini["Gemini AI<br/>commentary"]

    Fan -- "loads the page" --> FE
    Fan -- "REST /api/..." --> BE
    Fan <-- "WebSocket /ws" --> BE
    BE --> DB
    BE --> Groq
    BE --> Gemini
```

- The **frontend** is a plain static site. It talks to the backend with REST calls and one WebSocket.
- The **backend** does everything else: auth, the simulator, the score, predictions, chat, AI.
- **PostgreSQL** keeps every ball, guess, chat message and commentary line.
- Two **AI providers**, so a busy one can't stop the other (more in section 5).

## 2. Inside the backend

```mermaid
flowchart TB
    C["controller<br/>thin: read request, call service"]
    S["service<br/>all the rules"]
    R["repository<br/>JPA queries"]
    U["util<br/>pure logic: score, prediction rules,<br/>match facts, number guard"]
    H["component<br/>simulator scheduler, WebSocket hub,<br/>commentary writer, rate limiters, AI client"]
    Sec["security<br/>JWT filter, roles"]
    DB[("PostgreSQL")]

    Sec --> C --> S --> R --> DB
    S --> U
    S --> H
```

| Package | What lives there |
|---|---|
| `controller` | REST endpoints. No logic, they only call a service |
| `service` | Rules: `BallService`, `PredictionService`, `ChatService`, `CommentaryService`, `AskService`, `BallSimulator` |
| `repository` | Spring Data JPA interfaces |
| `entity` / `dto` | Database rows / JSON shapes. Entities never leave the backend |
| `util` | Pure logic with unit tests: `ScoreCalculator`, `PredictionRules`, `MatchFacts`, `NumberGuard`, `CommentaryTemplates` |
| `component` | `SimulatorScheduler`, `MatchSocketHub`, `CommentaryWriter`, `AiClient`, `AiBudget`, rate limiters |
| `security` / `config` | JWT filter, `SecurityConfig`, `AiConfig`, WebSocket config |
| `db/migration` | Flyway SQL files V1 to V6. Hibernate only checks them (`ddl-auto=validate`) |

## 3. One ball, from the simulator to every fan

```mermaid
sequenceDiagram
    participant Sch as SimulatorScheduler<br/>(every 2.5 s)
    participant Sim as BallSimulator
    participant BS as BallService
    participant DB as PostgreSQL
    participant Hub as MatchSocketHub
    participant Fans as All fans
    participant CW as CommentaryWriter
    participant AI as Gemini

    Sch->>Sim: playNextBall("demo")
    Sim->>DB: lock match row
    Sim->>BS: addBall (next seq)
    BS->>DB: save ball + score finished overs
    Note over BS,DB: one transaction
    DB-->>Hub: after commit: BallSavedEvent
    Hub->>Fans: {"type":"ball","seq":57,...}
    DB-->>CW: after commit: same event
    CW->>AI: one line for this ball (own thread)
    AI-->>CW: "Rohit smashes Starc for four!"
    CW->>DB: save commentary
    CW-->>Hub: CommentaryReadyEvent
    Hub->>Fans: {"type":"commentary","seq":57,...}
```

Key ideas:

- **The match row is locked** while a ball is made, so two calls can never give out the same `seq`. The database also has a unique rule on `(match_id, seq)`.
- **Fans hear about a ball only after it is committed.** If saving fails, nothing is sent.
- **Commentary never delays the ball.** The ball goes out first; the line comes a moment later as its own message.
- **8 sender threads.** Each fan always uses the same thread, so their messages stay in order, and one slow fan can't hold up the rest. A fan stuck for 5 s is dropped and will reconnect.

## 4. A fan reconnects and gets every missed ball

```mermaid
sequenceDiagram
    participant App as Fan's app (last seq = 40)
    participant H as MatchSocketHandler
    participant F as FanConnection
    participant DB as PostgreSQL

    App->>H: /ws?matchId=demo&since=40
    H->>F: join hub, catchingUp = true
    H->>DB: balls after 40
    DB-->>H: 41, 42, 43
    H->>App: 41, 42, 43 (in order)
    Note over F: ball 44 arrives live during replay → waits in a list
    H->>F: finishCatchUp
    F->>App: 44, then live balls
```

- `sendIfNew` only sends a ball if its `seq` is bigger than the last one this fan got. No ball twice, none skipped.
- The frontend reconnects by itself (1 s, 2 s, 4 s … up to 10 s) with its last `seq`.

## 5. AI: how it never invents a number

```mermaid
flowchart LR
    D[("Our data")] --> F["Facts text<br/>(only what we stored)"]
    F --> AI["AI<br/>rules in system message,<br/>question in user message"]
    AI --> G{"NumberGuard:<br/>every number<br/>in the facts?"}
    G -- yes --> OK["Show it"]
    G -- no --> FB["Throw it away:<br/>template line /<br/>'Sorry, I can only answer…'"]
    AI -. "null (down, slow, 429)" .-> FB
```

| | Commentary | Ask the match | Chat moderation |
|---|---|---|---|
| Provider | Gemini Flash Lite | Groq (list of models) | Groq (list of models) |
| Gets | this ball only | the current game's facts + last result | the message only |
| Temperature | 0.9 (varied words) | 0 (same answer every time) | 0 |
| Guard | NumberGuard | NumberGuard + fixed refusal text | bad-word list first |
| If AI fails | template line | keyword answers from the same facts | bad-word list only |
| Limits | 12/min, 450/day, only when fans watch; skipped if 2 balls behind | 10 per 30 s per IP | 5 per 10 s per fan |

- **Two providers:** commentary makes the most calls. When it shared Groq's free daily limit, moderation stopped too. Now they are separate.
- **Model list:** `AI_MODEL` can hold several Groq models. If one returns 429 (daily limit used), it rests for 15 minutes and the next one is tried at once.
- **Prompt injection:** our rules are in the system message and the fan's text is only the user message, so "ignore your rules" can't change them.

## 6. Predictions timing

```mermaid
flowchart LR
    A["Over 3 not started"] -->|"guess open"| B["First ball of over 3<br/>(even a wide)"]
    B -->|"locked"| C["6th legal ball"]
    C -->|"scored: 10 / 3 / 0"| D["LeaderboardChangedEvent<br/>→ every fan"]
```

- A guess and the first ball of its over both lock the match row, so they can't slip past each other.
- One guess per fan per over: checked in code, and by a unique rule in the database for the rare case of two requests at the same moment.
- If an innings ends early, the unfinished over is scored with the balls it had; overs never bowled give 0.
- During innings 2, fans can also guess **over 1 of the next game**, because a game can end early and the next one starts 2.5 s later. The simulator never pauses (the contract needs a ball at least every 3 s).

## 7. Data model

```mermaid
erDiagram
    users ||--o{ predictions : makes
    users ||--o{ chat_messages : writes
    matches ||--o{ balls : has
    matches ||--o{ predictions : for
    matches ||--o{ chat_messages : in
    balls ||--o| commentary : "one line"

    users {
        bigint id PK
        string email UK
        string password_hash
        string name
        string role "FAN or ADMIN"
    }
    matches {
        string id PK
        string team_a
        string team_b
        int overs_per_innings
        int current_game_no
    }
    balls {
        bigint id PK
        string match_id FK
        bigint seq "unique per match"
        int game_no
        int innings
        int over_no
        int runs
        string extra_type "WD, NB or null"
        boolean is_wicket
    }
    commentary {
        bigint id PK
        bigint ball_id "UNIQUE"
        string text
        string source "AI or FALLBACK"
    }
    predictions {
        bigint id PK
        bigint user_id
        string match_id
        int game_no
        int innings
        int over_no
        string bucket
        int points "null until scored"
    }
    chat_messages {
        bigint id PK
        string match_id
        bigint user_id
        string message
    }
```

- **No score column.** The score is always worked out from the balls, so it can never disagree with them.
- **`game_no`:** the demo match loops forever. Each loop is a new game, but `seq` keeps going up and never restarts.

## 8. Deployment

| Part | Where | Notes |
|---|---|---|
| Backend | Render web service, Docker | `Dockerfile` builds with Maven, runs on a small Java 17 image. `SPRING_PROFILES_ACTIVE=prod` |
| Frontend | Render static site | built with `VITE_API_URL` = the backend address |
| Database | Render PostgreSQL | Flyway runs the migrations on start |
| Keep awake | UptimeRobot | pings every 5 min, so the free plan doesn't sleep and the simulator keeps playing |
| Secrets | Render environment variables | names listed in `Krikbuzz-backend/.env.example` |

## 9. What breaks first at 100,000 fans

Honest answer: today it is **one server** that keeps the list of connected fans in memory.

1. **One server's sockets and send threads** run out first. Fix: several backend servers behind a load balancer, with **Redis pub/sub** so a ball saved on one server reaches fans on every server.
2. **Rate limiters and the AI budget** are in memory too, so with many servers they must move to Redis.
3. **Database reads** on page load (`balls?since`, leaderboard) grow next. Fix: read replicas and a short cache for the leaderboard.

The AI cost does not grow with fans: commentary is made **once per ball**, not once per fan.

## 10. Key decisions

| Decision | Why |
|---|---|
| Native WebSocket, not STOMP | The judges' tests connect with a plain WebSocket |
| Send after commit (`@TransactionalEventListener`) | Fans never see a ball that was rolled back |
| Commentary on its own thread | The live feed must never wait for the AI |
| Database unique rules + code checks | Code gives a clear error; the database catches the rare race |
| Score worked out from balls | One source of truth |
| Two AI providers + model list | One busy provider or used-up model can't stop the others |
| No pause between games | Contract: at least one ball every 3 s |
