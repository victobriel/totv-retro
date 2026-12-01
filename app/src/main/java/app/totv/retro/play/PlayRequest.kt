package app.totv.retro.play

import android.content.Intent

const val ACTION_PLAY = "app.totv.retro.action.PLAY"
const val EXTRA_PLAYED_MS = "playedMs"
const val EXTRA_CONTRACT = "contract"

/** Plugin contract version this app implements (docs/plugins.md of Totv, section 7). Keep in sync with the manifest meta-data. */
const val PLUGIN_CONTRACT = 1

/** Decides what to do with the `contract` extra: absent = 1 (old Totv); higher than [PLUGIN_CONTRACT] or invalid = refuse. */
object ContractGate {
    /** Parses the raw extra (Int, Long or numeric String); null = absent. Returns 0 for a present but unusable value. */
    fun parse(raw: Any?): Int? = when (raw) {
        null -> null
        is Int -> raw
        is Long -> raw.takeIf { it in 0..Int.MAX_VALUE }?.toInt() ?: 0
        is String -> raw.trim().toIntOrNull() ?: 0
        else -> 0
    }

    /** True when the request may be opened by this app. */
    fun accepts(raw: Any?, supported: Int = PLUGIN_CONTRACT): Boolean {
        val v = parse(raw) ?: return true
        return v in 1..supported
    }
}

/** The extras of `app.totv.retro.action.PLAY` (see docs/games-api.md of the Totv server). */
data class PlayRequest(
    val server: String,
    val token: String,
    val itemId: Long,
    val mediaId: Long?,
    val stateId: Long?,
    val title: String,
    val platform: String?,
    val userName: String,
) {
    companion object {
        /** Reads ids that may arrive as Long, Int or String. */
        private fun Intent.longExtra(key: String): Long? {
            val v = extras?.get(key) ?: return null
            return when (v) {
                is Long -> v
                is Int -> v.toLong()
                is String -> v.trim().toLongOrNull()
                else -> null
            }?.takeIf { it > 0 }
        }

        fun from(intent: Intent): PlayRequest? {
            if (intent.action != ACTION_PLAY) return null
            val server = intent.getStringExtra("server")?.takeIf { it.isNotBlank() } ?: return null
            val token = intent.getStringExtra("token")?.takeIf { it.isNotBlank() } ?: return null
            val itemId = intent.longExtra("itemId") ?: return null
            return PlayRequest(
                server = server,
                token = token,
                itemId = itemId,
                mediaId = intent.longExtra("mediaId"),
                stateId = intent.longExtra("stateId"),
                title = intent.getStringExtra("title").orEmpty(),
                platform = intent.getStringExtra("platform")?.takeIf { it.isNotBlank() },
                userName = intent.getStringExtra("userName").orEmpty(),
            )
        }
    }
}
