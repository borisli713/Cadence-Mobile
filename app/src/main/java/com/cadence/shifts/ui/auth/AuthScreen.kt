package com.cadence.shifts.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.cadence.shifts.R
import com.cadence.shifts.ui.components.LanguagePickerDialog
import com.cadence.shifts.ui.components.LanguageSelectorPill
import com.cadence.shifts.ui.components.PlatformLinksCard
import com.cadence.shifts.ui.components.SeasonalBackdropOverlay
import com.cadence.shifts.ui.components.SeasonalGarlandStrip
import com.cadence.shifts.ui.components.SeasonalGreetingPill
import com.cadence.shifts.ui.components.SeasonalLogoAccent
import com.cadence.shifts.ui.components.StaggeredEntrance
import com.cadence.shifts.ui.components.ThemePickerDialog
import com.cadence.shifts.ui.components.ThemeSelectorPill
import com.cadence.shifts.ui.components.rememberPressScale
import com.cadence.shifts.ui.theme.Blue600
import com.cadence.shifts.ui.theme.Blue700
import com.cadence.shifts.ui.theme.HeroMidnightStart
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.cadenceColors
import com.cadence.shifts.util.GoogleAuthHelper
import com.cadence.shifts.util.LocaleHelper
import com.cadence.shifts.util.SeasonalThemeMode
import com.cadence.shifts.util.ThemeHelper
import com.cadence.shifts.util.rememberSeasonalMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private enum class AuthMode {
    SIGN_IN,
    SIGN_UP
}

@Composable
fun AuthScreen(
    unverifiedUser: FirebaseUser? = null,
    onAuthSuccess: () -> Unit,
    onVerificationConfirmed: () -> Unit = onAuthSuccess
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var isEmailBusy by remember { mutableStateOf(false) }
    var isGoogleBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    val palette = MaterialTheme.cadenceColors

    val isBusy = isEmailBusy || isGoogleBusy

    fun submitEmailAuth() {
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        val loc = LocaleHelper.localizedContext(context)

        if (authMode == AuthMode.SIGN_UP) {
            if (password != confirmPassword) {
                errorMessage = loc.getString(R.string.err_passwords_mismatch)
                return
            }
            isEmailBusy = true
            scope.launch {
                val res = GoogleAuthHelper.signUpWithEmail(fullName, email, password, context)
                isEmailBusy = false
                res.onSuccess { (user, sentVerification) ->
                    if (user.isEmailVerified) {
                        onAuthSuccess()
                    } else {
                        infoMessage = if (sentVerification) {
                            loc.getString(R.string.info_verification_sent, user.email.orEmpty())
                        } else {
                            loc.getString(R.string.info_account_created_verify)
                        }
                    }
                }.onFailure { err ->
                    errorMessage = err.message ?: loc.getString(R.string.err_unable_create_account)
                }
            }
        } else {
            isEmailBusy = true
            scope.launch {
                val res = GoogleAuthHelper.signInWithEmail(email, password, context)
                isEmailBusy = false
                res.onSuccess { user ->
                    if (user.isEmailVerified) {
                        onAuthSuccess()
                    } else {
                        infoMessage = loc.getString(R.string.info_verify_before_workspace, user.email.orEmpty())
                    }
                }.onFailure { err ->
                    errorMessage = err.message ?: loc.getString(R.string.err_unable_sign_in)
                }
            }
        }
    }

    val ambientTransition = rememberInfiniteTransition(label = "auth_ambient_drift")
    val driftPrimary by ambientTransition.animateFloat(
        initialValue = -0.03f,
        targetValue = 0.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_primary"
    )
    val driftSecondary by ambientTransition.animateFloat(
        initialValue = 0.04f,
        targetValue = -0.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift_secondary"
    )

    val seasonalMode = rememberSeasonalMode()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.canvas, palette.infoBg.copy(alpha = 0.45f), palette.canvasAlt)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenter = Offset(
                x = size.width * (0.86f + driftPrimary),
                y = size.height * (0.14f - driftSecondary * 0.5f)
            )
            val bottomCenter = Offset(
                x = size.width * (0.14f + driftSecondary),
                y = size.height * (0.84f + driftPrimary * 0.6f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowTop, Color.Transparent),
                    center = topCenter,
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = topCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.ambientGlowBottom, palette.indigoBg.copy(alpha = 0.25f), Color.Transparent),
                    center = bottomCenter,
                    radius = size.minDimension * 0.46f
                ),
                radius = size.minDimension * 0.46f,
                center = bottomCenter
            )
        }

        SeasonalBackdropOverlay(
            mode = seasonalMode,
            modifier = Modifier.fillMaxSize(),
            count = 28,
            onDarkSurface = palette.isDark,
            alphaScale = if (palette.isDark) 0.72f else 0.85f
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Brand Header + Native Language Switcher
                StaggeredEntrance(index = 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(modifier = Modifier.size(48.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(15.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(HeroMidnightStart, Blue700)
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = stringResource(R.string.app_name),
                                        tint = PureWhite,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                                SeasonalLogoAccent(
                                    mode = seasonalMode,
                                    size = 28.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 9.dp, y = (-11).dp)
                                )
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = stringResource(R.string.tagline),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ThemeSelectorPill(onClick = { showThemeDialog = true })
                            LanguageSelectorPill(onClick = { showLanguageDialog = true })
                        }
                    }
                }

                if (seasonalMode != SeasonalThemeMode.OFF) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SeasonalGreetingPill(mode = seasonalMode, onDarkSurface = palette.isDark)
                        SeasonalGarlandStrip(mode = seasonalMode, height = 16.dp, count = 9)
                    }
                }

                if (unverifiedUser != null && !unverifiedUser.isEmailVerified) {
                    EmailVerificationCard(
                        email = unverifiedUser.email.orEmpty(),
                        isBusy = isBusy,
                        errorMessage = errorMessage,
                        infoMessage = infoMessage,
                        onCheckVerified = {
                            errorMessage = null
                            infoMessage = null
                            isEmailBusy = true
                            val loc = LocaleHelper.localizedContext(context)
                            scope.launch {
                                val res = GoogleAuthHelper.reloadAndCheckVerified(context)
                                isEmailBusy = false
                                res.onSuccess { verified ->
                                    if (verified) {
                                        onVerificationConfirmed()
                                    } else {
                                        errorMessage = loc.getString(R.string.err_email_not_verified_yet)
                                    }
                                }.onFailure { err ->
                                    errorMessage = err.message ?: loc.getString(R.string.err_could_not_verify_status)
                                }
                            }
                        },
                        onResend = {
                            errorMessage = null
                            infoMessage = null
                            isEmailBusy = true
                            val loc = LocaleHelper.localizedContext(context)
                            scope.launch {
                                val res = GoogleAuthHelper.resendVerificationEmail(context)
                                isEmailBusy = false
                                res.onSuccess {
                                    infoMessage = loc.getString(
                                        R.string.info_fresh_verification_sent,
                                        unverifiedUser.email.orEmpty()
                                    )
                                }.onFailure { err ->
                                    errorMessage = err.message ?: loc.getString(R.string.err_failed_resend_verification)
                                }
                            }
                        },
                        onSignOut = {
                            errorMessage = null
                            infoMessage = null
                            GoogleAuthHelper.signOut(credentialManager, scope)
                        }
                    )
                } else {
                    // Segmented Sign In / Create Account Switcher
                    StaggeredEntrance(index = 1) {
                        Surface(
                            color = palette.surfaceMuted.copy(alpha = 0.9f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, palette.hairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthModeTab(
                                    label = stringResource(R.string.auth_mode_sign_in),
                                    selected = authMode == AuthMode.SIGN_IN,
                                    onClick = {
                                        authMode = AuthMode.SIGN_IN
                                        errorMessage = null
                                        infoMessage = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_mode_sign_in")
                                )
                                AuthModeTab(
                                    label = stringResource(R.string.auth_mode_sign_up),
                                    selected = authMode == AuthMode.SIGN_UP,
                                    onClick = {
                                        authMode = AuthMode.SIGN_UP
                                        errorMessage = null
                                        infoMessage = null
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("auth_mode_sign_up")
                                )
                            }
                        }
                    }

                    // Main Auth Card
                    StaggeredEntrance(index = 2) {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = palette.surface),
                            border = BorderStroke(1.dp, palette.hairline),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(22.dp)
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = 0.85f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                            Surface(
                                color = if (authMode == AuthMode.SIGN_IN) palette.successBg else palette.infoBg,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (authMode == AuthMode.SIGN_IN) {
                                            Icons.Rounded.VerifiedUser
                                        } else {
                                            Icons.Rounded.PersonAdd
                                        },
                                        contentDescription = null,
                                        tint = if (authMode == AuthMode.SIGN_IN) palette.successFg else palette.infoFg,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (authMode == AuthMode.SIGN_IN) {
                                            stringResource(R.string.badge_verified_access)
                                        } else {
                                            stringResource(R.string.badge_staff_onboarding)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (authMode == AuthMode.SIGN_IN) palette.successFg else palette.infoFg
                                    )
                                }
                            }

                            AnimatedContent(
                                targetState = authMode,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220)) togetherWith
                                        fadeOut(animationSpec = tween(160))
                                },
                                label = "auth_mode_copy"
                            ) { mode ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (mode == AuthMode.SIGN_IN) {
                                            stringResource(R.string.sign_in_title)
                                        } else {
                                            stringResource(R.string.sign_up_title)
                                        },
                                        style = MaterialTheme.typography.displaySmall,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = if (mode == AuthMode.SIGN_IN) {
                                            stringResource(R.string.sign_in_subtitle)
                                        } else {
                                            stringResource(R.string.sign_up_subtitle)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            AnimatedVisibility(visible = authMode == AuthMode.SIGN_UP) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text(stringResource(R.string.full_name_label)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Person, contentDescription = null)
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text(stringResource(R.string.email_address_label)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Email, contentDescription = null)
                                },
                                singleLine = true,
                                enabled = !isBusy,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_email_input")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text(stringResource(R.string.password_label)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Lock, contentDescription = null)
                                },
                                trailingIcon = {
                                    IconButton(onClick = { showPassword = !showPassword }) {
                                        Icon(
                                            imageVector = if (showPassword) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = if (showPassword) {
                                                stringResource(R.string.hide_password)
                                            } else {
                                                stringResource(R.string.show_password)
                                            }
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                supportingText = if (authMode == AuthMode.SIGN_UP) {
                                    { Text(stringResource(R.string.min_6_chars)) }
                                } else null,
                                singleLine = true,
                                enabled = !isBusy,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = if (authMode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (authMode == AuthMode.SIGN_IN) submitEmailAuth()
                                    }
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_password_input")
                            )

                            AnimatedVisibility(visible = authMode == AuthMode.SIGN_UP) {
                                OutlinedTextField(
                                    value = confirmPassword,
                                    onValueChange = { confirmPassword = it },
                                    label = { Text(stringResource(R.string.confirm_password_label)) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Lock, contentDescription = null)
                                    },
                                    visualTransformation = if (showPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    singleLine = true,
                                    enabled = !isBusy,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitEmailAuth() }
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_confirm_password_input")
                                )
                            }

                            if (authMode == AuthMode.SIGN_IN) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = {
                                            errorMessage = null
                                            infoMessage = null
                                            isEmailBusy = true
                                            val loc = LocaleHelper.localizedContext(context)
                                            scope.launch {
                                                val res = GoogleAuthHelper.sendPasswordReset(email, context)
                                                isEmailBusy = false
                                                res.onSuccess {
                                                    infoMessage = loc.getString(R.string.info_reset_link_sent, email.trim())
                                                }.onFailure { err ->
                                                    errorMessage = err.message ?: loc.getString(R.string.err_unable_send_reset)
                                                }
                                            }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("forgot_password_button")
                                    ) {
                                        Text(stringResource(R.string.forgot_password), color = palette.brandAccentStrong)
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = !errorMessage.isNullOrBlank(),
                                enter = fadeIn(tween(200)) + expandVertically(),
                                exit = fadeOut(tween(150)) + shrinkVertically()
                            ) {
                                AuthBanner(text = errorMessage.orEmpty(), isError = true)
                            }
                            AnimatedVisibility(
                                visible = !infoMessage.isNullOrBlank(),
                                enter = fadeIn(tween(200)) + expandVertically(),
                                exit = fadeOut(tween(150)) + shrinkVertically()
                            ) {
                                AuthBanner(text = infoMessage.orEmpty(), isError = false)
                            }

                            val (submitInteraction, submitScale) = rememberPressScale()
                            Button(
                                onClick = { submitEmailAuth() },
                                enabled = !isBusy,
                                interactionSource = submitInteraction,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .graphicsLayer {
                                        scaleX = submitScale
                                        scaleY = submitScale
                                    }
                                    .testTag("email_auth_submit_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (authMode == AuthMode.SIGN_IN) palette.actionPrimaryBg else Blue600,
                                    contentColor = PureWhite
                                )
                            ) {
                                if (isEmailBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = PureWhite,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = if (authMode == AuthMode.SIGN_IN) {
                                            stringResource(R.string.signing_in)
                                        } else {
                                            stringResource(R.string.creating_account)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                } else {
                                    Text(
                                        text = if (authMode == AuthMode.SIGN_IN) {
                                            stringResource(R.string.sign_in_with_email)
                                        } else {
                                            stringResource(R.string.sign_up_with_email)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = palette.borderStrong)
                                Text(
                                    text = stringResource(R.string.or_continue_with),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = palette.borderStrong)
                            }

                            val (googleInteraction, googleScale) = rememberPressScale()
                            OutlinedButton(
                                onClick = {
                                    errorMessage = null
                                    infoMessage = null
                                    isGoogleBusy = true
                                    GoogleAuthHelper.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isGoogleBusy = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isGoogleBusy = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { hint ->
                                            isGoogleBusy = false
                                            if (!hint.isNullOrBlank()) {
                                                errorMessage = hint
                                            }
                                        }
                                    )
                                },
                                enabled = !isBusy,
                                interactionSource = googleInteraction,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, palette.hairline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = palette.surface,
                                    contentColor = palette.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .graphicsLayer {
                                        scaleX = googleScale
                                        scaleY = googleScale
                                    }
                                    .testTag("google_sign_in_button")
                            ) {
                                if (isGoogleBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = palette.textPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(stringResource(R.string.connecting_google), style = MaterialTheme.typography.labelLarge)
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = palette.brandAccentStrong,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.sign_in_with_google),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.auth_footer_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                    }
                }

                StaggeredEntrance(index = 3) {
                    PlatformLinksCard(compact = true)
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguagePickerDialog(
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { option ->
                showLanguageDialog = false
                LocaleHelper.setAppLanguage(context, option.tag)
            }
        )
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { mode ->
                showThemeDialog = false
                ThemeHelper.setThemeMode(context, mode)
            }
        )
    }
}

@Composable
private fun EmailVerificationCard(
    email: String,
    isBusy: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onCheckVerified: () -> Unit,
    onResend: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = MaterialTheme.cadenceColors
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        border = BorderStroke(1.dp, palette.borderStrong),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = palette.warningBg,
                shape = RoundedCornerShape(999.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MarkEmailUnread,
                        contentDescription = null,
                        tint = palette.warningFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.email_verification_required),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.warningFg
                    )
                }
            }

            Text(
                text = stringResource(R.string.verify_email_title),
                style = MaterialTheme.typography.headlineMedium,
                color = palette.textPrimary
            )

            Text(
                text = stringResource(R.string.verify_email_sent_body, email),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            if (!errorMessage.isNullOrBlank()) {
                AuthBanner(text = errorMessage, isError = true)
            }
            if (!infoMessage.isNullOrBlank()) {
                AuthBanner(text = infoMessage, isError = false)
            }

            Button(
                onClick = onCheckVerified,
                enabled = !isBusy,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = palette.actionPrimaryBg, contentColor = PureWhite),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verify_check_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = PureWhite,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.verify_email_check_button))
            }

            OutlinedButton(
                onClick = onResend,
                enabled = !isBusy,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("resend_verification_button")
            ) {
                Text(stringResource(R.string.verify_email_resend_button))
            }

            TextButton(
                onClick = onSignOut,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("verify_sign_out_button")
            ) {
                Text(stringResource(R.string.use_another_account), color = palette.textSecondary)
            }
        }
    }
}

@Composable
private fun AuthBanner(
    text: String,
    isError: Boolean
) {
    val palette = MaterialTheme.cadenceColors
    val fg = if (isError) palette.dangerFg else palette.successFg
    Surface(
        color = if (isError) palette.dangerBg else palette.successBg,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = fg,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        )
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.cadenceColors
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.surface else Color.Transparent,
        animationSpec = tween(220),
        label = "auth_tab_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) palette.textPrimary else palette.textSecondary,
        animationSpec = tween(220),
        label = "auth_tab_fg"
    )
    Surface(
        color = bgColor,
        shape = MaterialTheme.shapes.small,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}
