const express = require("express");
const { AccessToken, RoomServiceClient } = require("livekit-server-sdk");
const crypto = require("crypto");
const fs = require("fs");
const path = require("path");

const app = express();
app.use(express.json());

const key = process.env.LIVEKIT_API_KEY || "viberoom-key";
const secret = process.env.LIVEKIT_API_SECRET || "viberoom-secret-change-in-production";
const liveKitHost = process.env.LIVEKIT_HTTP_URL || "http://livekit:7880";
const roomService = new RoomServiceClient(liveKitHost, key, secret);
const usersFile = process.env.USERS_FILE || "/data/users.json";
const adminPassword = process.env.ADMIN_PASSWORD || "change-me";
const sessions = new Map();

fs.mkdirSync(path.dirname(usersFile), { recursive: true });
if (!fs.existsSync(usersFile)) fs.writeFileSync(usersFile, JSON.stringify([]));

function readUsers() {
  return JSON.parse(fs.readFileSync(usersFile, "utf8"));
}

function writeUsers(users) {
  fs.writeFileSync(usersFile, JSON.stringify(users, null, 2));
}

function hashPassword(password) {
  return crypto.createHash("sha256").update(password).digest("hex");
}

function publicUser(user) {
  return { name: user.name, isAdmin: user.isAdmin, tokens: user.tokens };
}

function requireSession(req, res, next) {
  const session = sessions.get(req.headers.authorization?.replace("Bearer ", ""));
  if (!session) return res.status(401).json({ error: "Oturum bulunamadı" });
  req.session = session;
  next();
}

app.get("/health", (_req, res) => res.json({ ok: true }));

app.post("/auth/register", (req, res) => {
  const name = String(req.body.name || "").trim().slice(0, 32);
  const password = String(req.body.password || "");
  if (name.length < 2 || password.length < 6) {
    return res.status(400).json({ error: "Kullanıcı adı ve şifre geçerli değil" });
  }

  const users = readUsers();
  if (users.some(user => user.name.toLowerCase() === name.toLowerCase())) {
    return res.status(409).json({ error: "Bu kullanıcı adı kullanılıyor" });
  }

  const isAdmin = name.toLowerCase() === "emir" && password === adminPassword;
  if (name.toLowerCase() === "emir" && !isAdmin) {
    return res.status(403).json({ error: "Bu admin hesabı için admin şifresi gerekli" });
  }

  const user = { name, passwordHash: hashPassword(password), isAdmin, tokens: 0 };
  users.push(user);
  writeUsers(users);
  const session = crypto.randomBytes(32).toString("hex");
  sessions.set(session, publicUser(user));
  res.json({ session, user: publicUser(user) });
});

app.post("/auth/login", (req, res) => {
  const name = String(req.body.name || "").trim();
  const password = String(req.body.password || "");
  const user = readUsers().find(item => item.name.toLowerCase() === name.toLowerCase());
  if (!user || user.passwordHash !== hashPassword(password)) {
    return res.status(401).json({ error: "Kullanıcı adı veya şifre hatalı" });
  }
  const session = crypto.randomBytes(32).toString("hex");
  sessions.set(session, publicUser(user));
  res.json({ session, user: publicUser(user) });
});

app.get("/rooms", async (_req, res) => {
  try {
    const rooms = await roomService.listRooms();
    res.json({
      rooms: rooms
        .filter(room => room.numParticipants > 0)
        .map(room => ({
          name: room.name,
          viewers: room.numParticipants,
          host: room.metadata || "Canlı yayın"
        }))
    });
  } catch (error) {
    res.status(500).json({ error: "Canlı odalar alınamadı" });
  }
});

app.get("/admin/users", requireSession, (req, res) => {
  if (!req.session.isAdmin) return res.status(403).json({ error: "Admin yetkisi yok" });
  res.json({ users: readUsers().map(publicUser) });
});

app.post("/admin/grant", requireSession, (req, res) => {
  if (!req.session.isAdmin) return res.status(403).json({ error: "Admin yetkisi yok" });
  const name = String(req.body.name || "").trim();
  const amount = Math.max(0, Number(req.body.amount || 0));
  if (!Number.isFinite(amount) || amount <= 0) return res.status(400).json({ error: "Geçersiz miktar" });
  const users = readUsers();
  const user = users.find(item => item.name.toLowerCase() === name.toLowerCase());
  if (!user) return res.status(404).json({ error: "Kullanıcı bulunamadı" });
  user.tokens = (user.tokens || 0) + amount;
  writeUsers(users);
  res.json({ user: publicUser(user) });
});

app.post("/livekit/token", async (req, res) => {
  const roomName = String(req.body.roomName || "viberoom").slice(0, 80);
  const identity = String(req.body.identity || `viewer-${Date.now()}`).slice(0, 80);
  const canPublish = req.body.canPublish === true;

  try {
    await roomService.createRoom({
      name: roomName,
      emptyTimeout: 10 * 60,
      metadata: canPublish ? identity : "Canlı yayın"
    });
  } catch (error) {
    if (!String(error.message).includes("already exists")) {
      return res.status(500).json({ error: "LiveKit odası oluşturulamadı" });
    }
  }

  const token = new AccessToken(key, secret, { identity });
  token.addGrant({
    roomJoin: true,
    room: roomName,
    canPublish,
    canSubscribe: true,
    canPublishData: true
  });
  res.json({ token: await token.toJwt(), roomName });
});

app.listen(3001, "0.0.0.0", () => {
  console.log("VibeRoom token server: http://0.0.0.0:3001");
});
