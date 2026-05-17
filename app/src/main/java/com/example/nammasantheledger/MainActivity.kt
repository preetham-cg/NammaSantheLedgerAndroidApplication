package com.example.nammasantheledger

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.nammasantheledger.data.CustomerBalance
import com.example.nammasantheledger.data.LedgerDatabase
import com.example.nammasantheledger.data.LedgerRepository
import com.example.nammasantheledger.data.LedgerTransaction
import com.example.nammasantheledger.data.TYPE_CREDIT
import com.example.nammasantheledger.data.TransactionWithCustomer
import kotlinx.coroutines.delay
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: LedgerViewModel by viewModels {
        LedgerViewModelFactory(
            LedgerRepository(LedgerDatabase.get(applicationContext).ledgerDao())
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AppRoot(viewModel) }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Customers("Customers", Icons.Default.People),
    History("History", Icons.Default.History),
    Settings("Settings", Icons.Default.Settings)
}

private enum class HistoryFilter { Today, Week, Month }

@Composable
private fun AppRoot(viewModel: LedgerViewModel) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("namma_santhe_auth", Context.MODE_PRIVATE) }
    var themeMode by remember { mutableStateOf(prefs.getString("theme_mode", "system").orEmpty()) }
    val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    NammaSantheTheme(darkTheme = darkTheme) {
        AppGate(
            viewModel = viewModel,
            themeMode = themeMode,
            onThemeModeChange = {
                themeMode = it
                prefs.edit().putString("theme_mode", it).apply()
            }
        )
    }
}

@Composable
private fun AppGate(
    viewModel: LedgerViewModel,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("namma_santhe_auth", Context.MODE_PRIVATE) }
    var hasPin by remember { mutableStateOf(prefs.contains("pin_hash")) }
    var unlocked by remember { mutableStateOf(!hasPin) }
    var loading by remember { mutableStateOf(true) }
    var resetting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(5_000)
        loading = false
    }

    when {
        loading -> BrandedSplash()
        !hasPin -> PinSetupScreen { adminId, pin ->
            prefs.edit()
                .putString("admin_id_hash", hashText(adminId.lowercase()))
                .putString("pin_hash", hashText(pin))
                .apply()
            hasPin = true
            unlocked = true
        }
        resetting -> ResetCredentialsScreen(
            savedAdminHash = prefs.getString("admin_id_hash", hashText("admin")).orEmpty(),
            savedPinHash = prefs.getString("pin_hash", "").orEmpty(),
            onCancel = { resetting = false },
            onReset = { newAdminId, newPin ->
                prefs.edit()
                    .putString("admin_id_hash", hashText(newAdminId.lowercase()))
                    .putString("pin_hash", hashText(newPin))
                    .apply()
                resetting = false
                unlocked = false
            }
        )
        !unlocked -> PinUnlockScreen(
            savedAdminHash = prefs.getString("admin_id_hash", hashText("admin")).orEmpty(),
            savedPinHash = prefs.getString("pin_hash", "").orEmpty(),
            onUnlocked = { unlocked = true },
            onResetPin = { resetting = true }
        )
        else -> LedgerApp(
            viewModel = viewModel,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onLock = { unlocked = false }
        )
    }
}

@Composable
private fun BrandedSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .background(MaterialTheme.colorScheme.onPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("NS", color = MaterialTheme.colorScheme.primary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
            Text("Namma Santhe Ledger", color = MaterialTheme.colorScheme.onPrimary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Secure market-day khata", color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f))
        }
    }
}

@Composable
private fun PinSetupScreen(
    onPinSaved: (String, String) -> Unit
) {
    var adminId by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = "Create Admin Login",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = adminId,
            onValueChange = {
                adminId = it
                error = ""
            },
            label = { Text("Admin ID") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = {
                pin = it
                error = ""
            },
            label = { Text("PIN") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (error.isNotBlank()) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                when {
                    adminId.isBlank() ->
                        error = "Admin ID required"

                    pin.length < 4 ->
                        error = "Use at least 4 digits"

                    else ->
                        onPinSaved(adminId, pin)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Admin Login")
        }
    }
}



@Composable
private fun PinUnlockScreen(
    savedAdminHash: String,
    savedPinHash: String,
    onUnlocked: () -> Unit,
    onResetPin: () -> Unit
) {
    var adminId by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AuthCard("Admin Login") {
        OutlinedTextField(
            adminId,
            { adminId = it.trim(); error = "" },
            label = { Text("Admin ID") },
            singleLine = true
        )
        PinField(pin, { pin = it; error = "" }, "PIN")
        ErrorText(error)
        Button(
            onClick = {
                when {
                    hashText(adminId.lowercase()) != savedAdminHash -> error = "Wrong admin ID"
                    hashText(pin) != savedPinHash -> error = "Wrong PIN"
                    else -> onUnlocked()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Open Ledger") }
        TextButton(onClick = onResetPin, modifier = Modifier.fillMaxWidth()) {
            Text("Reset Admin ID / PIN")
        }
    }
}

@Composable
private fun ResetCredentialsScreen(
    savedAdminHash: String,
    savedPinHash: String,
    onCancel: () -> Unit,
    onReset: (String, String) -> Unit
) {
    var oldAdminId by remember { mutableStateOf("") }
    var oldPin by remember { mutableStateOf("") }
    var newAdminId by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    AuthCard("Reset Admin Login") {
        OutlinedTextField(oldAdminId, { oldAdminId = it.trim(); error = "" }, label = { Text("Previous admin ID") }, singleLine = true)
        PinField(oldPin, { oldPin = it; error = "" }, "Previous PIN")
        OutlinedTextField(newAdminId, { newAdminId = it.trim(); error = "" }, label = { Text("New admin ID") }, singleLine = true)
        PinField(newPin, { newPin = it; error = "" }, "New PIN")
        ErrorText(error)
        Button(
            onClick = {
                when {
                    hashText(oldAdminId.lowercase()) != savedAdminHash -> error = "Previous admin ID is wrong"
                    hashText(oldPin) != savedPinHash -> error = "Previous PIN is wrong"
                    newAdminId.isBlank() -> error = "New admin ID required"
                    newPin.length < 4 -> error = "Use at least 4 digits"
                    else -> onReset(newAdminId, newPin)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Reset Login") }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
    }
}

@Composable
private fun AuthCard(title: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                content()
            }
        }
    }
}

@Composable
private fun PinField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { ch -> ch.isDigit() }.take(6)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true
    )
}

@Composable
private fun ErrorText(error: String) {
    AnimatedVisibility(error.isNotBlank()) {
        Text(error, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
@OptIn(androidx.compose.animation.ExperimentalAnimationApi::class)
private fun LedgerApp(
    viewModel: LedgerViewModel,
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    onLock: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by remember { mutableStateOf(MainTab.Home) }
    var detailCustomer by remember { mutableStateOf<CustomerBalance?>(null) }
    var kannada by remember {
        mutableStateOf(
            context.getSharedPreferences("namma_santhe_auth", Context.MODE_PRIVATE)
                .getBoolean("kn", false)
        )
    }
    val prefs = remember { context.getSharedPreferences("namma_santhe_auth", Context.MODE_PRIVATE) }
    val profile = rememberProfileState(prefs)

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item && detailCustomer == null,
                        onClick = {
                            detailCustomer = null
                            tab = item
                        },
                        icon = { Icon(item.icon, item.label) },
                        label = { Text(navLabel(item, kannada)) }
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    detailCustomer = null
                    tab = MainTab.Home
                    viewModel.clearSelectedCustomer()
                },
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text(if (kannada) "ತ್ವರಿತ ಸೇರಿಸಿ" else "Quick Add") }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        AnimatedContent(
            targetState = detailCustomer != null to tab,
            label = "screen"
        ) {
            Box(Modifier.padding(padding)) {
                val customer = detailCustomer
                if (customer != null) {
                    CustomerDetailsScreen(
                        customer = customer,
                        transactions = state.selectedTransactions,
                        onBack = { detailCustomer = null },
                        onReminder = { sendReminder(context, customer) },
                        onCall = { callCustomer(context, customer.phone) }
                    )
                } else {
                    when (tab) {
                        MainTab.Home -> HomeScreen(
                            state = state,
                            kannada = kannada,
                            onNameChange = viewModel::updateCustomerName,
                            onPhoneChange = viewModel::updatePhone,
                            onKeyPress = viewModel::pressKey,
                            onAddCredit = viewModel::addCredit,
                            onPayment = viewModel::recordPayment,
                            onUpdateCustomer = viewModel::updateSelectedCustomer,
                            onNewCustomer = viewModel::clearSelectedCustomer
                        )

                        MainTab.Customers -> CustomersScreen(
                            state = state,
                            kannada = kannada,
                            onSearch = viewModel::updateSearch,
                            onOpen = {
                                viewModel.selectCustomer(it)
                                detailCustomer = it
                            },
                            onReminder = { sendReminder(context, it) },
                            onDelete = viewModel::deleteCustomer
                        )

                        MainTab.History -> HistoryScreen(
                            transactions = state.allTransactions,
                            kannada = kannada,
                            onShareText = {
                                shareLedgerText(
                                    context,
                                    state.allTransactions,
                                    profile.shopName
                                )
                            },
                            onExportPdf = {
                                exportLedgerPdf(
                                    context,
                                    state.allTransactions,
                                    profile.shopName
                                )
                            }
                        )

                        MainTab.Settings -> SettingsScreen(
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            kannada = kannada,
                            onKannadaChange = {
                                kannada = it
                                prefs.edit().putBoolean("kn", it).apply()
                            },
                            profile = profile,
                            onLock = onLock,
                            onShareText = {
                                shareLedgerText(
                                    context,
                                    state.allTransactions,
                                    profile.shopName
                                )
                            },
                            onExportPdf = {
                                exportLedgerPdf(
                                    context,
                                    state.allTransactions,
                                    profile.shopName
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun HomeScreen(
    state: LedgerUiState,
    kannada: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onKeyPress: (String) -> Unit,
    onAddCredit: () -> Unit,
    onPayment: () -> Unit,
    onUpdateCustomer: () -> Unit,
    onNewCustomer: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text(if (kannada) "ನಮಸ್ಕಾರ, ಮತ್ತೆ ಸ್ವಾಗತ" else "Namaskara, Welcome Back", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(formatDateFull(System.currentTimeMillis()), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.68f))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AnimatedSummaryCard("Outstanding", state.totalOutstanding, Color(0xFF2E8B57))
                AnimatedSummaryCard("Today Udari", state.todayCredit, Color(0xFF188E5A))
                AnimatedSummaryCard("Paid", state.todayPayments, Color(0xFFC44536))
            }
        }
        item {
            QuickEntryCard(
                state = state,
                kannada = kannada,
                onNameChange = onNameChange,
                onPhoneChange = onPhoneChange,
                onKeyPress = onKeyPress,
                onAddCredit = onAddCredit,
                onPayment = onPayment,
                onUpdateCustomer = onUpdateCustomer,
                onNewCustomer = onNewCustomer
            )
        }
        item {
            if (state.allTransactions.isEmpty()) EmptyState("No transactions yet") else RecentTransactions(state.allTransactions.take(5))
        }
    }
}

 @Composable
private fun AnimatedSummaryCard(
    title: String,
    amount: Int,
    accent: Color,
    modifier: Modifier = Modifier
) {
     val color by animateColorAsState(
         accent.copy(alpha = 0.16f),
         label = "summaryColor"
     )

     Card(
         modifier = modifier
             .width(110.dp)
             .height(100.dp),
         shape = RoundedCornerShape(22.dp),
         colors = CardDefaults.cardColors(
             containerColor = color,
             contentColor = Color.Unspecified
         ),
         elevation = CardDefaults.cardElevation(0.dp)
     ) {
         Box(
             modifier = Modifier
                 .fillMaxSize()
                 .background(Color.Transparent)
                 .padding(14.dp)
         ) {
             Text(
                 text = title,
                 fontSize = 12.sp,
                 color = Color.Black,
                 modifier = Modifier.align(Alignment.TopStart)
             )

             Text(
                 text = rupees(amount),
                 fontSize = 16.sp,
                 fontWeight = FontWeight.Bold,
                 color = accent,
                 maxLines = 1,
                 overflow = TextOverflow.Ellipsis,
                 modifier = Modifier.align(Alignment.BottomStart)
             )
         }
     }
 }

@Composable
private fun QuickEntryCard(
    state: LedgerUiState,
    kannada: Boolean,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onKeyPress: (String) -> Unit,
    onAddCredit: () -> Unit,
    onPayment: () -> Unit,
    onUpdateCustomer: () -> Unit,
    onNewCustomer: () -> Unit
) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(3.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (kannada) "ತ್ವರಿತ ದಾಖಲೆ" else "Quick Entry", fontWeight = FontWeight.Bold, fontSize = 19.sp)
            OutlinedTextField(state.selectedCustomerName, onNameChange, Modifier.fillMaxWidth(), label = { Text(if (kannada) "ಗ್ರಾಹಕ ಹೆಸರು" else "Customer name") }, singleLine = true)
            OutlinedTextField(state.selectedPhone, onPhoneChange, Modifier.fillMaxWidth(), label = { Text(if (kannada) "ಫೋನ್ ಸಂಖ್ಯೆ" else "Phone with country code") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true)
            AmountDisplay(state.amountText)
            NumericKeypad(onKeyPress)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAddCredit, modifier = Modifier.weight(1f)) { Text(if (kannada) "ಉದಾರಿ ಸೇರಿಸಿ" else "Add Udari") }
                OutlinedButton(onClick = onPayment, modifier = Modifier.weight(1f)) { Text(if (kannada) "ಪಾವತಿ" else "Payment") }
            }
            if (state.selectedCustomerId != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(onClick = onUpdateCustomer, modifier = Modifier.weight(1f)) { Text("Update Customer") }
                    OutlinedButton(onClick = onNewCustomer, modifier = Modifier.weight(1f)) { Text("New Customer") }
                }
            }
        }
    }
}

@Composable
private fun AmountDisplay(amountText: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(if (amountText.isBlank()) rupees(0) else rupees(amountText.toIntOrNull() ?: 0), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun NumericKeypad(onKeyPress: (String) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("C", "0", "DEL"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "keyScale")
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onKeyPress(key)
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier.weight(1f).height(58.dp).scale(scale),
                        shape = RoundedCornerShape(18.dp)
                    ) { Text(key, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun CustomersScreen(
    state: LedgerUiState,
    kannada: Boolean,
    onSearch: (String) -> Unit,
    onOpen: (CustomerBalance) -> Unit,
    onReminder: (CustomerBalance) -> Unit,
    onDelete: (CustomerBalance) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(if (kannada) "ಗ್ರಾಹಕರು" else "Customers", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = state.query,
                onValueChange = onSearch,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Search, null) },
                label = { Text(if (kannada) "ಗ್ರಾಹಕರನ್ನು ಹುಡುಕಿ" else "Search customer") },
                singleLine = true
            )
        }
        if (state.customers.isEmpty()) {
            item { EmptyState("No customers yet") }
        } else {
            items(state.customers, key = { it.customerId }) { customer ->
                CustomerRow(customer, state.query, onOpen, onReminder, onDelete)
            }
        }
    }
}

@Composable
private fun CustomerRow(
    customer: CustomerBalance,
    query: String,
    onOpen: (CustomerBalance) -> Unit,
    onReminder: (CustomerBalance) -> Unit,
    onDelete: (CustomerBalance) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen(customer) },
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                HighlightedName(customer.name, query)
                if (customer.phone.isNotBlank()) Text(customer.phone, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.64f))
            }
            Text(rupees(customer.balance), fontWeight = FontWeight.Bold, color = if (customer.balance > 0) Color(0xFF2E8B57) else Color(0xFFC44536))
            IconButton(onClick = { onReminder(customer) }, enabled = customer.balance > 0 && customer.phone.isNotBlank()) { Icon(Icons.Default.Share, null) }
            IconButton(onClick = { onDelete(customer) }) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun HighlightedName(name: String, query: String) {
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    if (query.isBlank()) {
        Text(name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        return
    }
    val index = name.lowercase().indexOf(query.lowercase())
    if (index < 0) {
        Text(name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        return
    }
    Text(buildAnnotatedString {
        append(name.substring(0, index))
        withStyle(SpanStyle(background = highlightColor, fontWeight = FontWeight.Bold)) {
            append(name.substring(index, index + query.length))
        }
        append(name.substring(index + query.length))
    }, fontSize = 17.sp)
}

@Composable
private fun CustomerDetailsScreen(
    customer: CustomerBalance,
    transactions: List<LedgerTransaction>,
    onBack: () -> Unit,
    onReminder: () -> Unit,
    onCall: () -> Unit
) {
    val totalUdari = transactions.filter { it.type == TYPE_CREDIT }.sumOf { it.amount }
    val totalPaid = transactions.filter { it.type != TYPE_CREDIT }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                Text(customer.name, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
            Text(customer.phone, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AnimatedSummaryCard("Outstanding", customer.balance, Color(0xFF2E8B57), Modifier.weight(1f))
                AnimatedSummaryCard("Total Udari", totalUdari, Color(0xFF188E5A), Modifier.weight(1f))
                AnimatedSummaryCard("Total Paid", totalPaid, Color(0xFFC44536), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onReminder, enabled = customer.phone.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, null)
                    Spacer(Modifier.size(8.dp))
                    Text("WhatsApp")
                }
                OutlinedButton(onClick = onCall, enabled = customer.phone.isNotBlank(), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Call, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Call")
                }
            }
        }
        if (transactions.isEmpty()) {
            item { EmptyState("No transactions yet") }
        } else {
            items(transactions, key = { it.id }) { TransactionRow(it) }
        }
    }
}

@Composable
private fun HistoryScreen(
    transactions: List<TransactionWithCustomer>,
    kannada: Boolean,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit
) {
    var filter by remember { mutableStateOf(HistoryFilter.Today) }
    val filtered = transactions.filter { isInFilter(it.createdAt, filter) }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text(if (kannada) "ವಹಿವಾಟು ಇತಿಹಾಸ" else "Transaction History", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HistoryFilter.entries.forEach {
                    AssistChip(onClick = { filter = it }, label = { Text(it.name) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onShareText, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Share Text")
                }
                Button(onClick = onExportPdf, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Download, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Export PDF")
                }
            }
        }
        if (filtered.isEmpty()) {
            item { EmptyState("No transactions yet") }
        } else {
            items(filtered, key = { it.id }) { TransactionWithCustomerRow(it) }
        }
    }
}

@Composable
private fun TransactionWithCustomerRow(transaction: TransactionWithCustomer) {
    TransactionShell(
        title = transaction.customerName,
        subtitle = formatTimestamp(transaction.createdAt),
        amount = transaction.amount,
        type = transaction.type
    )
}

@Composable
private fun TransactionRow(transaction: LedgerTransaction) {
    TransactionShell(
        title = if (transaction.type == TYPE_CREDIT) "Udari" else "Payment",
        subtitle = formatTimestamp(transaction.createdAt),
        amount = transaction.amount,
        type = transaction.type
    )
}

@Composable
private fun TransactionShell(title: String, subtitle: String, amount: Int, type: String) {
    val isCredit = type == TYPE_CREDIT
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
            Text("${if (isCredit) "+" else "-"}${rupees(amount)}", color = if (isCredit) Color(0xFF2E8B57) else Color(0xFFC44536), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RecentTransactions(transactions: List<TransactionWithCustomer>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Recent Transactions", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        transactions.forEach { TransactionWithCustomerRow(it) }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.AccountCircle, null, modifier = Modifier.size(54.dp), tint = MaterialTheme.colorScheme.primary)
            Text(message, fontWeight = FontWeight.Bold)
            Text("Start with a quick entry to build the ledger.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
        }
    }
}

private data class ProfileState(
    val shopName: String,
    val vendorName: String,
    val marketLocation: String,
    val updateShopName: (String) -> Unit,
    val updateVendorName: (String) -> Unit,
    val updateMarketLocation: (String) -> Unit
)

@Composable
private fun rememberProfileState(prefs: android.content.SharedPreferences): ProfileState {
    var shopName by remember { mutableStateOf(prefs.getString("shop", "Santhe Shop").orEmpty()) }
    var vendorName by remember { mutableStateOf(prefs.getString("vendor", "").orEmpty()) }
    var location by remember { mutableStateOf(prefs.getString("location", "").orEmpty()) }
    return ProfileState(
        shopName,
        vendorName,
        location,
        { shopName = it; prefs.edit().putString("shop", it).apply() },
        { vendorName = it; prefs.edit().putString("vendor", it).apply() },
        { location = it; prefs.edit().putString("location", it).apply() }
    )
}

@Composable
private fun SettingsScreen(
    themeMode: String,
    onThemeModeChange: (String) -> Unit,
    kannada: Boolean,
    onKannadaChange: (Boolean) -> Unit,
    profile: ProfileState,
    onLock: () -> Unit,
    onShareText: () -> Unit,
    onExportPdf: () -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(if (kannada) "ಸೆಟ್ಟಿಂಗ್ಸ್" else "Settings", fontSize = 26.sp, fontWeight = FontWeight.Bold) }
        item {
            SettingsCard("Profile") {
                OutlinedTextField(profile.shopName, profile.updateShopName, Modifier.fillMaxWidth(), label = { Text("Shop name") }, singleLine = true)
                OutlinedTextField(profile.vendorName, profile.updateVendorName, Modifier.fillMaxWidth(), label = { Text("Vendor name") }, singleLine = true)
                OutlinedTextField(profile.marketLocation, profile.updateMarketLocation, Modifier.fillMaxWidth(), label = { Text("Market location") }, singleLine = true)
            }
        }
        item {
            SettingsCard("Theme") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ThemeButton(
                        "System",
                        "system",
                        themeMode,
                        onThemeModeChange,
                        Modifier.weight(1f).height(56.dp)
                    )

                    ThemeButton(
                        "Light",
                        "light",
                        themeMode,
                        onThemeModeChange,
                        Modifier.weight(1f).height(56.dp)
                    )

                    ThemeButton(
                        "Dark",
                        "dark",
                        themeMode,
                        onThemeModeChange,
                        Modifier.weight(1f).height(56.dp)
                    )
                }
            }
        }
        item {
            SettingsCard("Language") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeButton("English", "en", if (kannada) "kn" else "en", { onKannadaChange(it == "kn") }, Modifier.weight(1f))
                    ThemeButton("ಕನ್ನಡ", "kn", if (kannada) "kn" else "en", { onKannadaChange(it == "kn") }, Modifier.weight(1f))
                }
            }
        }
        item {
            SettingsCard("Security & Export") {
                Button(onClick = onLock, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Lock, null)
                    Spacer(Modifier.size(8.dp))
                    Text("Lock App")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onShareText, modifier = Modifier.weight(1f)) { Text("Share Ledger") }
                    OutlinedButton(onClick = onExportPdf, modifier = Modifier.weight(1f)) { Text("PDF") }
                }
                Text("Biometric unlock can be added with androidx.biometric for production builds.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f))
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            content()
        }
    }
}

@Composable
private fun ThemeButton(label: String, mode: String, selectedMode: String, onThemeModeChange: (String) -> Unit, modifier: Modifier = Modifier) {
    if (selectedMode == mode) {
        Button(onClick = { onThemeModeChange(mode) }, modifier = modifier, shape = RoundedCornerShape(16.dp)) { Text(label) }
    } else {
        OutlinedButton(onClick = { onThemeModeChange(mode) }, modifier = modifier, shape = RoundedCornerShape(16.dp)) { Text(label) }
    }
}

private fun navLabel(tab: MainTab, kannada: Boolean): String {
    if (!kannada) return tab.label
    return when (tab) {
        MainTab.Home -> "ಮುಖಪುಟ"
        MainTab.Customers -> "ಗ್ರಾಹಕರು"
        MainTab.History -> "ಇತಿಹಾಸ"
        MainTab.Settings -> "ಸೆಟ್ಟಿಂಗ್ಸ್"
    }
}

private fun isInFilter(millis: Long, filter: HistoryFilter): Boolean {
    val start = Calendar.getInstance()
    start.set(Calendar.HOUR_OF_DAY, 0)
    start.set(Calendar.MINUTE, 0)
    start.set(Calendar.SECOND, 0)
    start.set(Calendar.MILLISECOND, 0)
    when (filter) {
        HistoryFilter.Today -> Unit
        HistoryFilter.Week -> start.add(Calendar.DAY_OF_YEAR, -6)
        HistoryFilter.Month -> start.add(Calendar.MONTH, -1)
    }
    return millis >= start.timeInMillis
}

private fun sendReminder(context: Context, customer: CustomerBalance) {
    val phone = normalizePhone(customer.phone)
    if (phone.isBlank()) {
        Toast.makeText(context, "Add customer phone number first", Toast.LENGTH_SHORT).show()
        return
    }
    val message = "Namaskara ${customer.name}, nimma Santhe udari ${rupees(customer.balance)} pending ide. Dayavittu payment madi."
    val uri = Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
    val whatsappIntent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.whatsapp")
    runCatching { context.startActivity(whatsappIntent) }.onFailure {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    }
}

private fun callCustomer(context: Context, rawPhone: String) {
    val phone = normalizePhone(rawPhone)
    if (phone.isBlank()) return
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
}

private fun shareLedgerText(context: Context, transactions: List<TransactionWithCustomer>, shopName: String) {
    val body = buildLedgerText(transactions, shopName)
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
        setPackage("com.whatsapp")
    }
    val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(whatsappIntent)
    }.onFailure {
        context.startActivity(Intent.createChooser(fallbackIntent, "Share ledger"))
    }
}

private fun exportLedgerPdf(context: Context, transactions: List<TransactionWithCustomer>, shopName: String) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val file = File(exportDir, "namma_santhe_ledger.pdf")
    val pdf = PdfDocument()
    val paint = Paint().apply { textSize = 13f }
    var pageNumber = 1
    var y = 50
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
    page.canvas.drawText(shopName.ifBlank { "Namma Santhe Ledger" }, 40f, y.toFloat(), paint)
    y += 28
    transactions.forEach { txn ->
        if (y > 800) {
            pdf.finishPage(page)
            pageNumber += 1
            page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            y = 50
        }
        val line = "${formatTimestamp(txn.createdAt)}  ${txn.customerName}  ${txn.type}  ${rupees(txn.amount)}"
        page.canvas.drawText(line.take(90), 40f, y.toFloat(), paint)
        y += 22
    }
    pdf.finishPage(page)
    file.outputStream().use { pdf.writeTo(it) }
    pdf.close()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export ledger PDF"))
}

private fun buildLedgerText(transactions: List<TransactionWithCustomer>, shopName: String): String {
    return buildString {
        appendLine(shopName.ifBlank { "Namma Santhe Ledger" })
        appendLine("Exported: ${formatTimestamp(System.currentTimeMillis())}")
        appendLine()
        if (transactions.isEmpty()) appendLine("No transactions yet")
        transactions.forEach {
            appendLine("${formatTimestamp(it.createdAt)} | ${it.customerName} | ${it.type} | ${rupees(it.amount)}")
        }
    }
}

private fun normalizePhone(rawPhone: String): String {
    val digits = rawPhone.filter { it.isDigit() }
    return if (digits.length == 10) "91$digits" else digits
}

private fun formatTimestamp(millis: Long): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))

private fun formatDateFull(millis: Long): String =
    SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date(millis))

private fun hashText(value: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
    return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

private fun rupees(amount: Int): String = "₹$amount"

@Composable
private fun NammaSantheTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme(
            primary = Color(0xFF8BE0C4),
            secondary = Color(0xFFE3C16F),
            background = Color(0xFF101512),
            surface = Color(0xFF1A211D),
            error = Color(0xFFFFB4AB)
        )
        else -> lightColorScheme(
            primary = Color(0xFF206B55),
            secondary = Color(0xFFB8892D),
            background = Color(0xFFF7F4EE),
            surface = Color(0xFFF1E9DF),
            error = Color(0xFFB3261E)
        )
    }
    MaterialTheme(colorScheme = colors) {
        Surface(content = content)
    }
}
