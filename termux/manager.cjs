'use strict';

// Token Harbor Android bridge. This manager controls the user's existing server.cjs
// and exposes a loopback-only API for the Android dashboard.
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const { spawn } = require('node:child_process');

const PROJECT_DIR = process.env.HARBOR_PROJECT_DIR || path.resolve(__dirname, '..');
const SERVER_FILE = path.join(PROJECT_DIR, 'server.cjs');
const PORT = Number(process.env.HARBOR_MANAGER_PORT || 18765);
const HOST = '127.0.0.1';
const LOG_FILE = path.join(__dirname, 'manager.log');
const MAX_MEMORY_LOGS = 500;
const MAX_RESPONSE_LOGS = 160;
const managerStartedAt = new Date().toISOString();

let serverProcess = null;
let serverStartedAt = null;
let lastError = null;
let keysLoaded = null;
let nextLogId = 1;
const logs = [];

function redact(input) {
  let value = String(input ?? '');
  value = value.replace(/\bBearer\s+[A-Za-z0-9._~+\/-]+=*/gi, 'Bearer [REDACTED]');
  value = value.replace(/\b((?:api[-_ ]?key|access[-_ ]?token|refresh[-_ ]?token|client[-_ ]?secret|token|secret|password|authorization|key)\s*[:=]\s*)(["']?)[^\s,;"'}`]+/gi, '$1[REDACTED]');
  value = value.replace(/\b(?:sk-[A-Za-z0-9_-]{16,}|gh[pousr]_[A-Za-z0-9]{20,})\b/g, '[REDACTED]');
  return value.slice(0, 4000);
}

function detectKeyCount(message) {
  const patterns = [
    /\b(?:loaded|found|detected|total)\s+(\d+)\s+keys?\b/i,
    /\b(\d+)\s+keys?\s+(?:loaded|found|detected|available)\b/i,
    /\bkeys?\s*[:=]\s*(\d+)\b/i
  ];
  for (const pattern of patterns) {
    const match = message.match(pattern);
    if (match) {
      const count = Number(match[1]);
      if (Number.isSafeInteger(count) && count >= 0 && count <= 100000) keysLoaded = count;
      return;
    }
  }
}

function appendLog(level, rawMessage) {
  const message = redact(rawMessage).trim();
  if (!message) return;
  detectKeyCount(message);
  const entry = {
    id: nextLogId++,
    time: new Date().toISOString(),
    level: String(level || 'INFO').toUpperCase(),
    message
  };
  logs.push(entry);
  if (logs.length > MAX_MEMORY_LOGS) logs.splice(0, logs.length - MAX_MEMORY_LOGS);
  try {
    if (fs.existsSync(LOG_FILE) && fs.statSync(LOG_FILE).size > 2 * 1024 * 1024) {
      const rotated = LOG_FILE + '.1';
      try { fs.unlinkSync(rotated); } catch (_) {}
      fs.renameSync(LOG_FILE, rotated);
    }
    fs.appendFileSync(LOG_FILE, JSON.stringify(entry) + '\n', { mode: 0o600 });
  } catch (_) {
    // The in-memory log remains available even if persistent logging is unavailable.
  }
  console.log(`[${entry.level}] ${entry.message}`);
}

function isRunning() {
  return Boolean(serverProcess && serverProcess.exitCode === null && serverProcess.signalCode === null);
}

function statusObject() {
  return {
    ok: true,
    running: isRunning(),
    pid: isRunning() ? serverProcess.pid : null,
    uptimeSeconds: isRunning() && serverStartedAt ? Math.max(0, Math.floor((Date.now() - serverStartedAt) / 1000)) : 0,
    keysLoaded,
    lastError,
    managerStartedAt,
    startedAt: serverStartedAt ? new Date(serverStartedAt).toISOString() : null,
    target: 'server.cjs'
  };
}

function startServer() {
  if (isRunning()) {
    appendLog('INFO', 'Start requested: Token Harbor server is already running.');
    return { started: false, alreadyRunning: true };
  }
  if (!fs.existsSync(SERVER_FILE)) {
    lastError = `server.cjs পাওয়া যায়নি: ${SERVER_FILE}`;
    appendLog('ERROR', lastError);
    throw new Error(lastError);
  }

  lastError = null;
  keysLoaded = null;
  serverStartedAt = Date.now();
  appendLog('INFO', `Starting Token Harbor: node ${path.basename(SERVER_FILE)}`);

  const child = spawn(process.execPath, [SERVER_FILE], {
    cwd: PROJECT_DIR,
    env: { ...process.env },
    stdio: ['ignore', 'pipe', 'pipe']
  });
  serverProcess = child;

  let stdoutBuffer = '';
  let stderrBuffer = '';
  child.stdout.on('data', chunk => {
    stdoutBuffer += chunk.toString();
    const lines = stdoutBuffer.split(/\r?\n/);
    stdoutBuffer = lines.pop() || '';
    for (const line of lines) appendLog(/\b(error|fatal)\b/i.test(line) ? 'ERROR' : /\bwarn/i.test(line) ? 'WARN' : 'INFO', line);
  });
  child.stderr.on('data', chunk => {
    stderrBuffer += chunk.toString();
    const lines = stderrBuffer.split(/\r?\n/);
    stderrBuffer = lines.pop() || '';
    for (const line of lines) appendLog('ERROR', line);
  });
  child.on('error', error => {
    lastError = redact(error.message);
    appendLog('ERROR', `Server process error: ${lastError}`);
  });
  child.on('exit', (code, signal) => {
    if (stdoutBuffer.trim()) appendLog('INFO', stdoutBuffer);
    if (stderrBuffer.trim()) appendLog('ERROR', stderrBuffer);
    const expectedSignalStop = signal === 'SIGTERM' || signal === 'SIGKILL';
    appendLog(code === 0 || expectedSignalStop ? 'WARN' : 'ERROR', `server.cjs exited (code=${code}, signal=${signal || 'none'}).`);
    if (code !== 0 && !signal) lastError = `server.cjs exited with code ${code}`;
    if (serverProcess === child) {
      serverStartedAt = null;
      serverProcess = null;
    }
  });
  return { started: true, pid: child.pid };
}

async function stopServer() {
  if (!isRunning()) {
    appendLog('INFO', 'Stop requested: server is already stopped.');
    return { stopped: false, alreadyStopped: true };
  }
  const child = serverProcess;
  appendLog('WARN', 'Stopping Token Harbor server…');
  child.kill('SIGTERM');
  await new Promise(resolve => {
    let finished = false;
    const done = () => { if (!finished) { finished = true; resolve(); } };
    child.once('exit', done);
    setTimeout(() => {
      if (child.exitCode === null) {
        try { child.kill('SIGKILL'); } catch (_) {}
      }
      done();
    }, 3500).unref();
  });
  return { stopped: true };
}

function sendJson(res, code, data) {
  const body = JSON.stringify(data);
  res.writeHead(code, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': Buffer.byteLength(body),
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff'
  });
  res.end(body);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let body = '';
    req.on('data', chunk => {
      body += chunk;
      if (body.length > 16 * 1024) reject(new Error('Request body too large'));
    });
    req.on('end', () => {
      try { resolve(body ? JSON.parse(body) : {}); }
      catch (error) { reject(error); }
    });
    req.on('error', reject);
  });
}

const api = http.createServer(async (req, res) => {
  const url = new URL(req.url || '/', `http://${HOST}:${PORT}`);
  try {
    if (req.method === 'GET' && (url.pathname === '/health' || url.pathname === '/api/status')) {
      return sendJson(res, 200, statusObject());
    }
    if (req.method === 'GET' && url.pathname === '/api/logs') {
      const after = Math.max(0, Number(url.searchParams.get('after') || 0));
      const limit = Math.min(MAX_RESPONSE_LOGS, Math.max(1, Number(url.searchParams.get('limit') || 100)));
      const selected = logs.filter(item => item.id > after).slice(-limit);
      return sendJson(res, 200, { ok: true, logs: selected, latestId: nextLogId - 1 });
    }
    if (req.method === 'POST' && url.pathname === '/api/start') {
      await readJson(req);
      const result = startServer();
      return sendJson(res, 200, { ok: true, ...result, status: statusObject() });
    }
    if (req.method === 'POST' && url.pathname === '/api/stop') {
      await readJson(req);
      const result = await stopServer();
      return sendJson(res, 200, { ok: true, ...result, status: statusObject() });
    }
    if (req.method === 'POST' && url.pathname === '/api/restart') {
      await readJson(req);
      await stopServer();
      const result = startServer();
      return sendJson(res, 200, { ok: true, ...result, status: statusObject() });
    }
    return sendJson(res, 404, { ok: false, error: 'Not found' });
  } catch (error) {
    lastError = redact(error.message);
    appendLog('ERROR', lastError);
    return sendJson(res, 500, { ok: false, error: lastError });
  }
});

api.on('error', error => {
  appendLog('ERROR', `Manager HTTP server error: ${error.message}`);
  if (error.code === 'EADDRINUSE') {
    appendLog('WARN', `Port ${PORT} is already in use; another manager may already be running.`);
  }
  process.exitCode = 1;
});

api.listen(PORT, HOST, () => {
  appendLog('SUCCESS', `Manager API listening at http://${HOST}:${PORT}`);
  startServer();
});

process.on('SIGTERM', async () => {
  try { await stopServer(); } catch (_) {}
  api.close(() => process.exit(0));
});
process.on('SIGINT', async () => {
  try { await stopServer(); } catch (_) {}
  api.close(() => process.exit(0));
});
