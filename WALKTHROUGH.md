# Krikbuzz Live — Walkthrough Prep (simple version)

> Read the answer, look at the picture, then say it out loud in your own words.
> "(planned)" = designed, not built yet. Update after every feature.

---

## Question 1: "How does a fan get the balls they missed?" (done ✅)

**The idea in one line:** every ball has a number, and the phone asks for
"everything after my last number".

```mermaid
sequenceDiagram
    participant Phone as Fan's phone
    participant Server
    participant DB as Database
    Note over Phone: Saw ball 40, then internet dropped
    Phone->>Server: Reconnect: send me everything after 40
    Server->>DB: Get balls after 40
    DB-->>Server: Balls 41, 42, 43
    Server-->>Phone: 41, 42, 43 (in order)
    Server-->>Phone: Then new live balls: 44, 45...
```

**Say it like this:**
"Every ball gets a number that only goes up. The phone remembers the last number
it saw. When it reconnects, it says 'send me everything after 40'. The server sends
41, 42, 43 in order, then carries on live. So the fan never misses a ball and never
sees one twice."

**In my code (built):** `GET /api/matches/demo/balls?since=40` runs
`BallRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc()`, which is
`WHERE match_id = 'demo' AND seq > 40 ORDER BY seq`. The `UNIQUE (match_id, seq)` index
makes it fast. The WebSocket will use the same method for its first "catch-up" batch.

---

## Question 2: "How do you stop the AI from making up numbers?" (planned)

**The idea in one line:** my code does the maths, the AI only puts it into words,
and I check its answer.

```mermaid
flowchart LR
    A[Fan asks: Who is top scorer?] --> B[My code gets stats from the database]
    B --> C[AI gets ONLY these facts]
    C --> D{Are all numbers in the answer from my facts?}
    D -->|Yes| E[Show the answer]
    D -->|No| F[Show: Sorry, I don't have that data]
```

**Say it like this:**
"The AI never calculates anything. My code takes the real stats from the database
and gives only those to the AI, with the rule 'answer only from this'. Then I check
the answer. If it has a number that isn't in my facts, I don't show it. If the data
can't answer the question, it says it doesn't know."

---

## Question 3: "What breaks first at 100,000 fans?" (planned)

**The idea in one line:** first make one server smarter, and only then add more servers.

**What breaks first:** one server holding 100,000 live connections, and sending
every ball to all of them.

**Fix it in this order:**

```mermaid
flowchart TB
    A[Step 1: Make one server smarter] --> B[Step 2: Keep recent balls in memory]
    B --> C[Step 3: Cheaper chat checks]
    C --> D[Step 4: Still not enough? Add servers + Redis]
```

1. **Make one server smarter.** Build each ball's message only once, not 100,000
   times. If one fan's phone is slow, skip it so it doesn't hold up everyone else.
2. **Keep recent balls in memory.** When the internet comes back, thousands of fans
   reconnect at once. If all of them ask the database, it gets flooded. So recent
   balls are kept in memory and the database isn't needed for them.
3. **Cheaper chat checks.** Don't send every message to the AI. First check against a
   simple list of bad words, and send only doubtful messages to the AI.
4. **Add servers.** If it's still not enough, run more servers and use Redis to pass
   every ball to all of them.

```mermaid
flowchart TB
    S[Simulator: new ball] --> R[(Redis)]
    R --> A[Server 1]
    R --> B[Server 2]
    R --> C[Server 3]
    A --> F1[Fans 1 to 33k]
    B --> F2[Fans 33k to 66k]
    C --> F3[Fans 66k to 100k]
```

**Say it like this:**
"The first thing to break is one server holding all the live connections. Before
adding servers, I'd make one server smarter: build each ball's message once, and
skip slow phones so they don't slow down everyone. Second, when thousands of fans
reconnect together, they'd flood the database, so I keep recent balls in memory.
Third, I'd check chat with a simple bad-word list first and send only doubtful
messages to the AI. If that's still not enough, I'd run more servers and use Redis
so every server gets every ball."

---

## Other questions they may ask

### "Why does the score come before the commentary?"

```mermaid
flowchart LR
    S[New ball] --> H[Sent to all fans at once]
    S -.->|on the side| AI[AI writes a line, 2-3 sec]
    AI -.-> H2[Commentary sent later]
```

"The score must reach fans in under a second. The AI takes 2 to 3 seconds. So the
ball goes first, and the AI works on the side. If the AI fails, I use a simple
ready-made line."

### "How do you store passwords?"
**The idea in one line:** never the real password, only a one-way scrambled version.

```mermaid
flowchart LR
    P[secret123] -->|BCrypt| H["$2a$10$Xy... saved in DB"]
    L[Login: typed password] -->|BCrypt compare| H
```

"I never store the real password. BCrypt turns it into a one-way hash, and it adds a
random salt, so two people with the same password get different hashes. At login,
BCrypt checks the typed password against the hash. Even if the database leaks,
nobody can read the passwords."

### "How does login work? What is the token?"
**The idea in one line:** after login you get a signed ID card, and you show it with every request.

```mermaid
sequenceDiagram
    participant Phone
    participant Server
    Phone->>Server: Login (email + password)
    Server-->>Phone: Token (id, email, role, expiry + signature)
    Phone->>Server: Any request + "Bearer token"
    Server->>Server: Check signature and expiry
    Server-->>Phone: Answer (or 401 if bad token)
```

"After login, I give the user a JWT token. It holds their id, email, role and an
expiry time, and it's signed with a secret key only the server knows. The phone sends
it with every request. A filter checks the signature and expiry before any
controller runs. If someone changes the token, the signature breaks and they get 401.
The server doesn't keep sessions, so it's stateless and easy to scale."

### "How do you make sure only admins do admin things?"
"Roles are checked on the server, not just hidden in the UI. Signup always creates a
fan, so nobody can make themselves admin. The admin is created at startup from env
variables. Admin APIs have @PreAuthorize with the ADMIN role, so a fan gets 403 even
if they call the API directly."

### "What if two people sign up with the same email at the same moment?"
"My code checks first, but two requests can both pass that check at the same time.
So the database also has a unique rule on email. The second insert fails, and I turn
that into a clean 409 error."

### "Why same error for wrong email and wrong password?"
"So an attacker can't use the login form to find out which emails are registered."

### "Why Flyway and not let Hibernate create tables?"
"With Flyway, every table change is a numbered SQL file in git, so I can see the exact
database history and it's the same on my laptop and on the server. Hibernate only
validates that my Java classes match the tables."

### "Why two settings modes, dev and prod?"
"My laptop and the live server need different settings. On my laptop I want full
error details to fix bugs. On the live server I hide them from users for safety."

### "How do you keep passwords and keys safe?"
"They are never in the code. On my laptop they're in a private file that doesn't
go to GitHub. On the server they're in the hosting settings. User passwords are
stored scrambled, never as plain text."

### "Why Java 17?"
"It's stable and it's what I know best. To handle many more users later, Java 21
would be my next step."

**WebSocket part (built):** "On connect I first add the fan to the hub, so new balls
wait in their queue. Then I send the missed balls from the database, then the queue.
Each fan remembers the last seq sent and only sends bigger ones, so no gaps, no repeats."

### "How does a new ball reach 1,000 fans within a second?"
"When a ball is saved, BallService publishes an event. After the database commit, the hub
turns the ball into JSON once and gives it to 8 sender threads, so fans are sent to in
parallel, not one by one. Each fan always uses the same thread, so its balls stay in order.
A slow fan is dropped after 5 seconds instead of slowing everyone; they reconnect with since
and lose nothing. I tested it with a script that opens 50 fans and checks every ball arrives,
in order, and how long the last fan waits after the first. The server also logs how long
each fan-out took."

### "Why send only after the commit?"
"If I sent before commit and the fan reconnected, the ball might not be in the database
yet, so replay would miss it. After commit, the database and the live feed always agree."

### "Why don't you store the score in the matches table?"
"The balls are the truth. The score is just their total, so I calculate it from the balls.
If I stored it in two places, one day they would disagree. Overs count only legal balls:
a wide gives a run but doesn't move the over."

### "How do you make sure two balls never get the same number?"
"When I add a ball, I lock that match's row first (`SELECT ... FOR UPDATE`), read the last
seq and add 1. A second ball at the same moment has to wait. And the database has
`UNIQUE (match_id, seq)` as a safety net."

### "The demo match loops forever. Doesn't seq start again from 1?"
"No. Each loop gets a new `game_no`, but seq keeps going up. If seq restarted, a fan who
reconnects with 'since 120' would never get the new game's balls 1, 2, 3."

### "Where do you turn entities into DTOs?"
"DTOs are plain records. Each service has one small method that copies the fields,
like `toUserDto()` in AuthService. It's in one place, so the password hash is never
copied by mistake, and adding a field means changing one method."

### "Why is commentary a separate table?"
"The ball goes to fans first and the AI line comes later. With a separate table I never
update a ball row. `UNIQUE (ball_id)` means one line per ball, and `source` shows if the
AI wrote it or my template did, so I can see how often the AI failed."

### "How does your simulator work, and what if the server restarts?"
"A Spring `@Scheduled` job plays one ball every 2.5 seconds. It doesn't keep the game in
memory: each time, it reads this game's balls from the database and works out the innings,
over and who is on strike. So after a restart it simply carries on. When a game ends,
`game_no` goes up but seq keeps counting."

### "Why are the scheduler and the ball maker two classes?"
"`@Transactional` works through a Spring proxy. If a method calls another method in the same
class, the proxy is skipped and there's no transaction. So the timer calls a separate bean."

### "How is the simulate API protected?"
"`@PreAuthorize("hasRole('ADMIN')")`. No token gives 401, a fan's token gives 403, and the
role comes from the signed token, so a fan can't fake it."

### "Why is the match id a string?"
"The judges' tests call the match `demo` in the URL, so the id has to be text we choose."

### "How do you stop a fan from guessing twice?" (planned)
"The database itself has a rule: one guess per fan per over. Even if two requests
come at the same moment, the second one is rejected."

### Frontend: "How does your login screen talk to the backend?"
```mermaid
flowchart LR
    A[AuthPage form] --> B[validate.js] --> C[api/auth.js] --> D[api/client.js fetch]
    D --> E[Spring Boot /api/auth/login]
    E -->|token + user| F[useAuth: save token]
    F --> G[Home screen]
```
"The page checks the input first, then calls a small API helper. One `client.js` file
does every fetch: it adds the token and turns error replies into one error type. The
reply's token is saved, and the app switches to the home screen."

### "Where do you keep the token, and is that safe?"
"In the browser's localStorage, so a refresh keeps you logged in. The trade-off is that
a script running on the page could read it. For this project it's fine because we
don't load other people's scripts. A bigger app could use an httpOnly cookie, which
JavaScript can't read."

### "How does the page stay logged in after a refresh?"
"When the app loads, `useAuth` sees a saved token and calls `GET /api/auth/me`. If the
server says it's valid, we show the home screen. If it's expired or fake, we get 401,
delete the token and show the login screen."

### "Why check the form in the browser AND in the backend?"
"The browser check is for speed: the fan sees 'at least 6 characters' at once. The
backend check is the real protection, because anyone can skip the browser and call
the API directly with Postman."

### "How do you show errors to the user?"
"Each backend error has a place. 400 with field errors goes under that input. 401 is a
red box at the top. 409 'email taken' goes under the email box. If the server is down,
we say 'Cannot reach the server' instead of a blank screen."

### "How did you handle CORS?"
"In development, Vite's proxy forwards `/api` from port 5173 to 8080, so the browser
thinks it's the same site and there's no CORS. In production we'll serve both from one
domain or allow only `FRONTEND_URL` on the backend." (planned for deploy)

### "How is your UI accessible?"
"Every input has a real label, errors are linked to the input so screen readers read
them, the avatar picker works like radio buttons, buttons are at least 44 px tall, and
inputs are 16 px so iPhones don't zoom in."

### "A fan calls balls?since=0. Won't that send thousands of balls and load the server?"
"The contract says every ball after `since`, so we keep it exactly. Cutting it to the
current game could fail the judges' test. Instead we turned on gzip, which makes the
JSON about 10 times smaller. And normal fans send a recent `since`, so they get only a
few balls. Only since=0 is big."
Example: 35,000 balls in a day is about 9 MB of JSON, about 1 MB after gzip.

### "What does gzip do, and when does it work?"
"It squeezes the response before sending, because JSON repeats a lot of text like
`"type":"ball"` and player names. Two lines in application.properties turn it on:
`server.compression.enabled=true` and `mime-types=application/json`.
It works only when all three are true: the reply is JSON, it is bigger than 2 KB
(Spring's default, `min-response-size`), and the client says it accepts gzip (browsers
do this by themselves). Small replies like /api/health go as they are. It does not
apply to WebSocket messages."
How I checked: F12, Network tab, response header `Content-Encoding: gzip`.

### "Why not put the balls in Redis to make since=0 faster?"
"Redis makes reading faster, but the real cost is the size of the reply on the network,
and that stays the same from Redis or Postgres. So gzip fixes the real problem. Redis is
useful later for something else: pub/sub between two servers, so a ball saved on one
server reaches fans connected to the other."

### "Do you delete old balls so the table doesn't grow?"
"No. Rule M2 says every delivery is stored, and replay needs them. The `(match_id, seq)`
index keeps `seq > ?` queries fast even when the table is big."

### "When the server restarts, does seq start again from 1?"
"No. seq is not kept in memory. addBall reads the newest ball's seq from the database and
adds 1. So after a restart, if the last ball was 83, the next one is 84."

### "How did you deploy the backend?"
```mermaid
flowchart LR
    A[GitHub main] --> B[Render: Docker build]
    B --> C[Maven builds the jar]
    C --> D[Small Java 17 image runs app.jar]
    D --> E[Render Postgres, internal network]
    F[UptimeRobot ping every 5 min] --> D
```
"Render builds the backend from the Dockerfile in Krikbuzz-backend, from the main branch.
It runs in Singapore, close to India. The database is Render's Postgres in the same
region, reached on the internal network."

### "Why a two-step Dockerfile?"
"Step 1 uses a Maven image to build the jar. Step 2 copies only the jar into a small
Java runtime image. So the final image has no Maven and no source code: smaller and
safer. pom.xml is copied first so Docker can reuse the downloaded libraries when only
the code changes."

### "How do you make sure secrets don't go into the Docker image?"
"`.dockerignore` keeps `.env`, `.env.*` and `target` out. `.gitignore` keeps the .env
files out of GitHub. In production all secrets (DB password, JWT_SECRET, admin login)
are environment variables on Render, not in code."

### "Why Render and not Railway?"
"Railway does not sleep but needs a paid plan (my trial was over). Render is free, but
the free plan sleeps after 15 minutes without traffic: the simulator would stop and the
first request would take about 50 seconds. So a free monitor (UptimeRobot) calls
/api/health every 5 minutes and keeps it awake."

### "Why not keep it awake with GitHub Actions?"
"GitHub's scheduled jobs often run 10 to 20 minutes late, and sometimes skip. Render
sleeps at 15 minutes, so it could still fall asleep. UptimeRobot pings on time."

### "Where does the app get its port and database on Render?"
"application.properties reads everything from env variables: `server.port=${PORT:8080}`,
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`. Render gives PORT itself.
`SPRING_PROFILES_ACTIVE=prod` turns on the prod settings."

### "Render gives a postgresql:// URL. Why did you write jdbc:postgresql://?"
"Java's database driver needs the `jdbc:` form, and no username or password inside it.
So I split Render's URL: the part after `@` is the host, the end is the database name,
and the user and password go in their own variables.
`jdbc:postgresql://<internal host>:5432/<database>`. I used the Internal host, so the
app talks to the database inside Render's network, faster and not open to the internet."

### "Why a Health Check Path?"
"Render calls /api/health after each deploy. If it doesn't answer, Render keeps the old
version running instead of switching to a broken one."

### "Is the free database a risk?"
"Render's free Postgres runs for 30 days, so it is fine for the contest. For a real app
I'd use a paid plan or Neon, with backups."

---

## My doubts list
- (write any doubt here, ask Claude the next morning)
