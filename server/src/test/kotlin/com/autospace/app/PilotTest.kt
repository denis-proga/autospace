package com.autospace.app

import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.options
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PilotTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private fun database(): Database {
        val db = Database.connect("jdbc:sqlite:${temporary.newFile().absolutePath}", driver = "org.sqlite.JDBC")
        transaction(db) { SchemaUtils.create(Users, Questions, AppSettings, TestDrafts, TestImages, PaymentClaims, ProfilePhotos) }
        return db
    }

    private fun addUser(db: Database, token: String): Int = transaction(db) {
        Users.insert {
            it[firstName] = "Test"
            it[lastName] = "User"
            it[email] = "$token@example.test"
            it[username] = token
            it[passwordHash] = "unused"
            it[licenseStatus] = "DEMO"
            it[sessionToken] = token
        } get Users.id
    }

    @Test
    fun editorRequiresOwnerKeyAndPublishesOnlyCompleteTests() {
        val db = database()
        addUser(db, "student-test-secret")
        val ownerKey = "ab".repeat(32)
        var configuredKey = ""
        val original = EditorText("¿Qué debes hacer?", listOf("A", "B", "C"), "Explicación")
        val question = EditorQuestion(mapOf("es" to original))
        val complete = EditorDraft("Permiso B", List(30) { question })

        testApplication {
            application {
                install(ContentNegotiation) { json() }
                routing { testEditorRoutes { configuredKey } }
            }
            assertEquals(HttpStatusCode.Unauthorized, client.get("/editor/api/drafts") {
                bearerAuth("student-test-secret")
            }.status)

            suspend fun signIn(key: String) = client.post("/editor/api/session") {
                contentType(ContentType.Application.Json)
                setBody(Json.encodeToString(mapOf("accessKey" to key)))
            }

            assertEquals(HttpStatusCode.ServiceUnavailable, signIn(ownerKey).status)
            configuredKey = ownerKey
            assertEquals(HttpStatusCode.Unauthorized, signIn("cd".repeat(32)).status)
            assertEquals(HttpStatusCode.Unauthorized, client.get("/editor/api/drafts") {
                bearerAuth(ownerKey)
            }.status)
            val login = signIn(ownerKey)
            assertEquals(HttpStatusCode.OK, login.status)
            val token = Json.decodeFromString<Map<String, String>>(login.bodyAsText()).getValue("token")

            suspend fun create(draft: EditorDraft): DraftRecord {
                val response = client.post("/editor/api/drafts") {
                    bearerAuth(token)
                    contentType(ContentType.Application.Json)
                    setBody(Json.encodeToString(draft))
                }
                assertEquals(HttpStatusCode.Created, response.status)
                return Json.decodeFromString<DraftRecord>(response.bodyAsText())
            }

            val incomplete = create(complete.copy(questions = listOf(question)))
            assertEquals(HttpStatusCode.Conflict, client.post("/editor/api/drafts/${incomplete.id}/publish?revision=1") {
                bearerAuth(token)
            }.status)

            val draft = create(complete)
            assertEquals(0L, transaction(db) { Questions.selectAll().count() })
            val path = "/editor/api/drafts/${draft.id}/publish?revision=1"
            val first = client.post(path) { bearerAuth(token) }
            val second = client.post(path) { bearerAuth(token) }
            assertEquals(HttpStatusCode.OK, first.status)
            assertEquals(first.bodyAsText(), second.bodyAsText())
            assertEquals(30L, transaction(db) { Questions.selectAll().count() })
            assertEquals(original, decodeEditorText(Json.encodeToString(question.translations), "uk"))

            assertEquals(HttpStatusCode.NoContent, client.post("/editor/api/logout") { bearerAuth(token) }.status)
            assertEquals(HttpStatusCode.Unauthorized, client.get("/editor/api/drafts") { bearerAuth(token) }.status)
        }
    }

    @Test
    fun confirmingTransferTwiceOnlyExtendsAccessOnce() {
        val db = database()
        val userId = addUser(db, "payment-test-secret")
        val order = assertNotNull(PaymentOrders.create(userId, 7, 10)).order
        val repeated = assertNotNull(PaymentOrders.create(userId, 7, 10))
        assertEquals(order.orderId, repeated.order.orderId)
        assertFalse(repeated.created)
        assertTrue(PaymentOrders.markPaid(order.orderId).success)
        val beforeRetry = transaction(db) {
            Users.selectAll().where { Users.id eq userId }.single()[Users.licenseExpiresAt]
        }
        assertNotNull(beforeRetry)
        assertFalse(PaymentOrders.markPaid(order.orderId).success)
        assertEquals(beforeRetry, transaction(db) {
            Users.selectAll().where { Users.id eq userId }.single()[Users.licenseExpiresAt]
        })
    }

    @Test
    fun eitherConfiguredTransferMethodCanEnableCheckout() {
        val bizum = PaymentDetailsDto(bizumPhone = "TEST_BIZUM", cardNumber = "", holderName = "Test recipient")
        val card = bizum.copy(bizumPhone = "", cardNumber = "TEST_CARD")
        val terms = "https://example.test/terms"
        val privacy = "https://example.test/privacy"
        assertTrue(checkoutAvailable(true, bizum, terms, privacy))
        assertTrue(checkoutAvailable(true, card, terms, privacy))
        assertFalse(checkoutAvailable(true, card.copy(cardNumber = ""), terms, privacy))
        assertFalse(checkoutAvailable(false, card, terms, privacy))
        assertFalse(checkoutAvailable(true, card, null, privacy))
    }

    @Test
    fun incompleteCheckoutDocumentsAreNotPublished() = testApplication {
        val settings = mapOf(
            "PAYMENT_TERMS_TEXT" to "Example terms <with brackets>.",
            "PAYMENT_PRIVACY_TEXT" to "Responsable: [[NOMBRE]]",
            "PUBLIC_API_URL" to "https://example.test/"
        )
        val setting: (String) -> String = { settings[it].orEmpty() }
        application { routing { checkoutDocumentRoutes(setting) } }

        assertEquals("https://example.test/legal/terms", checkoutDocumentUrl(CheckoutDocument.Terms, setting))
        assertEquals(null, checkoutDocumentUrl(CheckoutDocument.Privacy, setting))
        assertEquals(HttpStatusCode.NotFound, client.get("/legal/privacy").status)
        val terms = client.get("/legal/terms")
        assertEquals(HttpStatusCode.OK, terms.status)
        assertTrue("Example terms &lt;with brackets&gt;." in terms.bodyAsText())
    }

    @Test
    fun profilePhotoCanBeReplacedAndRemovedWithoutLosingDefaultAvatars() {
        val db = database()
        val token = "photo-test-secret"
        val userId = addUser(db, token)
        val input = ByteArrayOutputStream()
        ImageIO.write(BufferedImage(200, 400, BufferedImage.TYPE_INT_RGB), "png", input)

        testApplication {
            application {
                install(ContentNegotiation) { json() }
                routing { avatarRoutes() }
            }
            suspend fun upload(bytes: ByteArray) = client.post("/profile/photo") {
                bearerAuth(token)
                contentType(ContentType.Application.OctetStream)
                setBody(bytes)
            }
            assertEquals(HttpStatusCode.UnsupportedMediaType, upload("not an image".encodeToByteArray()).status)

            val first = upload(input.toByteArray())
            assertEquals(HttpStatusCode.OK, first.status)
            val oldKey = UserRepository.avatarOf(userId)
            assertTrue(oldKey.startsWith(PROFILE_PHOTO_PREFIX))
            assertEquals(HttpStatusCode.Unauthorized, client.get("/profile/photo/$oldKey").status)

            val second = upload(input.toByteArray())
            assertEquals(HttpStatusCode.OK, second.status)
            val currentKey = UserRepository.avatarOf(userId)
            assertTrue(oldKey != currentKey)
            assertEquals(HttpStatusCode.NotFound, client.get("/profile/photo/$oldKey") { bearerAuth(token) }.status)

            val current = client.get("/profile/photo/$currentKey") { bearerAuth(token) }
            assertEquals(HttpStatusCode.OK, current.status)
            val square = ImageIO.read(current.body<ByteArray>().inputStream())
            assertEquals(320, square.width)
            assertEquals(320, square.height)

            assertEquals("", UserRepository.updateProfile(userId, null, "avatar_2"))
            assertEquals("avatar_2", UserRepository.avatarOf(userId))
            assertEquals(HttpStatusCode.NotFound, client.get("/profile/photo/$currentKey") { bearerAuth(token) }.status)
        }
    }

    @Test
    fun browserCanPreflightPhotoUploadFromAllowedOrigin() = testApplication {
        application { module() }
        val origin = "http://localhost:8080"
        val response = client.options("/profile/photo") {
            header(HttpHeaders.Origin, origin)
            header(HttpHeaders.AccessControlRequestMethod, "POST")
            header(HttpHeaders.AccessControlRequestHeaders, "authorization,content-type")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(origin, response.headers[HttpHeaders.AccessControlAllowOrigin])
    }
}
