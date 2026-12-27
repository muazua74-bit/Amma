package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.CurrencyCode
import com.example.data.model.PendingWorkspaceSetup
import com.example.ui.components.GapmanLogoBadge
import com.example.ui.components.currencyAccentColor
import com.example.ui.components.currencyBadgeContainer
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralNegative
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnEmerald
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

private enum class AuthMode(val label: String, val tag: String) {
    LOGIN("Log In", "auth_tab_login"),
    SIGNUP("Sign Up", "auth_tab_signup")
}

@Composable
fun AuthScreen(
    onAuthSuccess: (PendingWorkspaceSetup?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var signupDisplayName by remember { mutableStateOf("") }
    var signupBusinessName by remember { mutableStateOf("") }
    var signupCurrency by remember { mutableStateOf(CurrencyCode.USD) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess(null)
            },
            onUnauthenticated = { isCheckingSession = false },
            scope = scope
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_trade_corridor_1798333786297)
    } else null

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmeraldPrimary,
        unfocusedBorderColor = ObsidianBorder,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Full-bleed atmospheric trade corridor visual
        AsyncImage(
            model = R.drawable.img_trade_corridor_1798333786297,
            contentDescription = "Global trade corridors illustration",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .align(Alignment.TopCenter)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to ObsidianBg.copy(alpha = 0.2f),
                            0.55f to ObsidianBg.copy(alpha = 0.58f),
                            1.0f to ObsidianBg
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Brand Mark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GapmanLogoBadge(size = 42.dp)
                Column {
                    Text(
                        text = "GAPMAN",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 2.2.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "GLOBAL TRADE & FX WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(64.dp))

            // Headline & Currency Chips
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CurrencyCode.entries.forEach { code ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = currencyBadgeContainer(code).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, currencyAccentColor(code).copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${code.symbol} ${code.code}",
                                style = MaterialTheme.typography.labelSmall,
                                color = currencyAccentColor(code),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = if (authMode == AuthMode.LOGIN) {
                        "Welcome back to GAPMAN."
                    } else {
                        "Create your global workspace."
                    },
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (authMode == AuthMode.LOGIN) {
                        "Sign in to access your synced Naira, Yuan, and Dollar pools."
                    } else {
                        "Set your workspace name and primary currency to get started."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }

            // Segmented Log In / Sign Up Switcher
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthMode.entries.forEach { mode ->
                        val selected = authMode == mode
                        Surface(
                            onClick = {
                                errorMessage = null
                                authMode = mode
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldContainer else Color.Transparent,
                            border = if (selected) {
                                BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f))
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(mode.tag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) EmeraldBright else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Mode-Specific Auth Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = authMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "authModeCard",
                    modifier = Modifier.padding(18.dp)
                ) { mode ->
                    when (mode) {
                        AuthMode.LOGIN -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                AuthFeatureRow(
                                    icon = Icons.Rounded.CurrencyExchange,
                                    accent = EmeraldBright,
                                    title = "Real-Time FX Rates",
                                    subtitle = "Live NGN, CNY & USD mid-market conversions"
                                )
                                AuthFeatureRow(
                                    icon = Icons.Rounded.VerifiedUser,
                                    accent = ChampagneGold,
                                    title = "KYC & Virtual Cards",
                                    subtitle = "Track compliance status, transfer drafts & card requests"
                                )
                                AuthFeatureRow(
                                    icon = Icons.Rounded.Lock,
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    title = "Secured Cloud Ledger",
                                    subtitle = "Per-account isolated Firestore database"
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = GoldContainer,
                                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = "Admin security info",
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Admin & returning users sign in securely with Google. Hardcoded passwords are not stored in the app for security.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ChampagneGold
                                        )
                                    }
                                }
                            }
                        }

                        AuthMode.SIGNUP -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = signupDisplayName,
                                    onValueChange = { if (it.length <= 60) signupDisplayName = it },
                                    label = { Text("Username / Display Name") },
                                    placeholder = { Text("e.g. Gapman") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_display_name_input")
                                )
                                OutlinedTextField(
                                    value = signupBusinessName,
                                    onValueChange = { if (it.length <= 80) signupBusinessName = it },
                                    label = { Text("Business / Brand Name") },
                                    placeholder = { Text("e.g. GAPMAN Global Trade") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_business_name_input")
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Primary Display Currency",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CurrencyCode.entries.forEach { code ->
                                            val selected = signupCurrency == code
                                            Surface(
                                                onClick = { signupCurrency = code },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "${code.symbol} ${code.code}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) EmeraldBright else TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = "Passwordless security: complete account creation with your Google identity — no password to leak or reset.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralContainer,
                    border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralNegative,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val setupPayload = if (authMode == AuthMode.SIGNUP) {
                        val name = signupDisplayName.trim()
                        val business = signupBusinessName.trim()
                        if (name.isEmpty()) {
                            errorMessage = "Enter a username or display name to create your workspace."
                            return@Button
                        }
                        PendingWorkspaceSetup(
                            displayName = name,
                            businessName = business.ifEmpty { "GAPMAN Global Trade" },
                            defaultCurrency = signupCurrency
                        )
                    } else null

                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess(setupPayload)
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = OnEmerald,
                    disabledContainerColor = EmeraldPrimary.copy(alpha = 0.5f),
                    disabledContentColor = OnEmerald
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading || isCheckingSession) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = OnEmerald,
                        strokeWidth = 2.4.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isLoading) "Authenticating..." else "Checking session...",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = if (authMode == AuthMode.LOGIN) Icons.Rounded.AccountCircle else Icons.Rounded.PersonAdd,
                        contentDescription = authMode.label,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (authMode == AuthMode.LOGIN) {
                            "Log In with Google"
                        } else {
                            "Sign Up with Google"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Text(
                text = "Trade planning & marketing ledger workspace. Not connected to live bank accounts or real-money transfers.",
                style = MaterialTheme.typography.bodySmall,
                color = TextTertiary
            )
        }
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ObsidianSurfaceHigh)
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
