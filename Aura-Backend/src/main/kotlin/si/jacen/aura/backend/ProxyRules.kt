package si.jacen.aura.backend

import java.net.URLDecoder
import java.util.Locale

/** 代理转发规则：付费接口黑名单（见根目录 AGENTS.md，禁止修改为放行）。 */
object ProxyRules {

    /**
     * 不在免费订阅范围的接口前缀：热带气旋（台风）、海洋、太阳辐射（辐照）。
     * 辐照有两套路径：旧版 /v7/solar-radiation（由 /v7/solar 覆盖）与现行 /solarradiation/v1。
     */
    private val BLOCKED_PREFIXES = listOf(
        "/v7/tropical",
        "/v7/ocean",
        "/v7/solar",
        "/solarradiation",
    )

    fun isBlocked(path: String): Boolean {
        // 编码非法的路径无法判断指向哪里，一律拦截
        val normalized = normalize(path) ?: return true
        return BLOCKED_PREFIXES.any { normalized.startsWith(it) }
    }

    /**
     * 仅用于黑名单匹配（转发仍用原始路径）：百分号解码（含多重编码）、反斜杠转正斜杠、
     * 折叠重复斜杠、消解 . 与 .. 段、去掉 ; 参数、转小写，避免上游归一化后命中付费接口。
     */
    private fun normalize(path: String): String? {
        var decoded = path
        repeat(MAX_DECODE_ROUNDS) {
            val next = runCatching { URLDecoder.decode(decoded, Charsets.UTF_8) }.getOrNull() ?: return null
            if (next == decoded) return collapse(decoded)
            decoded = next
        }
        return null
    }

    private fun collapse(path: String): String {
        val segments = ArrayDeque<String>()
        path.replace('\\', '/').split('/').forEach { raw ->
            when (val segment = raw.substringBefore(';')) {
                "", "." -> Unit
                ".." -> segments.removeLastOrNull()
                else -> segments.addLast(segment)
            }
        }
        return segments.joinToString("/", prefix = "/").lowercase(Locale.ROOT)
    }

    private const val MAX_DECODE_ROUNDS = 5
}
