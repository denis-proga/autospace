package com.autospace.app

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveChannel
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.awt.Color
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.UUID
import javax.imageio.ImageIO
import javax.imageio.stream.MemoryCacheImageInputStream

internal const val PROFILE_PHOTO_PREFIX = "photo_"
private const val MAX_UPLOAD = 8 * 1024 * 1024
private const val MAX_SOURCE_PIXELS = 32_000_000L
private const val AVATAR_SIZE = 320
private const val MAX_STORED = 256 * 1024

internal object ProfilePhotos : Table("profile_photos") {
    val userId = integer("user_id").references(Users.id)
    val key = varchar("photo_key", 20).uniqueIndex()
    val image = binary("image", MAX_STORED)
    override val primaryKey = PrimaryKey(userId)
}

internal fun Route.avatarRoutes() {
    post("/profile/photo") {
        val user = call.requireUser() ?: return@post
        if (!RateLimiter.allow("profile-photo:${user.id}", 10, 60 * 60_000L)) {
            return@post call.respond(HttpStatusCode.TooManyRequests)
        }
        val raw = call.receiveChannel().readRemaining(MAX_UPLOAD.toLong() + 1L).readByteArray()
        if (raw.size > MAX_UPLOAD) return@post call.respond(HttpStatusCode.PayloadTooLarge)
        val image = normalizeProfilePhoto(raw) ?: return@post call.respond(HttpStatusCode.UnsupportedMediaType)
        val key = transaction {
            Users.select(Users.id).where { Users.id eq user.id }.forUpdate().singleOrNull()
                ?: return@transaction null
            val id = PROFILE_PHOTO_PREFIX + UUID.randomUUID().toString().replace("-", "").take(14)
            ProfilePhotos.deleteWhere { userId eq user.id }
            ProfilePhotos.insert {
                it[userId] = user.id
                it[ProfilePhotos.key] = id
                it[ProfilePhotos.image] = image
            }
            Users.update({ Users.id eq user.id }) { it[avatar] = id }
            id
        } ?: return@post call.respond(HttpStatusCode.NotFound)
        call.respond(UpdateProfileResponse(success = true, avatar = key))
    }

    get("/profile/photo/{key}") {
        call.requireUser() ?: return@get
        val key = call.parameters["key"] ?: return@get call.respond(HttpStatusCode.NotFound)
        val image = transaction {
            ProfilePhotos.select(ProfilePhotos.image).where { ProfilePhotos.key eq key }
                .singleOrNull()?.get(ProfilePhotos.image)
        } ?: return@get call.respond(HttpStatusCode.NotFound)
        call.response.header(HttpHeaders.CacheControl, "private, max-age=300")
        call.response.header(HttpHeaders.Vary, HttpHeaders.Authorization)
        call.response.header("X-Content-Type-Options", "nosniff")
        call.respondBytes(image, ContentType.Image.JPEG)
    }
}

internal fun normalizeProfilePhoto(bytes: ByteArray): ByteArray? {
    try {
        MemoryCacheImageInputStream(bytes.inputStream()).use { input ->
            val readers = ImageIO.getImageReaders(input)
            if (!readers.hasNext()) return null
            val reader = readers.next()
            try {
                if (reader.formatName.lowercase() !in setOf("jpeg", "png")) return null
                reader.setInput(input, true, true)
                val width = reader.getWidth(0)
                val height = reader.getHeight(0)
                val side = minOf(width, height)
                if (side <= 0 || width.toLong() * height > MAX_SOURCE_PIXELS) return null
                val parameters = reader.defaultReadParam
                parameters.sourceRegion = Rectangle((width - side) / 2, (height - side) / 2, side, side)
                val sample = (side / AVATAR_SIZE).coerceAtLeast(1)
                parameters.setSourceSubsampling(sample, sample, 0, 0)
                val source = reader.read(0, parameters)
                val avatar = BufferedImage(AVATAR_SIZE, AVATAR_SIZE, BufferedImage.TYPE_INT_RGB)
                val graphics = avatar.createGraphics()
                try {
                    graphics.color = Color.WHITE
                    graphics.fillRect(0, 0, AVATAR_SIZE, AVATAR_SIZE)
                    graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
                    graphics.drawImage(source, 0, 0, AVATAR_SIZE, AVATAR_SIZE, null)
                } finally {
                    graphics.dispose()
                }
                val output = ByteArrayOutputStream()
                if (!ImageIO.write(avatar, "jpeg", output) || output.size() > MAX_STORED) return null
                return output.toByteArray()
            } finally {
                reader.dispose()
            }
        }
    } catch (_: Exception) {
        return null
    }
}
