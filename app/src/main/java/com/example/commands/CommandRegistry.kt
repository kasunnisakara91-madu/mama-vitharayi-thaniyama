package com.example.commands

enum class CommandCategory(val title: String) {
    CORE("Core System"),
    AI("Gemini AI"),
    MUSIC("Music & Audio"),
    VIDEO("Video & Social"),
    TOOLS("Lookup & Tools")
}

data class CommandDefinition(
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: CommandCategory,
    val description: String,
    val usage: String,
    val example: String,
    val requiresArgs: Boolean = false
)

object CommandRegistry {
    val commands: List<CommandDefinition> = listOf(
        // CORE
        CommandDefinition(
            name = "menu",
            category = CommandCategory.CORE,
            description = "Displays the full interactive NINJA X MD command directory grouped by category.",
            usage = ".menu [category]",
            example = ".menu ai"
        ),
        CommandDefinition(
            name = "alive",
            category = CommandCategory.CORE,
            description = "Checks system health, active Gemini model, app version, and local DB status.",
            usage = ".alive",
            example = ".alive"
        ),
        CommandDefinition(
            name = "ping",
            category = CommandCategory.CORE,
            description = "Measures real command engine and database round-trip latency in milliseconds.",
            usage = ".ping",
            example = ".ping"
        ),
        CommandDefinition(
            name = "owner",
            category = CommandCategory.CORE,
            description = "Shows the configured NINJA X MD owner, build profile, and project info.",
            usage = ".owner",
            example = ".owner"
        ),
        CommandDefinition(
            name = "help",
            category = CommandCategory.CORE,
            description = "Shows detailed usage help for any command or lists quick tips.",
            usage = ".help [command]",
            example = ".help song"
        ),
        CommandDefinition(
            name = "settings",
            category = CommandCategory.CORE,
            description = "Displays active app settings (prefix, bot name, Gemini model, update repo).",
            usage = ".settings",
            example = ".settings"
        ),
        CommandDefinition(
            name = "prefix",
            category = CommandCategory.CORE,
            description = "Views or updates your command prefix (default is '.').",
            usage = ".prefix [symbol]",
            example = ".prefix !"
        ),
        CommandDefinition(
            name = "emojis",
            category = CommandCategory.CORE,
            description = "Lists or updates your configured quick-reaction cyber emoji set.",
            usage = ".emojis [comma-separated]",
            example = ".emojis ⚡,🥷,🔮,🚀"
        ),
        CommandDefinition(
            name = "setlogo",
            category = CommandCategory.CORE,
            description = "Updates the active dashboard badge/logo tag for your profile.",
            usage = ".setlogo <tag>",
            example = ".setlogo NX-PRO"
        ),
        CommandDefinition(
            name = "setbotname",
            category = CommandCategory.CORE,
            description = "Customizes the assistant display title on your dashboard.",
            usage = ".setbotname <name>",
            example = ".setbotname NINJA CYBER"
        ),

        // AI
        CommandDefinition(
            name = "ai",
            category = CommandCategory.AI,
            description = "Queries Google Gemini (via Firebase AI Logic) directly from the terminal.",
            usage = ".ai <prompt>",
            example = ".ai Explain JWT refresh tokens in Node.js",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "sinhala",
            category = CommandCategory.AI,
            description = "Queries Gemini in fluent Sinhala Unicode (සිංහල).",
            usage = ".sinhala <prompt>",
            example = ".sinhala කෘත්‍රිම බුද්ධිය ගැන කෙටියෙන් පැහැදිලි කරන්න",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "translate",
            category = CommandCategory.AI,
            description = "Translates text accurately using Gemini AI.",
            usage = ".translate <text>",
            example = ".translate Welcome to NINJA X MD into Sinhala",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "code",
            category = CommandCategory.AI,
            description = "Generates clean code snippets using Gemini AI.",
            usage = ".code <task>",
            example = ".code Kotlin Flow debounce search",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "debug",
            category = CommandCategory.AI,
            description = "Analyzes an error message or stack trace with Gemini AI.",
            usage = ".debug <error>",
            example = ".debug NullPointerException on RecyclerView adapter",
            requiresArgs = true
        ),

        // MUSIC
        CommandDefinition(
            name = "song",
            aliases = listOf("play", "audio", "ytmp3"),
            category = CommandCategory.MUSIC,
            description = "Searches real tracks via iTunes Music API with artist info, artwork, and 30s audio preview.",
            usage = ".song <track or artist>",
            example = ".song Alan Walker Faded",
            requiresArgs = true
        ),

        // VIDEO & SOCIAL
        CommandDefinition(
            name = "youtube",
            aliases = listOf("yt", "ytdl", "video", "mp4"),
            category = CommandCategory.VIDEO,
            description = "Inspects real YouTube video metadata (title, channel, thumbnail) via YouTube oEmbed or prepares search.",
            usage = ".youtube <url or query>",
            example = ".youtube https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "tt",
            aliases = listOf("tiktokdl"),
            category = CommandCategory.VIDEO,
            description = "Probes a TikTok URL for accessible OpenGraph metadata and explains standalone DRM limits.",
            usage = ".tt <tiktok_url>",
            example = ".tt https://www.tiktok.com/@tiktok/video/7106594312292453675",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "fb",
            aliases = listOf("fbdl"),
            category = CommandCategory.VIDEO,
            description = "Probes a Facebook public link for OpenGraph metadata and checks direct stream availability.",
            usage = ".fb <facebook_url>",
            example = ".fb https://www.facebook.com/watch/?v=123456",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "mediafire",
            aliases = listOf("mf"),
            category = CommandCategory.VIDEO,
            description = "Inspects a MediaFire or direct file URL for headers, file type, and size.",
            usage = ".mediafire <url>",
            example = ".mediafire https://www.mediafire.com/file/example",
            requiresArgs = true
        ),

        // LOOKUP & TOOLS
        CommandDefinition(
            name = "apk",
            category = CommandCategory.TOOLS,
            description = "Provides safe official package/app info via Gemini AI (does not sideload unverified APKs).",
            usage = ".apk <app name>",
            example = ".apk Termux",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "cartoon",
            category = CommandCategory.TOOLS,
            description = "Searches animated series info, episodes, and ratings via Gemini AI.",
            usage = ".cartoon <title>",
            example = ".cartoon Arcane",
            requiresArgs = true
        ),
        CommandDefinition(
            name = "cinesubz",
            category = CommandCategory.TOOLS,
            description = "Looks up cinema synopsis, cast, and release info via Gemini AI (no pirated scraping).",
            usage = ".cinesubz <movie title>",
            example = ".cinesubz Interstellar",
            requiresArgs = true
        )
    )

    fun findCommand(rawName: String): CommandDefinition? {
        val key = rawName.trim().lowercase()
        return commands.firstOrNull { cmd ->
            cmd.name == key || key in cmd.aliases
        }
    }

    fun allNamesAndAliases(): List<String> = buildList {
        commands.forEach { cmd ->
            add(cmd.name)
            addAll(cmd.aliases)
        }
    }
}
