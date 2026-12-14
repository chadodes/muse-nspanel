package dev.cameronpak.muser1.transport

import org.json.JSONArray
import org.json.JSONObject

/**
 * Structure-only diagnostics for reply payloads (DeskPanel image-display check).
 *
 * Records event names, JSON key paths, value types and lengths. It never
 * records message text, URLs, tokens, or any other string value, except short
 * enum-like values for an allowlist of discriminator keys (type/role/mime…),
 * which is what distinguishes a text content block from an image one.
 */
object PayloadDiagnostics {
    data class Summary(val event: String, val text: String, val mediaFound: Boolean,
        val audioFound: Boolean = false, val audioPaths: List<String> = emptyList())

    private val enumKeys = setOf("type", "role", "kind", "format", "mime_type", "media_type", "event", "event_name")
    private val enumValue = Regex("[A-Za-z0-9][A-Za-z0-9._/+\\-]{0,47}")
    private val mediaHints = listOf(
        "attachment", "image", "photo", "picture", "thumbnail", "media", "video",
        "audio", "mime", "url", "href", "link", "embed", "widget", "card",
        "preview", "base64", "file", "source",
    )
    private val mediaValues = listOf("image", "video", "audio", "attachment", "media", "file", "photo")
    private val audioHints = listOf(
        "audio", "voice", "tts", "speech", "mp3", "wav", "opus", "ogg", "m4a",
        "aac", "flac", "stream", "playback", "sound", "ssml", "modality",
    )
    private val audioValues = listOf("audio", "voice", "speech", "tts", "mp3", "wav", "opus", "ogg")

    fun summarize(event: String, root: JSONObject): Summary {
        var media = false
        val audioPaths = LinkedHashSet<String>()
        fun describe(key: String, value: Any?, depth: Int, path: String): String {
            val lower = key.lowercase()
            if (mediaHints.any { lower.contains(it) }) media = true
            if (audioHints.any { lower.contains(it) }) audioPaths.add(path)
            return when (value) {
                null, JSONObject.NULL -> "null"
                is JSONObject -> {
                    if (depth >= 6) return "obj(${value.length()})"
                    val inner = value.keys().asSequence().sorted().joinToString(", ") { child ->
                        "$child:${describe(child, value.opt(child), depth + 1, "$path.$child")}"
                    }
                    "obj(${value.length()}){$inner}"
                }
                is JSONArray -> {
                    if (depth >= 6) return "arr(${value.length()})"
                    val shapes = LinkedHashSet<String>()
                    for (index in 0 until minOf(value.length(), 16)) {
                        shapes.add(describe(key, value.opt(index), depth + 1, "$path[]"))
                    }
                    "arr(${value.length()})[${shapes.joinToString(" | ")}]"
                }
                is String -> {
                    val shown = if (lower in enumKeys && enumValue.matches(value)) {
                        if (mediaValues.any { value.lowercase().contains(it) }) media = true
                        if (audioValues.any { value.lowercase().contains(it) }) audioPaths.add("$path=$value")
                        "=$value"
                    } else ""
                    "str(${value.length})$shown"
                }
                is Boolean -> "bool($value)"
                is Number -> "num"
                else -> value.javaClass.simpleName.lowercase()
            }
        }
        val body = root.keys().asSequence().sorted().joinToString(", ") { key ->
            "$key:${describe(key, root.opt(key), 0, key)}"
        }
        val text = "event=$event {$body}".let { if (it.length > 1800) it.take(1800) + "…" else it }
        // The user's own voice-note event legitimately references an audio file;
        // only assistant-side (or unknown) events count toward the media verdict.
        val counts = event != "message.user" && event != "ack"
        return Summary(event, text, media && counts, audioPaths.isNotEmpty() && counts,
            if (counts) audioPaths.take(12) else emptyList())
    }

    /** Response-stream structure: path (no query), status, header names, content-type, body size. */
    fun streamSummary(path: String, status: Int, headers: List<Pair<String, String>>, bodyBytes: Int): Summary {
        val cleanPath = path.substringBefore('?')
        val names = headers.map { it.first.lowercase() }.distinct().sorted()
        val contentType = headers.firstOrNull { it.first.equals("content-type", true) }?.second
            ?.takeIf { enumValue.matches(it.substringBefore(';').trim()) }
            ?.substringBefore(';')?.trim()
        val audio = contentType?.lowercase()?.let { ct -> audioValues.any { ct.contains(it) } } == true ||
            audioHints.any { cleanPath.lowercase().contains(it) }
        val media = audio || contentType?.lowercase()?.let { ct -> mediaValues.any { ct.contains(it) } } == true
        val text = "event=stream:$cleanPath status=$status headers=[${names.joinToString(",")}]" +
            " content-type=${contentType ?: "(none)"} bodyBytes=$bodyBytes"
        return Summary("stream:$cleanPath", text, media, audio,
            if (audio) listOf("stream:$cleanPath content-type=${contentType ?: "(none)"}") else emptyList())
    }

    /** Dedupe key: same shape with different string/array lengths is the same structure. */
    fun signature(summary: Summary): String =
        summary.text.replace(Regex("\\((\\d+)\\)"), "(#)")
}
