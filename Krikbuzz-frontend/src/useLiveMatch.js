import { useEffect, useRef, useState } from 'react';
import { matchesApi } from './api/matches';
import { predictionsApi } from './api/predictions';
import { chatApi } from './api/chat';
import { aiApi } from './api/ai';
import { wsUrl } from './config';
import { applyBall, gameResult } from './utils/score';
import { loadSnapshot, saveSnapshot } from './utils/offline';

const RECENT = 60;    // balls to load when the page opens
const KEEP = 120;     // balls kept in memory (older ones drop off, so the list never grows forever)
const MAX_WAIT = 10000;
const CHAT_KEEP = 100; // chat messages kept in memory

// Live match data for one match.
// 1. GET the match (score + lastSeq) and the last few balls.
// 2. Open the WebSocket with since = the newest seq we have.
// 3. Each new ball updates the score and goes on top of the list.
// 4. If the socket drops, wait (1 s, 2 s, 4 s ... max 10 s) and reconnect with the same since,
//    so the server replays only what we missed.
// 5. Offline (bonus): the last score is saved in the browser. If the page can't reach the server,
//    it shows that saved score with status "offline", and tries again when the internet is back.
// status: "loading" | "live" | "reconnecting" | "offline" | "error"
export function useLiveMatch(matchId) {
  const [match, setMatch] = useState(null);
  const [score, setScore] = useState(null);
  const [balls, setBalls] = useState([]); // newest first
  const [status, setStatus] = useState('loading');
  const [lastResult, setLastResult] = useState(null); // winner of the previous game
  const [leaderboard, setLeaderboard] = useState([]);
  const [boardVersion, setBoardVersion] = useState(0); // goes up when an over is scored
  const [chat, setChat] = useState([]); // chat messages, oldest first
  const [commentary, setCommentary] = useState({}); // seq -> line, e.g. { 41: { text: "FOUR! ...", source: "AI" } }
  const [reloadKey, setReloadKey] = useState(0);
  const [savedAt, setSavedAt] = useState(null); // when the offline copy shown was saved
  const lastSeq = useRef(0);
  const matchRef = useRef(null); // the match, for working out the winner
  const scoreRef = useRef(null); // the newest score, read inside addBall

  // Adds one chat message. The sender gets their own message twice (POST reply + WebSocket),
  // so skip an id we already have.
  function addChat(message) {
    setChat((list) => {
      for (const m of list) if (m.id === message.id) return list;
      return [...list, message].slice(-CHAT_KEEP);
    });
  }

  useEffect(() => {
    let stopped = false; // true after the page closes, so nothing runs late
    let socket = null;
    let timer = null;
    let tries = 0;

    function addBall(ball) {
      // Never show a ball twice (replay after reconnect can resend one)
      if (ball.seq <= lastSeq.current) return;
      lastSeq.current = ball.seq;

      // A ball of a NEW game: the old game just ended, so remember who won it
      const old = scoreRef.current;
      if (old && ball.gameNo !== old.gameNo) {
        const result = gameResult(old, matchRef.current);
        if (result) setLastResult(result);
      }

      const next = applyBall(old, ball);
      scoreRef.current = next;
      setScore(next);
      setBalls((list) => [ball, ...list].slice(0, KEEP));
    }

    function connect() {
      if (stopped) return;
      socket = new WebSocket(wsUrl(`/ws?matchId=${encodeURIComponent(matchId)}&since=${lastSeq.current}`));

      socket.onopen = () => {
        tries = 0;
        setStatus('live');
      };

      socket.onmessage = (e) => {
        let msg;
        try {
          msg = JSON.parse(e.data);
        } catch {
          return; // not JSON, ignore
        }
        if (msg.type === 'ball') addBall(msg);
        if (msg.type === 'chat') addChat(msg);
        // The commentary line comes a moment AFTER its ball, as its own message
        if (msg.type === 'commentary') setCommentary((c) => trimLines({ ...c, [msg.seq]: { text: msg.text, source: msg.source } }));
        if (msg.type === 'leaderboard') {
          // An over was just scored: the server pushes the new board to everyone
          setLeaderboard(msg.leaderboard);
          setBoardVersion((v) => v + 1);
        }
      };

      socket.onclose = (e) => {
        if (stopped) return;
        if (e.code === 1008) {
          // POLICY_VIOLATION from our server = unknown match. Retrying won't help.
          setStatus('error');
          return;
        }
        setStatus(navigator.onLine === false ? 'offline' : 'reconnecting');
        const wait = Math.min(MAX_WAIT, 1000 * 2 ** tries);
        tries++;
        timer = setTimeout(connect, wait);
      };
    }

    async function start() {
      setStatus('loading');
      try {
        const m = await matchesApi.get(matchId);
        const reply = await matchesApi.balls(matchId, Math.max(0, m.lastSeq - RECENT));
        if (stopped) return;

        // Balls saved between the two calls are newer than m.score: add them to it
        let s = m.score;
        for (const ball of reply.balls) {
          if (ball.seq > m.lastSeq) s = applyBall(s, ball);
        }

        const newestFirst = [];
        for (let i = reply.balls.length - 1; i >= 0; i--) newestFirst.push(reply.balls[i]);

        lastSeq.current = newestFirst.length > 0 ? newestFirst[0].seq : m.lastSeq;
        matchRef.current = m;
        scoreRef.current = s;
        setMatch(m);
        setScore(s);
        setSavedAt(null);
        setLastResult(m.lastResult);

        // Commentary lines for the balls we just loaded
        aiApi
          .commentary(matchId, Math.max(0, m.lastSeq - RECENT))
          .then((r) => {
            if (stopped) return;
            const lines = {};
            for (const c of r.commentary) lines[c.seq] = { text: c.text, source: c.source };
            setCommentary((old) => ({ ...lines, ...old }));
          })
          .catch(() => {});

        // Chat so far: also nice to have
        chatApi
          .latest(matchId)
          .then((r) => { if (!stopped) setChat(r.messages); })
          .catch(() => {});

        // Leaderboard: nice to have, so a failure here doesn't break the page
        predictionsApi
          .leaderboard(matchId)
          .then((b) => { if (!stopped) setLeaderboard(b.leaderboard); })
          .catch(() => {});
        setBalls(newestFirst);
        connect();
      } catch {
        if (stopped) return;
        // Can't reach the server: show the last saved score if we have one
        const snap = loadSnapshot(matchId);
        if (!snap) {
          setStatus('error');
          return;
        }
        lastSeq.current = snap.balls.length > 0 ? snap.balls[0].seq : 0;
        matchRef.current = snap.match;
        scoreRef.current = snap.score;
        setMatch(snap.match);
        setScore(snap.score);
        setBalls(snap.balls);
        setLastResult(snap.lastResult);
        setSavedAt(snap.savedAt);
        setStatus('offline');
      }
    }

    // Internet is back: if the socket is waiting to retry, connect now instead of waiting
    function onOnline() {
      if (socket && socket.readyState === WebSocket.CLOSED) {
        clearTimeout(timer);
        tries = 0;
        connect();
      }
    }
    window.addEventListener('online', onOnline);

    start();

    // Page closed (or matchId changed): stop the timer and close the socket
    return () => {
      stopped = true;
      window.removeEventListener('online', onOnline);
      clearTimeout(timer);
      if (socket) socket.close();
    };
  }, [matchId, reloadKey]);

  // Keep the offline copy fresh while we are live (a few KB, once per ball)
  useEffect(() => {
    if (status === 'live' && match && score) saveSnapshot(matchId, { match, score, balls, lastResult });
  }, [status, matchId, match, score, balls, lastResult]);

  // Showing the offline copy and the internet comes back: load everything again
  useEffect(() => {
    if (status !== 'offline' || savedAt == null) return undefined;
    const retry = () => setReloadKey((k) => k + 1);
    window.addEventListener('online', retry);
    return () => window.removeEventListener('online', retry);
  }, [status, savedAt]);

  return {
    match, score, balls, status, savedAt, lastResult, leaderboard, boardVersion, chat, addChat, commentary,
    retry: () => setReloadKey((k) => k + 1),
  };
}

// Keep only the newest KEEP commentary lines, like the ball list, so memory never grows forever
function trimLines(lines) {
  const seqs = Object.keys(lines);
  if (seqs.length <= KEEP) return lines;
  const keep = {};
  for (const seq of seqs.map(Number).sort((a, b) => b - a).slice(0, KEEP)) keep[seq] = lines[seq];
  return keep;
}
