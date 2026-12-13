package com.autospace.app

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

internal enum class CheckoutDocument(val path: String, val urlSetting: String, val textSetting: String, val title: String) {
    Terms("/legal/terms", "PAYMENT_TERMS_URL", "PAYMENT_TERMS_TEXT", "Condiciones de compra"),
    Privacy("/legal/privacy", "PAYMENT_PRIVACY_URL", "PAYMENT_PRIVACY_TEXT", "Política de privacidad")
}

internal fun checkoutDocumentText(value: String): String? =
    value.trim().takeIf { it.isNotBlank() && "[[" !in it && "]]" !in it }

internal fun checkoutDocumentUrl(document: CheckoutDocument, setting: (String) -> String = ::readSetting): String? {
    httpsUrl(setting(document.urlSetting))?.let { return it }
    if (checkoutDocumentText(setting(document.textSetting)) == null) return null
    val base = httpsUrl(setting("PUBLIC_API_URL"))?.trimEnd('/') ?: "https://autospace-hv2r.onrender.com"
    return base + document.path
}

internal fun Route.checkoutDocumentRoutes(setting: (String) -> String = ::readSetting) {
    for (document in CheckoutDocument.entries) {
        get(document.path) {
            val text = checkoutDocumentText(setting(document.textSetting))
                ?: return@get call.respond(HttpStatusCode.NotFound)
            call.response.header(HttpHeaders.CacheControl, "no-cache")
            call.response.header("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; frame-ancestors 'none'; base-uri 'none'")
            call.respondText(
                """
                <!doctype html>
                <html lang="es">
                <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <title>${document.title} · AutoSpace</title>
                <style>
                :root{color-scheme:dark;background:#10152b;color:#f2f4ff;font:16px/1.65 system-ui,sans-serif}
                main{max-width:48rem;margin:auto;padding:2rem 1.25rem}
                h1{line-height:1.2}.brand{color:#ffd35c;font-weight:700}
                .content{white-space:pre-wrap;overflow-wrap:anywhere}
                </style>
                </head>
                <body><main>
                <p class="brand">AutoSpace</p><h1>${document.title}</h1>
                <div class="content">${escapeDocumentText(text)}</div>
                </main></body></html>
                """.trimIndent(),
                ContentType.Text.Html
            )
        }
    }
}

private fun escapeDocumentText(text: String): String =
    text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
