package com.autospace.app

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import io.ktor.client.request.get
import io.ktor.client.plugins.HttpTimeout
import io.ktor.http.HttpStatusCode
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json
import io.ktor.client.plugins.HttpSend
import io.ktor.client.plugins.plugin

@Serializable
data class RegisterRequestDto(
    val firstName: String,
    val lastName: String,
    val email: String,
    val username: String,
    val password: String,
    val language: String
)

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String
)

@Serializable
data class AuthResponseDto(
    val success: Boolean,
    val message: String,
    val licenseStatus: String? = null
)

@Serializable
data class SupportRequestDto(
    val username: String,
    val message: String,
    val phone: String? = null,
    val email: String? = null
)

@Serializable
data class VerifyRegistrationRequestDto(
    val username: String,
    val code: String
)

@Serializable
data class SaveResultRequestDto(
    val username: String,
    val testNumber: Int,
    val mode: String,
    // "idВопроса:номерВарианта" через запятую. Результат считает сервер
    val answers: String
)

@Serializable
data class SaveResultResponseDto(
    val success: Boolean,
    val message: String = "",
    val correctCount: Int = 0,
    val totalQuestions: Int = 0
)

@Serializable
data class TestResultItemDto(
    val testNumber: Int,
    val mode: String,
    val correctCount: Int,
    val totalQuestions: Int,
    val completedAt: Long
)

@Serializable
data class StatsResponseDto(
    val results: List<TestResultItemDto>
)

@Serializable
data class ResendCodeRequestDto(
    val username: String
)

@Serializable
data class QuestionDto(
    val id: Int,
    val imageUrl: String,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String?,
    val optionD: String?,
    val correctOption: String,
    val explanation: String
)

@Serializable
data class QuestionsListResponseDto(
    val questions: List<QuestionDto>
)

@Serializable
data class SaveProgressRequestDto(
    val username: String,
    val testNumber: Int,
    val mode: String,
    val answersData: String,
    val currentIndex: Int,
    val secondsLeft: Int? = null
)

@Serializable
data class ProgressResponseDto(
    val found: Boolean,
    val answersData: String? = null,
    val currentIndex: Int? = null,
    val secondsLeft: Int? = null
)

@Serializable
data class ResetProgressRequestDto(
    val username: String
)

@Serializable
data class SessionRequestDto(
    val token: String
)

@Serializable
data class LoginResponseDto(
    val success: Boolean,
    val message: String,
    val licenseStatus: String? = null,
    val username: String? = null,
    val token: String? = null,
    val license: LicenseInfoDto? = null
)

@Serializable
data class LicenseInfoDto(
    val status: String,
    val email: String = "",
    val avatar: String = "",
    // доступ открыт как подарок на время отъезда админа: платить сейчас не нужно
    val giftAccess: Boolean = false,
    val expiresAt: Long? = null,
    val demoLimit: Int,
    val demoTests: List<Int> = emptyList(),
    val daysLeft: Int? = null,
    val initials: String = ""
)

@Serializable
data class ApiErrorDto(
    val success: Boolean = false,
    val code: String = "",
    val message: String = ""
)

@Serializable
data class PlanItemDto(
    val days: Int,
    val priceEur: Int
)

@Serializable
data class PlansResponseDto(
    val plans: List<PlanItemDto>,
    val paymentInstructions: String = "",
    // режим отъезда: оплату принять некому, прежним пользователям тесты открыты как подарок
    val awayMode: Boolean = false,
    val awayUntil: String = "",
    val checkoutEnabled: Boolean = false,
    val termsUrl: String? = null,
    val privacyUrl: String? = null,
    val paymentMethods: List<String> = emptyList()
)

/** Достижение: подпись берётся по id на клиенте. */
@Serializable
data class AchievementDto(
    val id: String,
    val unlocked: Boolean = false,
    val progress: Int = 0,
    val goal: Int = 1
)

@Serializable
data class AchievementsDto(
    val achievements: List<AchievementDto> = emptyList(),
    val unlockedCount: Int = 0,
    val newlyUnlocked: List<String> = emptyList()
)

@Serializable
data class SeenAchievementsRequestDto(
    val ids: List<String>
)

/** Уровень, опыт и серия дней. */
@Serializable
data class ProgressSummaryDto(
    val xp: Int = 0,
    val level: Int = 1,
    val levelXp: Int = 0,
    val levelGoal: Int = 150,
    val streak: Int = 0
)

/** Вопросы, в которых человек ошибся в прошлый раз. */
@Serializable
data class MistakesDto(
    val count: Int = 0,
    val questions: List<QuestionDto> = emptyList()
)

@Serializable
data class MistakeAnswerRequestDto(
    val questionId: Int,
    val option: String
)

@Serializable
data class MistakeAnswerDto(
    val success: Boolean,
    val correct: Boolean = false,
    val correctOption: String = "",
    val explanation: String = "",
    val left: Int = 0
)

/** Строка рейтинга: сумма верных ответов за период. */
@Serializable
data class LeaderboardEntryDto(
    val rank: Int,
    val username: String,
    val avatar: String = "",
    val points: Int,
    val isMe: Boolean = false
)

@Serializable
data class LeaderboardDto(
    val entries: List<LeaderboardEntryDto> = emptyList(),
    val myRank: Int = 0,
    val myPoints: Int = 0,
    val total: Int = 0
)

/** Вопрос дня: один и тот же для всех, меняется раз в сутки. */
@Serializable
data class DailyQuestionDto(
    val found: Boolean,
    val question: QuestionDto? = null,
    val answered: Boolean = false,
    val chosenOption: String = "",
    val correct: Boolean = false
)

@Serializable
data class DailyAnswerRequestDto(
    val option: String
)

/** Последний незавершённый тест для блока «Продолжить». */
@Serializable
data class LatestProgressDto(
    val found: Boolean,
    val testNumber: Int = 0,
    val mode: String = "LEARNING",
    val currentIndex: Int = 0,
    val answered: Int = 0,
    val updatedAt: Long = 0L
)

@Serializable
data class UpdateProfileRequestDto(
    val username: String? = null,
    val avatar: String? = null
)

@Serializable
data class UpdateProfileResponseDto(
    val success: Boolean,
    val code: String = "",
    val username: String = "",
    val avatar: String = ""
)

@Serializable
data class PaymentClaimRequestDto(
    val days: Int
)

/** Заказ на оплату: его видит человек на экране оплаты. */
@Serializable
data class PaymentOrderDto(
    val orderId: Int,
    val days: Int,
    val amountEur: Int,
    val code: String,
    val status: String,
    val createdAt: Long,
    val expiresAt: Long
)

/** Реквизиты для перевода. Приходят с сервера, в приложении не хранятся. */
@Serializable
data class PaymentDetailsDto(
    val bizumPhone: String = "",
    val cardNumber: String = "",
    val holderName: String = ""
)

@Serializable
data class PaymentOrderResponseDto(
    val success: Boolean,
    val code: String = "",
    val awayUntil: String = "",
    val order: PaymentOrderDto? = null,
    val details: PaymentDetailsDto? = null,
    val license: LicenseInfoDto? = null
)

@Serializable
data class TicketCreateRequestDto(
    val category: String,
    val subject: String,
    val message: String,
    val contactEmail: String? = null,
    val language: String = "ru"
)

@Serializable
data class TicketDto(
    val id: Int,
    val category: String,
    val subject: String,
    val message: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastReply: String? = null,
    val lastReplyAt: Long? = null
)

@Serializable
data class TicketsResponseDto(
    val tickets: List<TicketDto>,
    val remaining: Int
)

@Serializable
data class TicketCreateResponseDto(
    val success: Boolean,
    val code: String = "",
    val ticketId: Int = 0,
    val remaining: Int = 0
)

@Serializable
data class ForgotPasswordRequestDto(
    val identifier: String,
    val language: String
)

@Serializable
data class ResetPasswordRequestDto(
    val identifier: String,
    val code: String,
    val newPassword: String
)

object ApiClient {
    /** Токен сессии: выставляется после входа, сбрасывается при выходе. Уходит только на наш сервер. */
    var authToken: String? = null

    private fun HttpRequestBuilder.auth() {
        authToken?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    // ВАЖНО: для Android-эмулятора localhost сервера — это 10.0.2.2, а не 127.0.0.1
    // Для Desktop — 127.0.0.1 подходит
    private const val BASE_URL = "https://autospace-hv2r.onrender.com"

    private val client = HttpClient {
        followRedirects = true

        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
                isLenient = true
            })
        }

        install(HttpTimeout) {
            requestTimeoutMillis = 90_000
            connectTimeoutMillis = 30_000
        }
    }

    init {
        // В браузере сетевой сбой приходит как kotlin.Error, а не Exception, и мимо catch (e: Exception)
        // молча убивает корутину. Превращаем его в обычное исключение, чтобы экраны показали ошибку.
        client.plugin(HttpSend).intercept { request ->
            try {
                execute(request)
            } catch (e: Error) {
                throw NetworkException(e.message ?: "Network error", e)
            }
        }
    }

    suspend fun saveProgress(request: SaveProgressRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/save-progress") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun getProgress(username: String, testNumber: Int, mode: String): ProgressResponseDto {
        return client.get("$BASE_URL/progress/$username/$testNumber/$mode") { auth() }.body()
    }

    suspend fun register(request: RegisterRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/register") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun login(request: LoginRequestDto): LoginResponseDto {
        return client.post("$BASE_URL/login") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun checkSession(token: String): LoginResponseDto {
        val response = client.post("$BASE_URL/session") {
            contentType(ContentType.Application.Json)
            setBody(SessionRequestDto(token))
        }
        check(response.status == HttpStatusCode.OK)
        return response.body()
    }

    internal suspend fun checkServerAvailable(): Boolean {
        val response = client.get(BASE_URL)
        return response.status == HttpStatusCode.OK && response.body<String>().trim() == "Hello, Ktor!"
    }

    suspend fun sendSupportRequest(request: SupportRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/support") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun verifyRegistration(request: VerifyRegistrationRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/verify-registration") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun resendCode(request: ResendCodeRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/resend-code") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun resetProgress(request: ResetProgressRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/reset-progress") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun saveResult(request: SaveResultRequestDto): SaveResultResponseDto {
        return client.post("$BASE_URL/results") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun getResults(username: String): StatsResponseDto {
        return client.get("$BASE_URL/results/$username") { auth() }.body()
    }

    suspend fun getTests(): List<TestInfo> {
        val response = client.get("$BASE_URL/tests") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        check(response.status == HttpStatusCode.OK)
        return response.body()
    }

    internal suspend fun getRelease(platform: String): ReleaseInfo? {
        val response = client.get("$BASE_URL/releases/$platform")
        return if (response.status == HttpStatusCode.OK) response.body<ReleaseInfo>() else null
    }

    suspend fun getQuestions(testNumber: Int, lang: String): QuestionsListResponseDto {
        val response = client.get("$BASE_URL/questions/$testNumber?lang=$lang") { auth() }
        when (response.status) {
            HttpStatusCode.NotFound -> throw QuestionsNotFoundException(testNumber)
            HttpStatusCode.Unauthorized -> throw SessionExpiredException()
            HttpStatusCode.Forbidden -> {
                val error = try {
                    response.body<ApiErrorDto>()
                } catch (_: Exception) {
                    null
                }
                throw LicenseRequiredException(error?.code ?: "NO_ACCESS")
            }
            else -> {}
        }
        return response.body()
    }

    suspend fun forgotPassword(request: ForgotPasswordRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun resetPassword(request: ResetPasswordRequestDto): AuthResponseDto {
        return client.post("$BASE_URL/reset-password") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }.body()
    }

    suspend fun getTickets(): TicketsResponseDto {
        val response = client.get("$BASE_URL/tickets") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun createTicket(request: TicketCreateRequestDto): TicketCreateResponseDto {
        val response = client.post("$BASE_URL/tickets") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    /** Отвечает ли сервер: для значка «Все системы работают» на странице поддержки. */
    suspend fun isServerReachable(): Boolean {
        return try {
            client.get(BASE_URL).status.value in 200..299
        } catch (e: Throwable) {
            false
        }
    }

    suspend fun getLicense(): LicenseInfoDto {
        val response = client.get("$BASE_URL/license") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getPlans(): PlansResponseDto {
        val response = client.get("$BASE_URL/plans") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getAchievements(): AchievementsDto {
        val response = client.get("$BASE_URL/achievements") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun markAchievementsSeen(ids: List<String>) {
        client.post("$BASE_URL/achievements/seen") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(SeenAchievementsRequestDto(ids))
        }
    }

    suspend fun getProgressSummary(): ProgressSummaryDto {
        val response = client.get("$BASE_URL/progress-summary") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getMistakes(lang: String, limit: Int): MistakesDto {
        val response = client.get("$BASE_URL/mistakes?lang=$lang&limit=$limit") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun answerMistake(questionId: Int, option: String, lang: String): MistakeAnswerDto {
        val response = client.post("$BASE_URL/mistakes/answer?lang=$lang") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(MistakeAnswerRequestDto(questionId, option))
        }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getLeaderboard(scope: String, limit: Int): LeaderboardDto {
        val response = client.get("$BASE_URL/leaderboard?scope=$scope&limit=$limit") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getDailyQuestion(lang: String): DailyQuestionDto {
        val response = client.get("$BASE_URL/daily-question?lang=$lang") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun answerDailyQuestion(option: String, lang: String): DailyQuestionDto {
        val response = client.post("$BASE_URL/daily-question?lang=$lang") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(DailyAnswerRequestDto(option))
        }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun getLatestProgress(): LatestProgressDto {
        val response = client.get("$BASE_URL/progress/latest") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    /** Смена имени и аватара. Пустые поля не меняются. */
    suspend fun updateProfile(request: UpdateProfileRequestDto): UpdateProfileResponseDto {
        val response = client.post("$BASE_URL/profile") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    internal suspend fun uploadProfilePhoto(bytes: ByteArray): UpdateProfileResponseDto {
        val response = client.post("$BASE_URL/profile/photo") {
            auth()
            contentType(ContentType.Application.OctetStream)
            setBody(bytes)
        }
        return when (response.status) {
            HttpStatusCode.OK -> response.body()
            HttpStatusCode.Unauthorized -> throw SessionExpiredException()
            HttpStatusCode.PayloadTooLarge -> UpdateProfileResponseDto(success = false, code = "PHOTO_TOO_LARGE")
            HttpStatusCode.UnsupportedMediaType -> UpdateProfileResponseDto(success = false, code = "BAD_PHOTO")
            else -> UpdateProfileResponseDto(success = false)
        }
    }

    internal suspend fun fetchProfilePhoto(id: String): ByteArray? {
        val response = client.get("$BASE_URL/profile/photo/$id") { auth() }
        return if (response.status == HttpStatusCode.OK) response.body<ByteArray>() else null
    }

    /** Создать заказ. Повторный вызов возвращает тот же активный заказ, а не плодит новые. */
    suspend fun createPaymentOrder(request: PaymentClaimRequestDto): PaymentOrderResponseDto {
        val response = client.post("$BASE_URL/payment-order") {
            auth()
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    /** Статус заказа: экран опрашивает его, пока ждёт подтверждения оплаты. */
    suspend fun getPaymentOrder(orderId: Int): PaymentOrderResponseDto {
        val response = client.get("$BASE_URL/payment-order/$orderId") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    /** Активный заказ, если он уже есть (например, приложение перезапустили). */
    suspend fun getActivePaymentOrder(): PaymentOrderResponseDto {
        val response = client.get("$BASE_URL/payment-order") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun cancelPaymentOrder(orderId: Int): PaymentOrderResponseDto {
        val response = client.post("$BASE_URL/payment-order/$orderId/cancel") { auth() }
        if (response.status == HttpStatusCode.Unauthorized) throw SessionExpiredException()
        return response.body()
    }

    suspend fun fetchImageBytes(url: String): ByteArray {
        return client.get(url).body()
    }
}
