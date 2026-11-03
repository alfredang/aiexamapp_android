package com.tertiaryinfotech.aiexams.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Raised for any API failure; [message] is surfaced directly to the user. */
class ApiException(message: String) : Exception(message)

/**
 * Thin wrapper around [ApiService] that injects the bearer token and converts
 * HTTP/parse errors into a friendly [ApiException], mirroring the iOS APIClient.
 */
class ApiClient(
    baseUrl: String = com.tertiaryinfotech.aiexams.BuildConfig.API_BASE_URL,
    private val tokenProvider: () -> String?,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val service: ApiService

    init {
        val http = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        service = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ApiService::class.java)
    }

    private fun bearer(): String {
        val token = tokenProvider() ?: throw ApiException("Your session has ended. Please sign in again.")
        return "Bearer $token"
    }

    private inline fun <T> call(block: () -> T): T = try {
        block()
    } catch (e: HttpException) {
        if (e.code() == 401) onUnauthorized?.invoke()
        val raw = e.response()?.errorBody()?.string()
        val message = raw?.let {
            runCatching { json.decodeFromString<ServerError>(it).error }.getOrNull()
        } ?: if (e.code() == 401) "Your session has ended. Please sign in again." else "Something went wrong (HTTP ${e.code()}). Please try again."
        throw ApiException(message)
    } catch (e: IOException) {
        throw ApiException("You appear to be offline. Check your connection and try again.")
    } catch (e: ApiException) {
        throw e
    } catch (e: Exception) {
        throw ApiException(e.message ?: "Something went wrong.")
    }

    /** Set when the server rejects the token — the app signs the user out. */
    var onUnauthorized: (() -> Unit)? = null

    suspend fun login(email: String, password: String): AuthResponse =
        call { service.login(mapOf("email" to email, "password" to password)) }

    suspend fun requestCode(email: String, purpose: String, name: String? = null): OkResponse =
        call { service.requestCode(CodeRequest(email, purpose, name)) }

    suspend fun verifyCode(email: String, code: String, purpose: String): AuthResponse =
        call { service.verifyCode(CodeVerifyRequest(email, code, purpose)) }

    suspend fun exchangeGoogleCode(code: String, verifier: String): AuthResponse =
        call { service.exchangeGoogleCode(GoogleExchangeRequest(code, verifier)) }

    suspend fun library(): LibraryResponse =
        call { service.library(bearer()) }

    suspend fun history(): HistoryResponse =
        call { service.history(bearer()) }

    suspend fun startAttempt(examId: String, mode: ExamMode): StartAttemptResponse =
        call { service.startAttempt(bearer(), StartAttemptRequest(examId, mode.apiValue)) }

    suspend fun attempt(id: String): AttemptResponse =
        call { service.attempt(bearer(), id) }

    suspend fun answer(attemptId: String, questionId: String, answer: List<String>, flagged: Boolean?): AnswerResponse =
        call { service.answer(bearer(), AnswerRequest(attemptId, questionId, answer, flagged)) }

    suspend fun mark(attemptId: String, questionId: String, flagged: Boolean): SavedFlag =
        call { service.mark(bearer(), MarkRequest(attemptId, questionId, flagged)) }

    suspend fun submit(attemptId: String): SubmitResponse =
        call { service.submit(bearer(), SubmitRequest(attemptId)) }

    suspend fun deleteAccount(): DeleteAccountResponse =
        call { service.deleteAccount(bearer()) }
}
