package app.pocketnode.core

import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Net {
    /** Дешёвая проверка «сервис жив»: один короткий TCP-коннект на localhost. */
    suspend fun isOpen(port: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", port), 300) }
            true
        } catch (_: Exception) {
            false
        }
    }
}
