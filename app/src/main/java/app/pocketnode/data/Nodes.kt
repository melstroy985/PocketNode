package app.pocketnode.data

/** Один запускаемый сервис. port = 0 означает «порта нет, статус не проверить». */
data class NodeItem(
    val id: String,
    val title: String,
    val hint: String,
    val port: Int,
    val canDeploy: Boolean,
)

val NODE_ITEMS = listOf(
    NodeItem("mc", "Minecraft", "Paper · порт 25565", 25565, canDeploy = false),
    NodeItem("web", "Сайт", "порт 8080", 8080, canDeploy = true),
    NodeItem("bot", "Telegram-бот", "python / node", 0, canDeploy = true),
)
