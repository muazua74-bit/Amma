package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOutUser
import com.example.data.firebase.GapmanRepository
import com.example.data.model.CurrencyCode
import com.example.data.model.CurrencyWallet
import com.example.data.model.LedgerEntry
import com.example.data.model.PendingWorkspaceSetup
import com.example.data.model.TransactionType
import com.example.data.model.UiState
import com.example.data.remote.FxRepository
import com.example.ui.components.GapmanLogoBadge
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ConvertScreen
import com.example.ui.screens.KycHubScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.TransferScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.screens.VirtualCardsScreen
import com.example.ui.sheets.AddRecipientSheet
import com.example.ui.sheets.EditProfileSheet
import com.example.ui.sheets.EditWalletSheet
import com.example.ui.sheets.RecordEntrySheet
import com.example.ui.sheets.TransactionDetailSheet
import com.example.ui.state.GapmanViewModel
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class GapmanTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    VAULT(
        "Vault",
        Icons.Rounded.AccountBalanceWallet,
        Icons.Outlined.AccountBalanceWallet,
        "nav_vault"
    ),
    TRANSFER(
        "Transfer",
        Icons.AutoMirrored.Rounded.Send,
        Icons.AutoMirrored.Outlined.Send,
        "nav_transfer"
    ),
    CONVERT(
        "Convert",
        Icons.Rounded.CurrencyExchange,
        Icons.Outlined.CurrencyExchange,
        "nav_convert"
    ),
    CARDS(
        "Cards",
        Icons.Rounded.CreditCard,
        Icons.Outlined.CreditCard,
        "nav_cards"
    ),
    KYC(
        "KYC",
        Icons.Rounded.VerifiedUser,
        Icons.Outlined.VerifiedUser,
        "nav_kyc"
    )
}

private const val ADMIN_EMAIL = "muazua74@gmail.com"

@Composable
fun GapmanApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingSignup by remember { mutableStateOf<PendingWorkspaceSetup?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                pendingSignup = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { setup ->
                pendingSignup = setup
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val isVerifiedAdmin = user.isEmailVerified &&
            user.email.equals(ADMIN_EMAIL, ignoreCase = true)
        key(user.uid) {
            AuthenticatedGapmanShell(
                currentUserId = user.uid,
                googleDisplayName = user.displayName,
                googleEmail = user.email,
                pendingSetup = pendingSignup,
                isAdmin = isVerifiedAdmin
            )
        }
    }
}

@Composable
private fun AuthenticatedGapmanShell(
    currentUserId: String,
    googleDisplayName: String?,
    googleEmail: String?,
    pendingSetup: PendingWorkspaceSetup?,
    isAdmin: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GapmanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GapmanViewModel(
                    repository = GapmanRepository(db),
                    fxRepository = FxRepository(),
                    currentUserId = currentUserId,
                    googleDisplayName = googleDisplayName,
                    googleEmail = googleEmail,
                    pendingSetup = pendingSetup
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val walletsState by viewModel.walletsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val kycState by viewModel.kycState.collectAsStateWithLifecycle()
    val cardsState by viewModel.cardsState.collectAsStateWithLifecycle()
    val recipientsState by viewModel.recipientsState.collectAsStateWithLifecycle()
    val fxState by viewModel.fxState.collectAsStateWithLifecycle()
    val isBalanceVisible by viewModel.isBalanceVisible.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(GapmanTab.VAULT) }
    var showFullLedger by remember { mutableStateOf(false) }
    var recordSheetType by remember { mutableStateOf<TransactionType?>(null) }
    var editingWallet by remember { mutableStateOf<CurrencyWallet?>(null) }
    var selectedEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddRecipient by remember { mutableStateOf(false) }

    BackHandler(enabled = showFullLedger || currentTab != GapmanTab.VAULT) {
        if (showFullLedger) {
            showFullLedger = false
        } else {
            currentTab = GapmanTab.VAULT
        }
    }

    val performSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val profile = (profileState as? UiState.Success)?.data
    val displayCurrency = CurrencyCode.fromCode(profile?.defaultCurrency ?: CurrencyCode.USD.code)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        GapmanTab.entries.forEach { tab ->
                            val selected = !showFullLedger && currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    showFullLedger = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        header = {
                            GapmanLogoBadge(
                                size = 38.dp,
                                modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                            )
                        }
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        GapmanTab.entries.forEach { tab ->
                            val selected = !showFullLedger && currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    showFullLedger = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = EmeraldBright,
                                    selectedTextColor = EmeraldBright,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val activeKey = if (showFullLedger) "LEDGER" else currentTab.name
                    Crossfade(
                        targetState = activeKey,
                        animationSpec = tween(220),
                        label = "tabCrossfade",
                        modifier = Modifier.widthIn(max = 760.dp)
                    ) { screenKey ->
                        when (screenKey) {
                            "LEDGER" -> LedgerScreen(
                                transactionsState = transactionsState,
                                displayCurrency = displayCurrency,
                                fxRates = fxState.rates,
                                onOpenLogEntry = { recordSheetType = TransactionType.EXPENSE },
                                onSelectTransaction = { entry -> selectedEntry = entry }
                            )
                            GapmanTab.VAULT.name -> VaultScreen(
                                profileState = profileState,
                                walletsState = walletsState,
                                transactionsState = transactionsState,
                                fxRates = fxState.rates,
                                isFxRefreshing = fxState.isRefreshing,
                                isBalanceVisible = isBalanceVisible,
                                isAdmin = isAdmin,
                                onToggleBalanceVisibility = viewModel::toggleBalanceVisibility,
                                onRefreshFx = viewModel::refreshFxRates,
                                onSelectDisplayCurrency = viewModel::setDefaultCurrency,
                                onOpenConvert = { currentTab = GapmanTab.CONVERT },
                                onOpenTransfer = { currentTab = GapmanTab.TRANSFER },
                                onOpenCards = { currentTab = GapmanTab.CARDS },
                                onOpenLogEntry = { type -> recordSheetType = type },
                                onOpenKyc = { currentTab = GapmanTab.KYC },
                                onOpenLedger = { showFullLedger = true },
                                onEditWallet = { wallet -> editingWallet = wallet },
                                onSelectTransaction = { entry -> selectedEntry = entry },
                                onSignOut = performSignOut
                            )
                            GapmanTab.TRANSFER.name -> TransferScreen(
                                walletsState = walletsState,
                                recipientsState = recipientsState,
                                transactionsState = transactionsState,
                                fxRates = fxState.rates,
                                isBusy = isBusy,
                                onSubmitTransfer = viewModel::submitTransfer,
                                onAddRecipientClick = { showAddRecipient = true },
                                onDeleteRecipient = viewModel::deleteRecipient,
                                onOpenFullLedger = { showFullLedger = true },
                                onSelectTransaction = { entry -> selectedEntry = entry }
                            )
                            GapmanTab.CONVERT.name -> ConvertScreen(
                                walletsState = walletsState,
                                fxRates = fxState.rates,
                                isFxRefreshing = fxState.isRefreshing,
                                isBusy = isBusy,
                                onRefreshFx = viewModel::refreshFxRates,
                                onExecuteSwap = { from, to, minor, note ->
                                    viewModel.convertBetweenPools(from, to, minor, note)
                                }
                            )
                            GapmanTab.CARDS.name -> VirtualCardsScreen(
                                profileState = profileState,
                                cardsState = cardsState,
                                isBusy = isBusy,
                                onRequestCard = viewModel::requestVirtualCard,
                                onToggleCardStatus = viewModel::toggleCardStatus,
                                onDeleteCard = viewModel::deleteCardRequest
                            )
                            GapmanTab.KYC.name -> KycHubScreen(
                                profileState = profileState,
                                kycState = kycState,
                                isBusy = isBusy,
                                isAdmin = isAdmin,
                                onSaveKyc = viewModel::saveKyc,
                                onEditProfileClick = { showEditProfile = true },
                                onSelectDefaultCurrency = viewModel::setDefaultCurrency,
                                onSignOut = performSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheets
    val activeRecordType = recordSheetType
    if (activeRecordType != null) {
        RecordEntrySheet(
            initialType = activeRecordType,
            onDismiss = { recordSheetType = null },
            onSubmit = viewModel::recordEntry
        )
    }

    val walletToEdit = editingWallet
    if (walletToEdit != null) {
        EditWalletSheet(
            wallet = walletToEdit,
            onDismiss = { editingWallet = null },
            onSave = { label, budgetMinor ->
                viewModel.updateWalletSettings(walletToEdit.currencyCode, label, budgetMinor)
            }
        )
    }

    val activeEntry = selectedEntry
    if (activeEntry != null) {
        TransactionDetailSheet(
            entry = activeEntry,
            onDismiss = { selectedEntry = null },
            onDelete = { viewModel.deleteTransaction(activeEntry.id) }
        )
    }

    if (showEditProfile) {
        EditProfileSheet(
            profile = profile,
            onDismiss = { showEditProfile = false },
            onSave = viewModel::updateProfile
        )
    }

    if (showAddRecipient) {
        AddRecipientSheet(
            onDismiss = { showAddRecipient = false },
            onSave = viewModel::saveRecipient
        )
    }
}
