package app.pocketnode

object Config {
    // Скрипт скачивается из публичного репозитория на GitHub.
    const val SETUP_URL = "https://raw.githubusercontent.com/melstroy985/PocketNode/main/scripts/pn"

    const val SETUP_COMMAND =
        "mkdir -p ~/pocketnode && curl -fsSL $SETUP_URL -o ~/pocketnode/pn && bash ~/pocketnode/pn setup"

    // Имя устройства в сети Tailscale (задаётся в scripts/pn: --hostname).
    const val HOSTNAME = "pocketnode"
}
