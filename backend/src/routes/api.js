import express from "express";
import bcrypt from "bcryptjs";
import jwt from "jsonwebtoken";
import { requireAuth, requireAdmin } from "../middleware/auth.js";
import { User, ChatHistory, CommandHistory, AppAnnouncement, AppSettings } from "../models/Schemas.js";
import { generateGeminiReply } from "../services/geminiService.js";

const router = express.Router();

router.get("/health", (req, res) => {
  res.json({ status: "ok", service: "NINJA X MD Backend", timestamp: new Date().toISOString() });
});

router.post("/auth/register", async (req, res, next) => {
  try {
    const { username, email, password } = req.body;
    if (!username || !password || password.length < 8) {
      return res.status(400).json({ error: "Valid username and password (min 8 chars) are required." });
    }
    const existing = await User.findOne({ username: username.trim() });
    if (existing) {
      return res.status(409).json({ error: "Username already exists." });
    }
    const adminCount = await User.countDocuments({ role: "ADMIN" });
    const passwordHash = await bcrypt.hash(password, 12);
    const user = await User.create({
      username: username.trim(),
      email: email?.trim() || undefined,
      passwordHash,
      role: adminCount === 0 ? "ADMIN" : "USER",
    });
    const token = jwt.sign({ sub: user._id, role: user.role }, process.env.JWT_SECRET, { expiresIn: "7d" });
    res.status(201).json({
      token,
      user: { id: user._id, username: user.username, email: user.email, role: user.role },
    });
  } catch (err) {
    next(err);
  }
});

router.post("/auth/login", async (req, res, next) => {
  try {
    const { identifier, password } = req.body;
    if (!identifier || !password) {
      return res.status(400).json({ error: "Username/email and password are required." });
    }
    const user = await User.findOne({
      $or: [{ username: identifier.trim() }, { email: identifier.trim().toLowerCase() }],
    });
    if (!user || !(await bcrypt.compare(password, user.passwordHash))) {
      return res.status(401).json({ error: "Invalid credentials." });
    }
    if (user.isBlocked) {
      return res.status(403).json({ error: "Account is blocked." });
    }
    const token = jwt.sign({ sub: user._id, role: user.role }, process.env.JWT_SECRET, { expiresIn: "7d" });
    res.json({
      token,
      user: { id: user._id, username: user.username, email: user.email, role: user.role },
    });
  } catch (err) {
    next(err);
  }
});

router.get("/auth/me", requireAuth, (req, res) => {
  res.json({ user: req.user });
});

router.post("/ai/chat", requireAuth, async (req, res, next) => {
  try {
    const { prompt, mode, sessionId } = req.body;
    if (!prompt || typeof prompt !== "string") {
      return res.status(400).json({ error: "Prompt is required." });
    }
    const settings = await AppSettings.findOne({ key: "global" });
    const result = await generateGeminiReply({
      prompt,
      mode: mode || "chat",
      modelOverride: settings?.geminiModel,
    });
    let session = sessionId ? await ChatHistory.findOne({ _id: sessionId, userId: req.user._id }) : null;
    if (!session) {
      session = await ChatHistory.create({
        userId: req.user._id,
        mode: mode || "chat",
        title: prompt.slice(0, 40),
        messages: [],
      });
    }
    session.messages.push({ role: "user", text: prompt });
    session.messages.push({ role: "model", text: result.text, modelUsed: result.model });
    await session.save();
    res.json({ sessionId: session._id, ...result });
  } catch (err) {
    next(err);
  }
});

router.get("/ai/history", requireAuth, async (req, res, next) => {
  try {
    const list = await ChatHistory.find({ userId: req.user._id }).sort({ updatedAt: -1 }).limit(50);
    res.json({ sessions: list });
  } catch (err) {
    next(err);
  }
});

router.delete("/ai/history/:id", requireAuth, async (req, res, next) => {
  try {
    await ChatHistory.deleteOne({ _id: req.params.id, userId: req.user._id });
    res.json({ deleted: true });
  } catch (err) {
    next(err);
  }
});

router.get("/app/announcements", async (req, res, next) => {
  try {
    const announcements = await AppAnnouncement.find({ isActive: true }).sort({ createdAt: -1 });
    res.json({ announcements });
  } catch (err) {
    next(err);
  }
});

router.get("/app/version", async (req, res, next) => {
  try {
    const settings = (await AppSettings.findOne({ key: "global" })) || (await AppSettings.create({ key: "global" }));
    res.json({
      latestVersion: settings.latestVersion,
      minRequiredVersion: settings.minRequiredVersion,
      forceUpdate: settings.forceUpdate,
      releaseNotes: settings.releaseNotes,
    });
  } catch (err) {
    next(err);
  }
});

router.get("/admin/dashboard", requireAuth, requireAdmin, async (req, res, next) => {
  try {
    const [userCount, commandCount, users, settings] = await Promise.all([
      User.countDocuments(),
      CommandHistory.countDocuments(),
      User.find().select("-passwordHash").sort({ createdAt: -1 }).limit(100),
      AppSettings.findOne({ key: "global" }),
    ]);
    res.json({ userCount, commandCount, users, settings });
  } catch (err) {
    next(err);
  }
});

export default router;
