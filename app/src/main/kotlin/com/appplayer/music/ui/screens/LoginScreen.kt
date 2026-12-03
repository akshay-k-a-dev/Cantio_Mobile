package com.appplayer.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.appplayer.music.data.repository.ApiResult
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.theme.*
import com.appplayer.music.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    isRegisterMode: Boolean = false,
    onLoginSuccess: (needsOnboarding: Boolean) -> Unit,
    onNavigateToRegister: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    val context = LocalContext.current

    var isOtpSent by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val authState by viewModel.authState.collectAsState()

    LaunchedEffect(authState) {
        if (authState is ApiResult.Success) {
            isLoading = true
            viewModel.checkNeedsOnboarding { needsOnboarding ->
                isLoading = false
                onLoginSuccess(needsOnboarding)
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = SilverGray,
        unfocusedBorderColor = SteelBlue.copy(alpha = 0.42f),
        focusedLabelColor = SilverGray,
        unfocusedLabelColor = PaleMist,
        focusedLeadingIconColor = SilverGray,
        unfocusedLeadingIconColor = PaleMist,
        cursorColor = SilverGray,
        focusedTextColor = MistInkPrimary,
        unfocusedTextColor = MistInkPrimary
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepAbyss.copy(alpha = 0.72f),
                        AbyssNight,
                        AbyssNight
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(28.dp),
            elevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "103.5 DAWN FM",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedCyan,
                    letterSpacing = 1.4.sp
                )

                Text(
                    text = if (isRegisterMode) "Create Account" else "Welcome Back",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MistInkPrimary
                )

                Text(
                    text = if (isRegisterMode) "Verify email with OTP to register" else "Sign in to tune your Cantio library",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PaleMist
                )

                Spacer(Modifier.height(6.dp))

                if (isRegisterMode) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Username (Optional)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Display Name (Optional)") },
                        leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it; errorMessage = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email Address") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    singleLine = true,
                    enabled = !(isRegisterMode && isOtpSent),
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = PaleMist
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp)
                )

                if (!isRegisterMode) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        TextButton(
                            onClick = {
                                try {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse("https://music-mu-p6h9.vercel.app/forgot-password")
                                    )
                                    context.startActivity(intent)
                                    android.widget.Toast.makeText(
                                        context,
                                        "Reset your password on the browser and return to login",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Could not open browser", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Forgot Password?", color = PaleMist)
                        }
                    }
                }

                if (isRegisterMode && isOtpSent) {
                    OutlinedTextField(
                        value = otpCode,
                        onValueChange = { otpCode = it; errorMessage = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Verification Code (6-digit OTP)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        color = StatusMutedCoral,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (successMessage != null) {
                    Text(
                        text = successMessage!!,
                        color = StatusPositive,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        val trimmedEmail = email.trim()
                        if (isRegisterMode) {
                            if (!isOtpSent) {
                                if (trimmedEmail.isEmpty() || password.isEmpty()) {
                                    errorMessage = "Email and Password cannot be empty"
                                    return@Button
                                }
                                isLoading = true
                                viewModel.sendOtp(trimmedEmail) { result ->
                                    isLoading = false
                                    when (result) {
                                        is ApiResult.Success -> {
                                            isOtpSent = true
                                            successMessage = "OTP sent successfully to $trimmedEmail!"
                                        }
                                        is ApiResult.Error -> errorMessage = result.message
                                    }
                                }
                            } else {
                                if (otpCode.isEmpty()) {
                                    errorMessage = "Please enter the OTP verification code"
                                    return@Button
                                }
                                isLoading = true
                                viewModel.register(
                                    email = trimmedEmail,
                                    password = password,
                                    username = username.takeIf { it.isNotBlank() },
                                    name = name.takeIf { it.isNotBlank() },
                                    otp = otpCode.trim()
                                ) { result ->
                                    isLoading = false
                                    if (result is ApiResult.Error) {
                                        errorMessage = result.message
                                    }
                                }
                            }
                        } else {
                            if (trimmedEmail.isEmpty() || password.isEmpty()) {
                                errorMessage = "Email and Password cannot be empty"
                                return@Button
                            }
                            isLoading = true
                            viewModel.login(trimmedEmail, password) { result ->
                                isLoading = false
                                if (result is ApiResult.Error) {
                                    errorMessage = result.message
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SilverGray,
                        contentColor = AbyssOnSilver
                    ),
                    shape = CircleShape,
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(color = AbyssOnSilver, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            text = if (isRegisterMode) {
                                if (isOtpSent) "Verify & Register" else "Send Registration OTP"
                            } else "Sign In",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AbyssOnSilver
                        )
                    }
                }

                TextButton(
                    onClick = {
                        onNavigateToRegister()
                        successMessage = null
                        errorMessage = null
                    },
                    enabled = !isLoading
                ) {
                    Text(
                        text = if (isRegisterMode) "Already have an account? Sign In" else "Don't have an account? Sign Up",
                        color = PaleMist
                    )
                }
            }
        }
    }
}
