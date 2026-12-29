package io.github.esnihil.qloq.web.routes

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.server.response.header
import io.ktor.server.response.respondOutputStream
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.route
import io.github.esnihil.qloq.R
import io.github.esnihil.qloq.utils.QLOQ_MARK_ICON
import io.github.esnihil.qloq.utils.computeAIIconByName
import io.github.esnihil.qloq.web.BadRequestException

fun Route.aiIconRoutes(context: Context) {
    route("/ai-icon") {
        get {
            val name = call.request.queryParameters["name"]?.trim()
                ?: throw BadRequestException("Missing name")
            if (name.isEmpty()) {
                throw BadRequestException("Missing name")
            }

            val iconPath = computeAIIconByName(name)
            if (iconPath == QLOQ_MARK_ICON) {
                runCatching {
                    val bitmap = BitmapFactory.decodeResource(
                        context.resources,
                        R.drawable.ic_qloq_mark_light,
                    ) ?: error("Failed to decode ic_qloq_mark_light")
                    call.response.header(HttpHeaders.CacheControl, "public, max-age=86400")
                    call.response.header(HttpHeaders.ContentType, ContentType.Image.PNG.toString())
                    call.respondOutputStream {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, this)
                    }
                }.onSuccess {
                    return@get
                }
            } else if (iconPath != null) {
                val assetPath = "icons/$iconPath"
                runCatching {
                    context.assets.open(assetPath).use { input ->
                        call.response.header(HttpHeaders.CacheControl, "public, max-age=86400")
                        call.response.header(HttpHeaders.ContentType, resolveContentType(iconPath).toString())
                        call.respondOutputStream {
                            input.copyTo(this)
                        }
                    }
                }.onSuccess {
                    return@get
                }
            }

            call.response.header(HttpHeaders.CacheControl, "public, max-age=3600")
            call.respondText(
                text = buildFallbackSvg(name),
                contentType = ContentType.Image.SVG,
            )
        }
    }
}

private fun resolveContentType(path: String): ContentType {
    return when (path.substringAfterLast('.').lowercase()) {
        "svg" -> ContentType.Image.SVG
        "png" -> ContentType.Image.PNG
        "jpg", "jpeg" -> ContentType.Image.JPEG
        "webp" -> ContentType("image", "webp")
        else -> ContentType.Application.OctetStream
    }
}

private fun buildFallbackSvg(name: String): String {
    val text = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    val escapedText = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    return """
        <svg xmlns="http://www.w3.org/2000/svg" width="64" height="64" viewBox="0 0 64 64">
          <rect x="0" y="0" width="64" height="64" rx="32" fill="#E9EAEE"/>
          <text x="32" y="36" font-family="system-ui, sans-serif" font-size="24" font-weight="600" text-anchor="middle" fill="#4E5969">$escapedText</text>
        </svg>
    """.trimIndent()
}
