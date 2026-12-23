# Krikbuzz Live — The Plan (simple version)

## What are we building?
A cricket app where fans watch a live match on their phone.
They see the score change ball by ball, read AI commentary, guess how many runs
the next over will make, chat with other fans, and ask questions like
"Who is the top scorer?"

There is no real match. We build a small "fake bowler" (the simulator ✅, feature 5) that
plays a match called `demo` forever, one ball every 3 seconds.

## The app's look (frontend)
- A **website** made with React + Vite, built for phones first, works on laptops too.
- **Light cricket theme**: green outfield stripes at the top, a dark green scoreboard,
  red leather ball for the logo, soft white page. Colours live in `styles/theme.css`.
- Screens:
  - **Login / Sign up** ✅ (built in feature 3, talks to the real auth APIs)
  - **Live match centre**: scoreboard, this over on a pitch strip, ball-by-ball commentary
  - **Predict + Leaderboard**, **Fan chat**, **Ask the match**
- Every screen shows a loading, an empty and an error state (rule M7).

## How one ball reaches every fan
1. The **simulator** makes a ball. Example: "Kohli hits a four."
2. The **ball service** gives it a number (1, 2, 3...), saves it, and updates the score.
3. The **WebSocket hub** sends it to every fan at the same time, like a loudspeaker.
4. The fan's phone shows the new score in under 1 second.

AI commentary happens **on the side**. The ball does not wait for the AI.
When the AI line is ready, the hub sends it as a separate message.
If the AI is slow or fails, we use a simple ready-made line instead.

## What we save (database)
We will design these one by one, together with each feature:
- **users** ✅: people who sign up. Email, scrambled password, name, optional
  nickname and avatar, and role (fan or admin). Built in feature 2.
- **matches** ✅: id (like `demo`), the two teams, live or ended, 5 overs per innings,
  and which game of the loop is on. No score here. Built in feature 4.
- **balls** ✅: every ball bowled, with its number (seq), game, innings, over, runs,
  wide/no-ball, wicket, batter and bowler. Built in feature 4.
- **commentary** ✅ (table ready): the line for each ball, one per ball, in its own table
  because it arrives after the ball. `source` says AI or FALLBACK (our template when the
  AI fails or is slow). Filling it comes with the AI feature.
- **predictions**: each fan's guess for an over
- **chat_messages**: fan chat

One small idea to remember: the demo match **never stops**. When one game ends,
a new game starts under the same name `demo`. So we also save a **game number**
(game 1, game 2...) so the score of the new game doesn't mix with the old one.
The ball numbers never restart from 1; they just keep going up.

## The APIs (fixed by the judges, we must use these exact names)
- Check the server is alive: `GET /api/health`
- Sign up and log in: `POST /api/auth/signup`, `POST /api/auth/login`
- See matches: `GET /api/matches`
- Get missed balls: `GET /api/matches/:id/balls?since=<number>`
- Live updates: WebSocket at `/ws?matchId=<id>&since=<number>`
- Predict the next over: `POST /api/matches/:id/predictions`
- See the leaderboard: `GET /api/matches/:id/leaderboard`
- Send a chat message: `POST /api/matches/:id/chat`
- Ask the AI: `POST /api/matches/:id/ask`
- Control the simulator (admin only): `POST /api/matches/:id/simulate`

## When a fan's internet drops
The phone remembers the last ball number it saw, say 40.
When it reconnects, it tells the server "send me everything after 40".
The server sends balls 41, 42, 43... in order, then continues live.
So the fan never misses a ball.

## Scoreboard rules
- Runs, wickets, overs and run rate.
- A **wide** or **no-ball** gives runs but is **not counted** as one of the 6 balls in an over.

## Predictions
- Before an over starts, a fan guesses its runs: `0-5`, `6-10` or `11+`.
- Once the over starts, guessing is closed.
- One guess per fan per over.
- Right guess = 10 points. Guess next to the right one = 3 points.
- The leaderboard updates live.

## Chat
- A fan can send at most 5 messages in 10 seconds.
- The AI checks every message. Abusive messages are blocked.

## How we stop the AI from making up numbers
- Our code calculates all the stats from the database. The AI never calculates.
- We give the AI only those facts and tell it: "answer only from this".
- We check its answer. If it has a number that isn't in our facts, we don't show it.
- If the data can't answer the question, the AI politely says it doesn't know.

## Security in short
- Passwords are stored scrambled (BCrypt), never as plain text.
- After login, the fan gets a token (JWT) and sends it with every request. It expires in 1 day.
- Two roles: fan and admin. Signup always makes a fan; the admin is created at startup.
  The server checks the role, not the screen.
- Secrets (passwords, keys) live in env files or server settings, never in code.

## What breaks first at 100,000 fans
One server holding all the live connections. We fix it in this order:
1. **Make one server smarter**: build each ball's message once; skip slow phones so
   they don't hold up everyone.
2. **Keep recent balls in memory**: so thousands of fans reconnecting at once don't
   flood the database.
3. **Cheaper chat checks**: a simple bad-word list first, the AI only for doubtful messages.
4. **Still not enough?** Run more servers and use Redis so all servers get every ball.

## Our choices and why
- **Plain WebSocket**: the judges test with a plain WebSocket link.
- **Database rules for "no duplicates"**: safer than checking in code.
- **Ball numbers never restart**: so reconnecting always works.
- **Score is calculated, not stored**: one source of truth (the balls), never out of sync.
- **Lock the match row when adding a ball**: two balls can't get the same number.
- **AI on the side**: the score must never wait.
- **Java 17**: stable and what I know.
- **Flyway for tables**: every table change is a numbered SQL file, same everywhere.
- **Nickname + ready-made avatars**: fun for fans, no photo uploads to worry about.
- **React + Vite, plain CSS**: simple to read and fast to start; no extra UI library to learn.
- **Token in localStorage**: refresh keeps you logged in; we check it with `/api/auth/me` on load.
