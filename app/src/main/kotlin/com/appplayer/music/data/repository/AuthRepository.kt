package com.appplayer.music.data.repository

import com.appplayer.music.data.api.CantioApiService
import com.appplayer.music.data.api.models.*
import com.appplayer.music.utils.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int = -1, val isNetworkError: Boolean = false) : ApiResult<Nothing>()
}

fun sanitizeThrowableMessage(throwable: Throwable): Pair<String, Boolean> {
    val raw = throwable.message.orEmpty()
    val isNetwork = throwable is java.net.UnknownHostException ||
        throwable is java.net.ConnectException ||
        throwable is java.net.SocketTimeoutException ||
        throwable is javax.net.ssl.SSLException ||
        throwable is java.io.IOException ||
        raw.contains("Unable to resolve host", ignoreCase = true) ||
        raw.contains("Failed to connect", ignoreCase = true) ||
        raw.contains("No address associated with hostname", ignoreCase = true) ||
        raw.contains("timeout", ignoreCase = true)
    if (isNetwork) {
        return "No internet connection" to true
    }
    val hasHostLeak = raw.contains("http://", ignoreCase = true) ||
        raw.contains("https://", ignoreCase = true) ||
        raw.contains("vercel.app", ignoreCase = true) ||
        raw.contains("cantio.dpdns.org", ignoreCase = true) ||
        raw.contains("youtube.com", ignoreCase = true)
    return if (hasHostLeak || raw.isBlank()) {
        "Unable to connect right now" to true
    } else {
        raw to false
    }
}

@Singleton
class AuthRepository @Inject constructor(
    private val api: CantioApiService,
    private val tokenManager: TokenManager
) {
    private fun parseErrorBody(errorJson: String?, defaultMsg: String): String {
        if (errorJson.isNullOrBlank()) return defaultMsg
        return try {
            val json = org.json.JSONObject(errorJson)
            val errorVal = json.optString("error")
            if (errorVal.isNotEmpty()) {
                if (errorVal == "Validation failed") {
                    val details = json.optJSONArray("details")
                    if (details != null && details.length() > 0) {
                        val firstDetail = details.optJSONObject(0)
                        if (firstDetail != null) {
                            val message = firstDetail.optString("message")
                            if (message.isNotEmpty()) {
                                return message
                            }
                        }
                    }
                }
                errorVal
            } else {
                defaultMsg
            }
        } catch (e: Exception) {
            defaultMsg
        }
    }

    suspend fun sendOtp(email: String, purpose: String = "register"): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.sendOtp(SendOtpRequest(email.lowercase().trim(), purpose))
                if (response.isSuccessful) ApiResult.Success(Unit)
                else ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to send OTP"), response.code())
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun register(
        email: String,
        password: String,
        username: String?,
        name: String?,
        otp: String
    ): ApiResult<AuthResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.register(RegisterRequest(email.lowercase().trim(), password, username, name, otp))
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                tokenManager.saveToken(body.token)
                tokenManager.saveUserId(body.user.id)
                tokenManager.saveUserEmail(body.user.email)
                tokenManager.saveUserName(body.user.name ?: body.user.username)
                ApiResult.Success(body)
            } else {
                ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Registration failed"), response.code())
            }
        }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
    }

    suspend fun login(email: String, password: String): ApiResult<AuthResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.login(LoginRequest(email.lowercase().trim(), password))
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    tokenManager.saveToken(body.token)
                    tokenManager.saveUserId(body.user.id)
                    tokenManager.saveUserEmail(body.user.email)
                    tokenManager.saveUserName(body.user.name ?: body.user.username)
                    ApiResult.Success(body)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Login failed"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun getMe(): ApiResult<UserProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getMe()
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!.user)
            } else {
                ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to fetch profile"), response.code())
            }
        }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
    }

    suspend fun resetPassword(email: String, otp: String, newPassword: String): ApiResult<SuccessResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.resetPassword(ResetPasswordRequest(email.lowercase().trim(), otp, newPassword))
                if (response.isSuccessful && response.body() != null) {
                    ApiResult.Success(response.body()!!)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to reset password"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun changePassword(currentPassword: String, newPassword: String): ApiResult<SuccessResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.changePassword(ChangePasswordRequest(currentPassword, newPassword))
                if (response.isSuccessful && response.body() != null) {
                    ApiResult.Success(response.body()!!)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to change password"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun needsOnboarding(): ApiResult<NeedsOnboardingResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.needsOnboarding()
                if (response.isSuccessful && response.body() != null) {
                    ApiResult.Success(response.body()!!)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to check onboarding"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun savePreferences(preferences: UserPreferences): ApiResult<PreferencesResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.savePreferences(preferences)
                if (response.isSuccessful && response.body() != null) {
                    ApiResult.Success(response.body()!!)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to save preferences"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    suspend fun seedRecommendations(): ApiResult<SeedResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.seedRecommendations()
                if (response.isSuccessful && response.body() != null) {
                    ApiResult.Success(response.body()!!)
                } else {
                    ApiResult.Error(parseErrorBody(response.errorBody()?.string(), "Failed to seed recommendations"), response.code())
                }
            }.getOrElse { val (msg, isNet) = sanitizeThrowableMessage(it); ApiResult.Error(msg, isNetworkError = isNet) }
        }

    fun logout() = tokenManager.clear()
    fun isLoggedIn() = tokenManager.isLoggedIn()
    fun getToken() = tokenManager.getToken()
}
