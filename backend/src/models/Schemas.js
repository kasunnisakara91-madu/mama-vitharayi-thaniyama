import mongoose from "mongoose";

const userSchema = new mongoose.Schema(
  {
    username: { type: String, required: true, unique: true, trim: true, index: true },
    email: { type: String, trim: true, lowercase: true, sparse: true },
    passwordHash: { type: String, required: true },
    role: { type: String, enum: ["USER", "ADMIN"], default: "USER" },
    isBlocked: { type: Boolean, default: false },
    allowedCategories: { type: [String], default: ["CORE", "AI", "MUSIC", "VIDEO", "TOOLS"] },
  },
  { timestamps: true }
);

const chatHistorySchema = new mongoose.Schema(
  {
    userId: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true, index: true },
    mode: { type: String, default: "chat" },
    title: { type: String, required: true },
    messages: [
      {
        role: { type: String, enum: ["user", "model"], required: true },
        text: { type: String, required: true },
        modelUsed: String,
        createdAt: { type: Date, default: Date.now },
      },
    ],
  },
  { timestamps: true }
);

const commandHistorySchema = new mongoose.Schema(
  {
    userId: { type: mongoose.Schema.Types.ObjectId, ref: "User", required: true, index: true },
    commandInput: { type: String, required: true },
    commandName: { type: String, required: true },
    outputText: { type: String, required: true },
    success: { type: Boolean, default: true },
  },
  { timestamps: true }
);

const appAnnouncementSchema = new mongoose.Schema(
  {
    title: { type: String, required: true },
    message: { type: String, required: true },
    severity: { type: String, enum: ["INFO", "UPDATE", "ALERT"], default: "INFO" },
    isActive: { type: Boolean, default: true },
    createdBy: { type: String, required: true },
  },
  { timestamps: true }
);

const appSettingsSchema = new mongoose.Schema(
  {
    key: { type: String, unique: true, default: "global" },
    botName: { type: String, default: "NINJA X MD" },
    prefix: { type: String, default: "." },
    geminiModel: { type: String, default: "gemini-4-hydrogen" },
    latestVersion: { type: String, default: "v1.0.0" },
    minRequiredVersion: { type: String, default: "v1.0.0" },
    forceUpdate: { type: Boolean, default: false },
    releaseNotes: { type: String, default: "" },
  },
  { timestamps: true }
);

export const User = mongoose.model("User", userSchema);
export const ChatHistory = mongoose.model("ChatHistory", chatHistorySchema);
export const CommandHistory = mongoose.model("CommandHistory", commandHistorySchema);
export const AppAnnouncement = mongoose.model("AppAnnouncement", appAnnouncementSchema);
export const AppSettings = mongoose.model("AppSettings", appSettingsSchema);
