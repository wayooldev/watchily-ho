package com.watchily.android.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.clerk.api.Clerk
import com.clerk.api.auth.types.VerificationType
import com.clerk.api.network.model.error.ClerkErrorResponse
import com.clerk.api.network.serialization.ClerkResult
import com.clerk.api.signin.SignIn
import com.clerk.api.signup.SignUp
import com.clerk.api.signup.sendCode
import com.clerk.api.signup.verifyCode
import com.clerk.api.sso.OAuthProvider
import com.watchily.android.R
import com.watchily.android.ui.components.BingelyTopBar
import com.watchily.android.ui.theme.ThemePreviews
import com.watchily.android.ui.theme.WatchilyAtmosphereBox
import com.watchily.android.ui.theme.WatchilyColors
import com.watchily.android.ui.theme.WatchilyShapes
import com.watchily.android.ui.theme.WatchilySpacing
import com.watchily.android.ui.theme.WatchilyTheme
import kotlinx.coroutines.launch

/**
 * Welcome + auth — mirrors PWA home Clerk SignIn layout:
 * Google CTA, email/password fields, Sign in / Sign up (not AuthView start screen).
 */
@Composable
fun WelcomeAuthScreen() {
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var emailCode by remember { mutableStateOf("") }
    var pendingSignUp by remember { mutableStateOf<SignUp?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun runAuth(block: suspend () -> Unit) {
        errorMessage = null
        loading = true
        scope.launch {
            runCatching { block() }
                .onFailure { errorMessage = it.message ?: "Something went wrong" }
            loading = false
        }
    }

    WatchilyAtmosphereBox {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            BingelyTopBar(
                signedIn = false,
                current = null,
                menuOpen = false,
                onToggleMenu = {},
                onNavigate = {},
                showPlatformStrip = true,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = WatchilySpacing.xl)
                    .padding(top = WatchilySpacing.xl, bottom = WatchilySpacing.md),
                verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
            ) {
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.home_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(WatchilyShapes.large)
                        .border(
                            width = WatchilySpacing.border,
                            color = scheme.outline,
                            shape = WatchilyShapes.large,
                        )
                        .background(scheme.surface.copy(alpha = 0.55f))
                        .padding(WatchilySpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(WatchilySpacing.md),
                ) {
                    if (pendingSignUp != null) {
                        Text(
                            text = stringResource(R.string.auth_verify_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.auth_verify_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = emailCode,
                            onValueChange = { emailCode = it },
                            label = { Text(stringResource(R.string.auth_code_label)) },
                            singleLine = true,
                            enabled = !loading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val signUp = pendingSignUp ?: return@Button
                                runAuth {
                                    when (
                                        val result =
                                            signUp.verifyCode(emailCode.trim(), VerificationType.EMAIL)
                                    ) {
                                        is ClerkResult.Success -> {
                                            if (result.value.status == SignUp.Status.COMPLETE) {
                                                pendingSignUp = null
                                            } else {
                                                pendingSignUp = result.value
                                                errorMessage = "Verification incomplete (${result.value.status})"
                                            }
                                        }
                                        is ClerkResult.Failure ->
                                            errorMessage = result.error.clerkMessage()
                                    }
                                }
                            },
                            enabled = !loading && emailCode.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(WatchilySpacing.buttonHeight),
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(WatchilySpacing.iconSm),
                                    strokeWidth = WatchilySpacing.strokeThin,
                                    color = scheme.onPrimary,
                                )
                            } else {
                                Text(stringResource(R.string.auth_verify_action))
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                pendingSignUp = null
                                emailCode = ""
                                errorMessage = null
                            },
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.auth_back))
                        }
                    } else {
                        Button(
                            onClick = {
                                runAuth {
                                    when (
                                        val result = Clerk.auth.signInWithOAuth(OAuthProvider.GOOGLE)
                                    ) {
                                        is ClerkResult.Success -> Unit
                                        is ClerkResult.Failure ->
                                            errorMessage = result.error.clerkMessage("Google sign-in failed")
                                    }
                                }
                            },
                            enabled = !loading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(WatchilySpacing.buttonHeight),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WatchilyColors.GoogleButtonBg,
                                contentColor = WatchilyColors.GoogleButtonFg,
                            ),
                            border = BorderStroke(WatchilySpacing.border, WatchilyColors.GoogleButtonBorder),
                            shape = WatchilyShapes.medium,
                        ) {
                            if (loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(WatchilySpacing.iconSm),
                                    strokeWidth = WatchilySpacing.strokeThin,
                                    color = WatchilyColors.GoogleButtonFg,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_google),
                                        contentDescription = null,
                                        modifier = Modifier.size(WatchilySpacing.iconSm),
                                    )
                                    Spacer(Modifier.width(WatchilySpacing.sm))
                                    Text(
                                        text = stringResource(R.string.continue_with_google),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                        ) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(WatchilySpacing.border)
                                    .background(scheme.outline),
                            )
                            Text(
                                text = stringResource(R.string.or_email),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(WatchilySpacing.border)
                                    .background(scheme.outline),
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs)) {
                            Text(
                                text = stringResource(R.string.auth_email_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onBackground,
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = { Text(stringResource(R.string.auth_email_placeholder)) },
                                singleLine = true,
                                enabled = !loading,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(WatchilySpacing.xs)) {
                            Text(
                                text = stringResource(R.string.auth_password_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onBackground,
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                singleLine = true,
                                enabled = !loading,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(WatchilySpacing.sm),
                        ) {
                            Button(
                                onClick = {
                                    runAuth {
                                        when (
                                            val result = Clerk.auth.signInWithPassword {
                                                identifier = email.trim()
                                                password = password
                                            }
                                        ) {
                                            is ClerkResult.Success -> {
                                                when (result.value.status) {
                                                    SignIn.Status.COMPLETE -> Unit
                                                    else ->
                                                        errorMessage =
                                                            "Sign-in needs extra steps (${result.value.status})"
                                                }
                                            }
                                            is ClerkResult.Failure ->
                                                errorMessage = result.error.clerkMessage()
                                        }
                                    }
                                },
                                enabled = !loading && email.isNotBlank() && password.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(WatchilySpacing.buttonHeight),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary,
                                    disabledContainerColor = scheme.primary.copy(alpha = 0.35f),
                                ),
                            ) {
                                Text(stringResource(R.string.auth_sign_in))
                            }
                            OutlinedButton(
                                onClick = {
                                    runAuth {
                                        when (
                                            val result = Clerk.auth.signUp {
                                                this.email = email.trim()
                                                this.password = password
                                            }
                                        ) {
                                            is ClerkResult.Success -> {
                                                val signUp = result.value
                                                when (signUp.status) {
                                                    SignUp.Status.COMPLETE -> Unit
                                                    SignUp.Status.MISSING_REQUIREMENTS -> {
                                                        if (signUp.unverifiedFields.contains("email_address")) {
                                                            when (
                                                                val codeResult = signUp.sendCode { }
                                                            ) {
                                                                is ClerkResult.Success ->
                                                                    pendingSignUp = codeResult.value
                                                                is ClerkResult.Failure ->
                                                                    errorMessage =
                                                                        codeResult.error.clerkMessage()
                                                            }
                                                        } else {
                                                            errorMessage =
                                                                "Sign-up incomplete (${signUp.missingFields})"
                                                        }
                                                    }
                                                    else ->
                                                        errorMessage =
                                                            "Sign-up incomplete (${signUp.status})"
                                                }
                                            }
                                            is ClerkResult.Failure ->
                                                errorMessage = result.error.clerkMessage()
                                        }
                                    }
                                },
                                enabled = !loading && email.isNotBlank() && password.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(WatchilySpacing.buttonHeight),
                            ) {
                                Text(stringResource(R.string.auth_sign_up))
                            }
                        }
                    }

                    errorMessage?.let {
                        Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun ClerkErrorResponse?.clerkMessage(fallback: String = "Something went wrong"): String =
    this?.errors?.firstOrNull()?.longMessage?.takeIf { it.isNotBlank() }
        ?: this?.errors?.firstOrNull()?.message?.takeIf { it.isNotBlank() }
        ?: fallback

@ThemePreviews
@Composable
private fun WelcomeAuthScreenPreview() {
    WatchilyTheme {
        WelcomeAuthScreen()
    }
}
