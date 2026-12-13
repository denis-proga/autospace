package com.autospace.app

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.batchInsert
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.insertIgnore
import org.jetbrains.exposed.sql.max
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

private const val IMAGE_LIMIT = 256 * 1024
private const val IMAGE_PREFIX = "upload:"
private const val PUBLISH_LOCK = "publish-test-lock"
private const val EDITOR_SESSION_MS = 12 * 60 * 60 * 1000L
private val editorKeyFormat = Regex("[0-9a-f]{64}")
private val editorLanguages = setOf("es", "en", "de", "uk", "ru")

internal object TestDrafts : Table("test_drafts") {
    val id = integer("id").autoIncrement()
    val title = varchar("title", 100)
    val content = text("content")
    val revision = integer("revision").default(1)
    val testNumber = integer("test_number").nullable().uniqueIndex()
    override val primaryKey = PrimaryKey(id)
}

internal object TestImages : Table("test_images") {
    val id = uuid("id")
    val mediaType = varchar("media_type", 16)
    val content = binary("content", IMAGE_LIMIT)
    override val primaryKey = PrimaryKey(id)
}

@Serializable
internal data class CatalogTest(val number: Int, val title: String?)

@Serializable
internal data class EditorText(
    val question: String = "",
    val options: List<String> = emptyList(),
    val explanation: String = ""
)

@Serializable
internal data class EditorQuestion(
    val translations: Map<String, EditorText> = emptyMap(),
    val correct: Int = 0,
    val imageId: String? = null
)

@Serializable
internal data class EditorDraft(
    val title: String = "",
    val questions: List<EditorQuestion> = emptyList(),
    val revision: Int = 0
)

@Serializable
internal data class DraftRecord(val id: Int, val draft: EditorDraft, val testNumber: Int? = null)

@Serializable
internal data class DraftSummary(val id: Int, val title: String, val testNumber: Int? = null)

@Serializable
private data class UploadImage(val base64: String)

@Serializable
private data class UploadedImage(val id: String)

@Serializable
private data class OwnerLogin(val accessKey: String)

@Serializable
private data class OwnerLoginResponse(val token: String)

private data class EditorSession(val token: String, val expiresAt: Long) {
    fun matches(authorization: String?): Boolean =
        System.currentTimeMillis() < expiresAt && authorization == "Bearer $token"
}

internal fun decodeEditorText(json: String, language: String): EditorText {
    val texts = Json.decodeFromString<Map<String, EditorText>>(json)
    return texts[language] ?: texts.getValue("es")
}

internal fun testImageUrl(filename: String, legacyBase: String): String = when {
    filename.isBlank() -> ""
    filename.startsWith(IMAGE_PREFIX) ->
        (httpsUrl(readSetting("PUBLIC_API_URL"))?.trimEnd('/') ?: "https://autospace-hv2r.onrender.com") +
            "/test-images/" + filename.removePrefix(IMAGE_PREFIX)
    else -> legacyBase + filename
}

private fun ResultRow.toDraft(): DraftRecord = DraftRecord(
    this[TestDrafts.id],
    Json.decodeFromString<EditorDraft>(this[TestDrafts.content]).copy(revision = this[TestDrafts.revision]),
    this[TestDrafts.testNumber]
)

private fun EditorDraft.validStructure(): Boolean =
    title.length <= 100 && questions.size <= 30 && questions.all { question ->
        question.correct in 0..3 && question.translations.keys.all { it in editorLanguages } &&
            question.translations.values.all { text ->
                text.question.length <= 2000 && text.explanation.length <= 4000 &&
                    text.options.size <= 4 && text.options.all { it.length <= 500 }
            } && (question.imageId == null || question.imageId.toUuid() != null)
    }

private fun EditorDraft.readyToPublish(): Boolean =
    title.isNotBlank() && questions.size == 30 && questions.all { question ->
        val original = question.translations["es"]
        original != null && original.options.size == 3 && question.correct < 3 &&
            question.translations.values.all {
                it.question.isNotBlank() && it.explanation.isNotBlank() &&
                    it.options.size == original.options.size && it.options.all(String::isNotBlank)
            }
    }

private fun String.toUuid(): UUID? = runCatching { UUID.fromString(this) }.getOrNull()

private suspend fun ApplicationCall.editorAccess(session: EditorSession?): Boolean {
    response.header(HttpHeaders.CacheControl, "no-store")
    if (session?.matches(request.header(HttpHeaders.Authorization)) == true) return true
    respond(HttpStatusCode.Unauthorized)
    return false
}

private suspend fun ApplicationCall.editorAsset(name: String, contentType: ContentType) {
    response.header(HttpHeaders.CacheControl, "no-store")
    response.header("Content-Security-Policy", "default-src 'self'; img-src 'self' blob:; object-src 'none'; base-uri 'none'; frame-ancestors 'none'")
    val content = TestDrafts::class.java.getResourceAsStream("/editor/$name")?.bufferedReader()?.use { it.readText() }
    if (content == null) respond(HttpStatusCode.NotFound) else respondText(content, contentType)
}

private suspend fun ApplicationCall.serveImage(public: Boolean) {
    val id = parameters["id"]?.toUuid() ?: return respond(HttpStatusCode.NotFound)
    val image = transaction {
        if (public && !Questions.select(Questions.id).where { Questions.imageFilename eq "$IMAGE_PREFIX$id" }.any()) {
            return@transaction null
        }
        TestImages.selectAll().where { TestImages.id eq id }.singleOrNull()
            ?.let { it[TestImages.content] to ContentType.parse(it[TestImages.mediaType]) }
    } ?: return respond(HttpStatusCode.NotFound)
    response.header("X-Content-Type-Options", "nosniff")
    if (public) response.header(HttpHeaders.CacheControl, "public, max-age=86400")
    respondBytes(image.first, image.second)
}

internal fun Route.testEditorRoutes(ownerKey: () -> String = { readSetting("EDITOR_OWNER_KEY") }) {
    val session = AtomicReference<EditorSession?>()
    get("/test-images/{id}") { call.serveImage(public = true) }

    route("/editor") {
        get { call.editorAsset("index.html", ContentType.Text.Html) }
        get("/app.css") { call.editorAsset("app.css", ContentType.Text.CSS) }
        get("/app.js") { call.editorAsset("app.js", ContentType.Application.JavaScript) }

        post("/api/session") {
            call.response.header(HttpHeaders.CacheControl, "no-store")
            val configuredKey = ownerKey()
            if (!editorKeyFormat.matches(configuredKey)) {
                return@post call.respond(HttpStatusCode.ServiceUnavailable)
            }
            if (!RateLimiter.allow("editor-login:${call.clientIp()}", 10, 10 * 60_000L)) {
                return@post call.respond(HttpStatusCode.TooManyRequests)
            }
            val suppliedKey = call.receive<OwnerLogin>().accessKey
            if (!editorKeyFormat.matches(suppliedKey) ||
                !MessageDigest.isEqual(configuredKey.encodeToByteArray(), suppliedKey.encodeToByteArray())
            ) {
                return@post call.respond(HttpStatusCode.Unauthorized)
            }
            val newSession = EditorSession("editor-${UUID.randomUUID()}", System.currentTimeMillis() + EDITOR_SESSION_MS)
            session.set(newSession)
            call.respond(OwnerLoginResponse(newSession.token))
        }
        post("/api/logout") {
            val current = session.get()
            if (!call.editorAccess(current)) return@post
            session.compareAndSet(current, null)
            call.respond(HttpStatusCode.NoContent)
        }

        get("/api/drafts") {
            if (!call.editorAccess(session.get())) return@get
            call.respond(transaction {
                TestDrafts.select(TestDrafts.id, TestDrafts.title, TestDrafts.testNumber).orderBy(TestDrafts.id)
                    .map { DraftSummary(it[TestDrafts.id], it[TestDrafts.title], it[TestDrafts.testNumber]) }
            })
        }
        get("/api/drafts/{id}") {
            if (!call.editorAccess(session.get())) return@get
            val id = call.parameters["id"]?.toIntOrNull() ?: return@get call.respond(HttpStatusCode.NotFound)
            val draft = transaction { TestDrafts.selectAll().where { TestDrafts.id eq id }.singleOrNull()?.toDraft() }
            if (draft == null) call.respond(HttpStatusCode.NotFound) else call.respond(draft)
        }
        post("/api/drafts") {
            if (!call.editorAccess(session.get())) return@post
            val request = call.receive<EditorDraft>()
            if (!request.validStructure()) return@post call.respond(HttpStatusCode.BadRequest)
            val saved = transaction {
                val id = TestDrafts.insert {
                    it[title] = request.title.trim()
                    it[content] = Json.encodeToString(request)
                } get TestDrafts.id
                DraftRecord(id, request.copy(revision = 1))
            }
            call.respond(HttpStatusCode.Created, saved)
        }
        put("/api/drafts/{id}") {
            if (!call.editorAccess(session.get())) return@put
            val id = call.parameters["id"]?.toIntOrNull() ?: return@put call.respond(HttpStatusCode.NotFound)
            val request = call.receive<EditorDraft>()
            if (!request.validStructure()) return@put call.respond(HttpStatusCode.BadRequest)
            val saved = transaction {
                val current = TestDrafts.selectAll().where { TestDrafts.id eq id }.forUpdate().singleOrNull()
                    ?: return@transaction null
                if (current[TestDrafts.testNumber] != null || current[TestDrafts.revision] != request.revision) {
                    return@transaction null
                }
                val nextRevision = request.revision + 1
                TestDrafts.update({ TestDrafts.id eq id }) {
                    it[title] = request.title.trim()
                    it[content] = Json.encodeToString(request)
                    it[revision] = nextRevision
                }
                DraftRecord(id, request.copy(revision = nextRevision))
            }
            if (saved == null) call.respond(HttpStatusCode.Conflict) else call.respond(saved)
        }
        post("/api/drafts/{id}/publish") {
            if (!call.editorAccess(session.get())) return@post
            val id = call.parameters["id"]?.toIntOrNull() ?: return@post call.respond(HttpStatusCode.NotFound)
            val expectedRevision = call.request.queryParameters["revision"]?.toIntOrNull()
                ?: return@post call.respond(HttpStatusCode.BadRequest)
            val publication = transaction { publishDraft(id, expectedRevision) }
            if (publication == null) call.respond(HttpStatusCode.Conflict) else call.respond(publication)
        }
        post("/api/images") {
            if (!call.editorAccess(session.get())) return@post
            val request = call.receive<UploadImage>()
            if (request.base64.length > (IMAGE_LIMIT + 2) / 3 * 4) {
                return@post call.respond(HttpStatusCode.PayloadTooLarge)
            }
            val bytes = runCatching { Base64.getDecoder().decode(request.base64) }.getOrNull()
            val mediaType = when {
                bytes == null || bytes.size > IMAGE_LIMIT -> null
                bytes.take(8) == listOf(-119, 80, 78, 71, 13, 10, 26, 10).map(Int::toByte) -> "image/png"
                bytes.take(3) == listOf(-1, -40, -1).map(Int::toByte) -> "image/jpeg"
                else -> null
            }
            if (bytes == null || mediaType == null) return@post call.respond(HttpStatusCode.UnsupportedMediaType)
            val id = UUID.randomUUID()
            transaction {
                TestImages.insert {
                    it[TestImages.id] = id
                    it[TestImages.mediaType] = mediaType
                    it[content] = bytes
                }
            }
            call.respond(HttpStatusCode.Created, UploadedImage(id.toString()))
        }
        get("/api/images/{id}") {
            if (call.editorAccess(session.get())) call.serveImage(public = false)
        }
    }
}

private fun publishDraft(draftId: Int, revision: Int): DraftRecord? {
    val record = TestDrafts.selectAll().where { TestDrafts.id eq draftId }.forUpdate().singleOrNull()?.toDraft()
        ?: return null
    if (record.draft.revision != revision) return null
    if (record.testNumber != null) return record
    val draft = record.draft
    if (!draft.readyToPublish() || draft.questions.any {
            val id = it.imageId?.toUuid()
            id != null && !TestImages.select(TestImages.id).where { TestImages.id eq id }.any()
        }) return null

    AppSettings.insertIgnore {
        it[key] = PUBLISH_LOCK
        it[value] = ""
        it[updatedAt] = System.currentTimeMillis()
    }
    AppSettings.select(AppSettings.key).where { AppSettings.key eq PUBLISH_LOCK }.forUpdate().single()

    val maximum = Questions.testNumber.max()
    val number = (Questions.select(maximum).single()[maximum] ?: 0) + 1
    Questions.batchInsert(draft.questions, shouldReturnGeneratedValues = false) { question ->
        val es = question.translations.getValue("es")
        this[Questions.testNumber] = number
        this[Questions.questionKey] = "editor-$draftId-${UUID.randomUUID()}"
        this[Questions.imageFilename] = question.imageId?.let { "$IMAGE_PREFIX$it" }.orEmpty()
        this[Questions.questionText] = es.question
        this[Questions.optionA] = es.options[0]
        this[Questions.optionB] = es.options[1]
        this[Questions.optionC] = es.options[2]
        this[Questions.correctOption] = ('A' + question.correct).toString()
        this[Questions.explanation] = es.explanation
        this[Questions.editorTranslations] = Json.encodeToString(question.translations)
    }
    TestDrafts.update({ TestDrafts.id eq draftId }) { it[testNumber] = number }
    return record.copy(testNumber = number)
}
