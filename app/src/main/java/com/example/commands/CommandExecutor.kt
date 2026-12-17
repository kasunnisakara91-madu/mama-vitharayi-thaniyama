package com.example.commands

import com.example.BuildConfig
import com.example.data.ai.AiMode
import com.example.data.ai.GeminiAiService
import com.example.data.local.AppConfigDao
import com.example.data.local.AppConfigEntity
import com.example.data.local.CommandHistoryDao
import com.example.data.local.CommandHistoryEntity
import com.example.data.local.UsageStatDao
import com.example.data.local.UsageStatEntity
import com.example.data.local.UserEntity
import com.example.data.remote.ItunesTrack
import com.example.data.remote.NetworkModule
import java.net.URLEncoder

data class CommandExecutionResult(
    val commandName: String,
    val category: CommandCategory,
    val outputText: String,
    val success: Boolean,
    val executionTimeMs: Long,
    val attachedTracks: List<ItunesTrack> = emptyList(),
    val suggestedActionUrl: String? = null
)

class CommandExecutor(
    private val geminiService: GeminiAiService,
    private val appConfigDao: AppConfigDao,
    private val commandHistoryDao: CommandHistoryDao,
    private val usageStatDao: UsageStatDao
) {
    suspend fun execute(
        rawInput: String,
        user: UserEntity,
        activePrefix: String
    ): CommandExecutionResult {
        val start = System.currentTimeMillis()
        val trimmed = rawInput.trim()
        val config = appConfigDao.getConfig() ?: AppConfigEntity()

        if (!config.commandsEnabled && user.role != "ADMIN") {
            return CommandExecutionResult(
                commandName = "system",
                category = CommandCategory.CORE,
                outputText = "Command Center has been disabled by an administrator.",
                success = false,
                executionTimeMs = System.currentTimeMillis() - start
            )
        }

        val withoutPrefix = if (trimmed.startsWith(activePrefix)) {
            trimmed.removePrefix(activePrefix).trim()
        } else if (trimmed.startsWith(".")) {
            trimmed.removePrefix(".").trim()
        } else {
            trimmed
        }

        if (withoutPrefix.isEmpty()) {
            return CommandExecutionResult(
                commandName = "menu",
                category = CommandCategory.CORE,
                outputText = formatMenu(activePrefix, null),
                success = true,
                executionTimeMs = System.currentTimeMillis() - start
            )
        }

        val parts = withoutPrefix.split(Regex("\\s+"), limit = 2)
        val cmdToken = parts[0].lowercase()
        val args = parts.getOrNull(1)?.trim().orEmpty()

        val def = CommandRegistry.findCommand(cmdToken)
        if (def == null) {
            val res = CommandExecutionResult(
                commandName = cmdToken,
                category = CommandCategory.CORE,
                outputText = "Unknown command '$activePrefix$cmdToken'. Run ${activePrefix}menu to see all available commands.",
                success = false,
                executionTimeMs = System.currentTimeMillis() - start
            )
            saveHistory(user.id, trimmed, res)
            return res
        }

        val allowed = user.allowedCategories.split(",").map { it.trim().uppercase() }
        if (def.category.name !in allowed && user.role != "ADMIN") {
            val res = CommandExecutionResult(
                commandName = def.name,
                category = def.category,
                outputText = "Permission denied: your account does not have access to ${def.category.title} commands.",
                success = false,
                executionTimeMs = System.currentTimeMillis() - start
            )
            saveHistory(user.id, trimmed, res)
            return res
        }

        if (def.requiresArgs && args.isBlank()) {
            val res = CommandExecutionResult(
                commandName = def.name,
                category = def.category,
                outputText = "Missing argument.\nUsage: ${def.usage}\nExample: ${def.example}",
                success = false,
                executionTimeMs = System.currentTimeMillis() - start
            )
            saveHistory(user.id, trimmed, res)
            return res
        }

        val result = when (def.name) {
            "menu" -> CommandExecutionResult(
                commandName = "menu",
                category = CommandCategory.CORE,
                outputText = formatMenu(activePrefix, args.takeIf { it.isNotBlank() }),
                success = true,
                executionTimeMs = 0L
            )
            "alive" -> CommandExecutionResult(
                commandName = "alive",
                category = CommandCategory.CORE,
                outputText = buildString {
                    appendLine("NINJA X MD — ONLINE & OPERATIONAL")
                    appendLine("──────────────────────────────")
                    appendLine("• App Version: v${BuildConfig.VERSION_NAME} (Target ${config.latestVersion})")
                    appendLine("• Operator: ${user.username} [${user.role}]")
                    appendLine("• Active Prefix: $activePrefix")
                    appendLine("• Gemini Engine: ${config.defaultGeminiModel} (Fallback: ${config.fallbackGeminiModel})")
                    appendLine("• Mode: Standalone Android (Zero WhatsApp Bridge)")
                },
                success = true,
                executionTimeMs = 0L
            )
            "ping" -> {
                val dbStart = System.nanoTime()
                appConfigDao.getConfig()
                val dbMs = ((System.nanoTime() - dbStart) / 1_000_000.0)
                CommandExecutionResult(
                    commandName = "ping",
                    category = CommandCategory.CORE,
                    outputText = "PONG! Command engine + Room DB latency: ${"%.2f".format(dbMs)} ms",
                    success = true,
                    executionTimeMs = 0L
                )
            }
            "owner" -> CommandExecutionResult(
                commandName = "owner",
                category = CommandCategory.CORE,
                outputText = "Owner / Maintainer: ${config.ownerName}\nBrand: ${config.botName}\nRelease Repo: ${config.githubRepo}\nLogo Tag: ${config.logoTag}",
                success = true,
                executionTimeMs = 0L
            )
            "help" -> {
                val target = args.takeIf { it.isNotBlank() }?.let { CommandRegistry.findCommand(it.removePrefix(activePrefix)) }
                val text = if (target != null) {
                    "Command: $activePrefix${target.name}\nAliases: ${target.aliases.joinToString(", ").ifEmpty { "None" }}\nCategory: ${target.category.title}\nDescription: ${target.description}\nUsage: ${target.usage}\nExample: ${target.example}"
                } else {
                    "NINJA X MD Command Help\nType $activePrefix<command> to execute.\nUse ${activePrefix}menu to browse categories or ${activePrefix}help <command> for details.\nTip: Note that WhatsApp group/channel/newsletter bot commands were removed so NINJA X MD runs cleanly as an independent Android app."
                }
                CommandExecutionResult("help", CommandCategory.CORE, text, true, 0L)
            }
            "settings" -> CommandExecutionResult(
                commandName = "settings",
                category = CommandCategory.CORE,
                outputText = "Bot Name: ${config.botName}\nPrefix: ${config.commandPrefix}\nDefault Gemini Model: ${config.defaultGeminiModel}\nAI Enabled: ${config.aiEnabled}\nCommands Enabled: ${config.commandsEnabled}\nMedia Tools Enabled: ${config.mediaToolsEnabled}\nGitHub Update Repo: ${config.githubRepo}",
                success = true,
                executionTimeMs = 0L
            )
            "prefix" -> {
                if (args.isBlank()) {
                    CommandExecutionResult("prefix", CommandCategory.CORE, "Current prefix is '$activePrefix'. Usage: ${activePrefix}prefix <symbol>", true, 0L)
                } else {
                    val newPrefix = args.take(2)
                    appConfigDao.upsertConfig(config.copy(commandPrefix = newPrefix))
                    CommandExecutionResult("prefix", CommandCategory.CORE, "Command prefix updated to '$newPrefix'.", true, 0L)
                }
            }
            "emojis" -> {
                if (args.isBlank()) {
                    CommandExecutionResult("emojis", CommandCategory.CORE, "Active Cyber Emojis: ${config.favoriteEmojis}", true, 0L)
                } else {
                    appConfigDao.upsertConfig(config.copy(favoriteEmojis = args))
                    CommandExecutionResult("emojis", CommandCategory.CORE, "Updated Cyber Emojis: $args", true, 0L)
                }
            }
            "setlogo" -> {
                if (args.isBlank()) {
                    CommandExecutionResult("setlogo", CommandCategory.CORE, "Current Logo Tag: ${config.logoTag}", true, 0L)
                } else {
                    appConfigDao.upsertConfig(config.copy(logoTag = args.take(24)))
                    CommandExecutionResult("setlogo", CommandCategory.CORE, "Dashboard Logo Tag set to '${args.take(24)}'.", true, 0L)
                }
            }
            "setbotname" -> {
                if (args.isBlank()) {
                    CommandExecutionResult("setbotname", CommandCategory.CORE, "Current App Display Name: ${config.botName}", true, 0L)
                } else {
                    appConfigDao.upsertConfig(config.copy(botName = args.take(30)))
                    CommandExecutionResult("setbotname", CommandCategory.CORE, "Assistant title updated to '${args.take(30)}'.", true, 0L)
                }
            }

            // AI COMMANDS
            "ai", "sinhala", "translate", "code", "debug" -> {
                if (!config.aiEnabled) {
                    CommandExecutionResult(def.name, CommandCategory.AI, "Gemini AI is currently disabled by administrator.", false, 0L)
                } else {
                    val mode = when (def.name) {
                        "sinhala" -> AiMode.SINHALA
                        "translate" -> AiMode.TRANSLATOR
                        "code" -> AiMode.CODE_GEN
                        "debug" -> AiMode.ERROR_DEBUG
                        else -> AiMode.CHAT
                    }
                    val aiRes = geminiService.generateOnce(mode, config.defaultGeminiModel, args)
                    aiRes.fold(
                        onSuccess = { (text, modelUsed) ->
                            usageStatDao.insert(UsageStatEntity(userId = user.id, featureType = "AI_CHAT", modelOrDetail = modelUsed, success = true))
                            CommandExecutionResult(def.name, CommandCategory.AI, "[$modelUsed]\n$text", true, 0L)
                        },
                        onFailure = { err ->
                            usageStatDao.insert(UsageStatEntity(userId = user.id, featureType = "AI_CHAT", modelOrDetail = config.defaultGeminiModel, success = false))
                            CommandExecutionResult(def.name, CommandCategory.AI, "AI Error: ${err.message}", false, 0L)
                        }
                    )
                }
            }

            // MUSIC COMMANDS
            "song" -> {
                try {
                    val response = NetworkModule.itunesApi.searchMusic(term = args, limit = 5)
                    if (response.results.isEmpty()) {
                        CommandExecutionResult("song", CommandCategory.MUSIC, "No tracks found on iTunes Music for \"$args\".", false, 0L)
                    } else {
                        val summary = buildString {
                            appendLine("Found ${response.results.size} track(s) for \"$args\":")
                            response.results.forEachIndexed { idx, track ->
                                appendLine("${idx + 1}. ${track.trackName ?: "Unknown"} — ${track.artistName ?: "Unknown"} (${track.collectionName ?: "Single"})")
                            }
                            appendLine("\nTap Preview or Download below, or open Song Tools for full playback.")
                        }
                        usageStatDao.insert(UsageStatEntity(userId = user.id, featureType = "MUSIC", modelOrDetail = args, success = true))
                        CommandExecutionResult("song", CommandCategory.MUSIC, summary, true, 0L, attachedTracks = response.results)
                    }
                } catch (e: Exception) {
                    CommandExecutionResult("song", CommandCategory.MUSIC, "Music search failed: ${e.localizedMessage ?: "Network error"}", false, 0L)
                }
            }

            // VIDEO & SOCIAL
            "youtube" -> {
                val isUrl = args.contains("youtube.com") || args.contains("youtu.be")
                if (isUrl) {
                    try {
                        val oembed = NetworkModule.youTubeOEmbedApi.getVideoInfo(args)
                        usageStatDao.insert(UsageStatEntity(userId = user.id, featureType = "VIDEO", modelOrDetail = "oEmbed", success = true))
                        CommandExecutionResult(
                            commandName = cmdToken,
                            category = CommandCategory.VIDEO,
                            outputText = "YouTube Video Metadata:\n• Title: ${oembed.title}\n• Channel: ${oembed.authorName}\n• Thumbnail: ${oembed.thumbnailUrl}\n\nNote: Direct copyrighted video stream ripping is not bundled to comply with YouTube & Google Play Terms. You can open the video in YouTube or inspect metadata in Video Tools.",
                            success = true,
                            executionTimeMs = 0L,
                            suggestedActionUrl = args
                        )
                    } catch (e: Exception) {
                        CommandExecutionResult(cmdToken, CommandCategory.VIDEO, "Failed to fetch YouTube metadata: ${e.localizedMessage}", false, 0L)
                    }
                } else {
                    val encoded = URLEncoder.encode(args, "UTF-8")
                    val searchUrl = "https://www.youtube.com/results?search_query=$encoded"
                    CommandExecutionResult(
                        commandName = cmdToken,
                        category = CommandCategory.VIDEO,
                        outputText = "Prepared YouTube search for \"$args\".\nURL: $searchUrl\nTap Open Link below to view results.",
                        success = true,
                        executionTimeMs = 0L,
                        suggestedActionUrl = searchUrl
                    )
                }
            }
            "tt", "fb", "mediafire" -> {
                if (!args.startsWith("http://") && !args.startsWith("https://")) {
                    CommandExecutionResult(cmdToken, CommandCategory.VIDEO, "Please provide a valid http(s) URL.", false, 0L)
                } else {
                    val probe = NetworkModule.probeUrlMetadata(args)
                    probe.fold(
                        onSuccess = { info ->
                            val sizeStr = if (info.contentLength > 0) "${info.contentLength / 1024} KB" else "Unknown"
                            val note = if (info.isDirectDownloadable) {
                                "Direct file detected! You can download this URL in the Download Manager."
                            } else {
                                "Web page/DRM-protected media link detected. Third-party social platforms restrict unauthenticated direct video extraction; metadata has been inspected safely."
                            }
                            CommandExecutionResult(
                                commandName = cmdToken,
                                category = CommandCategory.VIDEO,
                                outputText = "Link Inspection (${info.statusCode}):\n• Title: ${info.title ?: "N/A"}\n• Content-Type: ${info.contentType}\n• Size: $sizeStr\n• Note: $note",
                                success = true,
                                executionTimeMs = 0L,
                                suggestedActionUrl = if (info.isDirectDownloadable) info.url else null
                            )
                        },
                        onFailure = { err ->
                            CommandExecutionResult(cmdToken, CommandCategory.VIDEO, "URL probe failed: ${err.localizedMessage}", false, 0L)
                        }
                    )
                }
            }

            // LOOKUP COMMANDS
            "apk", "cartoon", "cinesubz" -> {
                val prompt = when (def.name) {
                    "apk" -> "Provide official app details, developer, key features, and safe official store/GitHub source info (no unofficial APK piracy links) for: $args"
                    "cartoon" -> "Provide animated series/cartoon overview, creators, release years, episode structure, and genres for: $args"
                    else -> "Provide movie/cinema overview, cast, director, release year, genre, and spoiler-free synopsis for: $args"
                }
                val aiRes = geminiService.generateOnce(AiMode.SMART_SEARCH, config.defaultGeminiModel, prompt)
                aiRes.fold(
                    onSuccess = { (text, modelUsed) ->
                        CommandExecutionResult(def.name, CommandCategory.TOOLS, "[$modelUsed]\n$text", true, 0L)
                    },
                    onFailure = { err ->
                        CommandExecutionResult(def.name, CommandCategory.TOOLS, "Lookup failed: ${err.message}", false, 0L)
                    }
                )
            }

            else -> CommandExecutionResult(def.name, def.category, "Command executed.", true, 0L)
        }

        val elapsed = System.currentTimeMillis() - start
        val finalRes = result.copy(executionTimeMs = elapsed)
        saveHistory(user.id, trimmed, finalRes)
        usageStatDao.insert(
            UsageStatEntity(
                userId = user.id,
                featureType = "COMMAND",
                modelOrDetail = finalRes.commandName,
                success = finalRes.success
            )
        )
        return finalRes
    }

    private suspend fun saveHistory(userId: Long, input: String, result: CommandExecutionResult) {
        commandHistoryDao.insert(
            CommandHistoryEntity(
                userId = userId,
                commandInput = input,
                commandName = result.commandName,
                category = result.category.title,
                outputText = result.outputText,
                success = result.success,
                executionTimeMs = result.executionTimeMs
            )
        )
    }

    private fun formatMenu(prefix: String, filterCategory: String?): String {
        val grouped = CommandRegistry.commands.groupBy { it.category }
        return buildString {
            appendLine("⚡ NINJA X MD COMMAND DIRECTORY ⚡")
            grouped.forEach { (category, list) ->
                if (filterCategory == null || category.name.equals(filterCategory, ignoreCase = true) || category.title.contains(filterCategory, ignoreCase = true)) {
                    appendLine("\n[ ${category.title} ]")
                    list.forEach { cmd ->
                        val aliasText = if (cmd.aliases.isNotEmpty()) " (${cmd.aliases.joinToString(", ") { "$prefix$it" }})" else ""
                        appendLine("• $prefix${cmd.name}$aliasText — ${cmd.description}")
                    }
                }
            }
        }
    }
}
