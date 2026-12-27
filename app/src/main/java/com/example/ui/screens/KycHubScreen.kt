package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CurrencyCode
import com.example.data.model.KycDocumentType
import com.example.data.model.KycProfile
import com.example.data.model.KycStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.theme.ChampagneGold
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
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KycHubScreen(
    profileState: UiState<UserProfile?>,
    kycState: UiState<KycProfile?>,
    isBusy: Boolean,
    isAdmin: Boolean = false,
    onSaveKyc: (
        fullName: String,
        businessName: String,
        businessCountry: String,
        registrationRef: String,
        corridorFocus: String,
        documentType: KycDocumentType,
        documentFileName: String?,
        submitForReview: Boolean
    ) -> Unit,
    onEditProfileClick: () -> Unit,
    onSelectDefaultCurrency: (CurrencyCode) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val kyc = (kycState as? UiState.Success)?.data
    val kycStatus = KycStatus.fromWire(profile?.kycStatus ?: KycStatus.UNVERIFIED.wire)
    val defaultCurrency = CurrencyCode.fromCode(profile?.defaultCurrency ?: CurrencyCode.USD.code)

    var fullName by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var businessCountry by remember { mutableStateOf("Nigeria") }
    var registrationRef by remember { mutableStateOf("") }
    var corridorFocus by remember { mutableStateOf("Nigeria ↔ China ↔ USA") }
    var documentType by remember { mutableStateOf(KycDocumentType.BUSINESS_CERT) }
    var documentFileName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(kyc, profile) {
        if (kyc != null) {
            fullName = kyc.fullName
            businessName = kyc.businessName
            businessCountry = kyc.businessCountry
            registrationRef = kyc.registrationRef
            corridorFocus = kyc.corridorFocus
            documentType = kyc.documentTypeEnum
            documentFileName = kyc.documentFileName
        } else if (profile != null && fullName.isEmpty()) {
            fullName = profile.displayName
            businessName = profile.businessName
        }
    }

    // Zero-permission Android Photo Picker (compliant with Google Play policy)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val resolvedName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull() ?: "compliance_doc_selected.jpg"
            documentFileName = resolvedName.take(120)
        }
    }

    val completedSteps = listOf(
        fullName.trim().length >= 2 && businessName.trim().length >= 2,
        businessCountry.trim().length >= 2 && registrationRef.trim().length >= 2,
        documentFileName != null,
        kycStatus == KycStatus.PENDING
    ).count { it }

    val shieldPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_kyc_shield_1798333787263)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header + Shield Visual
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_kyc_shield_1798333787263,
                        contentDescription = "Compliance verification shield",
                        placeholder = shieldPainter,
                        error = shieldPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, ChampagneGold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (kycStatus == KycStatus.PENDING) GoldContainer else ObsidianSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (kycStatus == KycStatus.PENDING) ChampagneGold.copy(alpha = 0.6f) else ObsidianBorder
                            )
                        ) {
                            Text(
                                text = kycStatus.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kycStatus == KycStatus.PENDING) ChampagneGold else TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Business KYC Profile",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$completedSteps of 4 verification steps completed",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { completedSteps / 4f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = if (kycStatus == KycStatus.PENDING) ChampagneGold else EmeraldPrimary,
                            trackColor = ObsidianSurfaceHigh
                        )
                    }
                }
            }
        }

        // KYC Compliance Form
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Corridor Compliance Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Store non-sensitive trade workspace details for NGN, CNY, and USD marketing operations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurfaceHigh,
                        unfocusedContainerColor = ObsidianSurfaceHigh
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { if (it.length <= 80) fullName = it },
                        label = { Text("Authorized Contact Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_full_name_input")
                    )
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { if (it.length <= 100) businessName = it },
                        label = { Text("Business / Brand Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_business_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = businessCountry,
                            onValueChange = { if (it.length <= 60) businessCountry = it },
                            label = { Text("Country") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = registrationRef,
                            onValueChange = { if (it.length <= 40) registrationRef = it },
                            label = { Text("Trade Ref #") },
                            placeholder = { Text("GM-2026-01") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kyc_ref_input")
                        )
                    }
                    OutlinedTextField(
                        value = corridorFocus,
                        onValueChange = { if (it.length <= 80) corridorFocus = it },
                        label = { Text("Primary Marketing Corridor") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Supporting Record Type",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KycDocumentType.entries.forEach { doc ->
                            val selected = doc == documentType
                            FilterChip(
                                selected = selected,
                                onClick = { documentType = doc },
                                label = { Text(doc.label, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ObsidianSurfaceHigh,
                                    labelColor = TextSecondary,
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = EmeraldBright
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianBorder,
                                    selectedBorderColor = EmeraldBright.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }

                    // Local Zero-Permission Photo Picker
                    Surface(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (documentFileName != null) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kyc_pick_document_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (documentFileName != null) Icons.Rounded.CheckCircle else Icons.Rounded.UploadFile,
                                contentDescription = "Select document image",
                                tint = if (documentFileName != null) EmeraldBright else ChampagneGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = documentFileName ?: "Attach Document Reference Image",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (documentFileName != null) {
                                        "Filename saved locally — tap to change"
                                    } else {
                                        "Uses Android Photo Picker (no raw upload)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextTertiary
                                )
                            }
                        }
                    }

                    val canSubmit = fullName.trim().length >= 2 &&
                        businessName.trim().length >= 2 &&
                        businessCountry.trim().length >= 2 &&
                        registrationRef.trim().length >= 2 &&
                        corridorFocus.trim().length >= 2

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveKyc(
                                    fullName, businessName, businessCountry, registrationRef,
                                    corridorFocus, documentType, documentFileName, false
                                )
                            },
                            enabled = !isBusy && canSubmit,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Text("Save Draft", color = TextSecondary)
                        }
                        Button(
                            onClick = {
                                onSaveKyc(
                                    fullName, businessName, businessCountry, registrationRef,
                                    corridorFocus, documentType, documentFileName, true
                                )
                            },
                            enabled = !isBusy && canSubmit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = OnEmerald,
                                disabledContainerColor = ObsidianSurfaceHigh,
                                disabledContentColor = TextTertiary
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(50.dp)
                                .testTag("kyc_submit_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = OnEmerald,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (kycStatus == KycStatus.PENDING) "Update Submission" else "Submit for Review",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Workspace Account & Settings
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = profile?.displayName ?: "Gapman",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isAdmin) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = GoldContainer,
                                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "ADMIN",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = ChampagneGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = profile?.email?.ifEmpty { "Google Account Connected" } ?: "Google Account Connected",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        IconButton(
                            onClick = onEditProfileClick,
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit workspace profile",
                                tint = EmeraldBright
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = "Cloud database synced",
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Firebase Firestore connected & isolated per account",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBright
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Primary Display Currency",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurrencyCode.entries.forEach { code ->
                                val selected = code == defaultCurrency
                                Surface(
                                    onClick = { onSelectDefaultCurrency(code) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) EmeraldContainer else ObsidianSurfaceHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) EmeraldBright.copy(alpha = 0.6f) else ObsidianBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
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
                        text = "Compliance Note: GAPMAN helps simplify international marketing budgeting and FX rate planning. It does not connect to live bank accounts or execute real money transfers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary
                    )

                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CoralNegative.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("kyc_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = CoralNegative,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = CoralNegative, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
