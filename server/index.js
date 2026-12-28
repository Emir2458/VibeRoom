const express = require("express");
const { AccessToken, RoomServiceClient } = require("livekit-server-sdk");

const app = express();
app.use(express.json());

const key = process.env.LIVEKIT_API_KEY || "viberoom-key";
const secret = process.env.LIVEKIT_API_SECRET || "viberoom-secret-change-in-production";
const liveKitHost = process.env.LIVEKIT_HTTP_URL || "http://livekit:7880";
const roomService = new RoomServiceClient(liveKitHost, key, secret);

app.get("/health", (_req, res) => res.json({ ok: true }));

app.post("/livekit/token", async (req, res) => {
  const roomName = String(req.body.roomName || "viberoom").slice(0, 80);
  const identity = String(req.body.identity || `viewer-${Date.now()}`).slice(0, 80);
  const canPublish = req.body.canPublish === true;

  try {
    await roomService.createRoom({ name: roomName, emptyTimeout: 10 * 60 });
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
