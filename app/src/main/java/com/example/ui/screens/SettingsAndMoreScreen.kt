package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PinSecurityManager
import com.example.model.DefaultSeedData
import com.example.model.FamilyMember
import com.example.model.LocalizedStrings
import com.example.model.SupportedLanguages
import com.example.ui.components.StatusBadge
import com.example.viewmodel.FamilyHisabUiData
import kotlinx.coroutines.launch

@Composable
fun MoreHubScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onOpenSavings: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenImportExport: () -> Unit,
    onOpenMembers: () -> Unit,
    onOpenPaymentMethods: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHindiGuide: () -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(state.profile.appName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(state.profile.ownerEmail.ifBlank { "Family Owner" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
            }
        }
        item { MoreRow(Icons.Rounded.Savings, strings.savingsTitle, "Separate goals & deposit history", "more_savings", onOpenSavings) }
        item { MoreRow(Icons.Rounded.Analytics, strings.reportsTitle, "Daily, monthly, yearly & comparisons", "more_reports", onOpenReports) }
        item { MoreRow(Icons.Rounded.Backup, "${strings.importOldData} • ${strings.backupRestore}", "XLSX, CSV, PDF & Cloud JSON backup", "more_import_export", onOpenImportExport) }
        item { MoreRow(Icons.Rounded.FamilyRestroom, strings.familyMembers, "Owner, Member & Viewer permissions", "more_members", onOpenMembers) }
        item { MoreRow(Icons.Rounded.Payment, strings.paymentMethods, "Cash, UPI, GPay, PhonePe & custom", "more_payments", onOpenPaymentMethods) }
        item { MoreRow(Icons.Rounded.Settings, strings.settings, "15 languages, RTL, currency, PIN lock & theme", "more_settings", onOpenSettings) }
        item { MoreRow(Icons.Rounded.HelpOutline, "इंस्टॉल गाइड (Hindi APK Guide)", "फ़ोन में APK इंस्टॉल और बैकअप की सरल विधि", "more_guide", onOpenHindiGuide) }
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
        item { Spacer(Modifier.height(60.dp)) }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MembersScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onAddMember: () -> Unit,
    onEditMember: (FamilyMember) -> Unit,
    onDeleteMember: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Button(onClick = onAddMember, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.addMember)
            }
        }
        items(state.members, key = { it.id }) { m ->
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(m.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            StatusBadge(m.role, MaterialTheme.colorScheme.primary)
                        }
                        Text(m.relation.ifBlank { "Family" } + if (m.phone.isNotBlank()) " • ${m.phone}" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onEditMember(m) }) { Icon(Icons.Rounded.Edit, contentDescription = strings.edit) }
                    if (m.role != "OWNER") {
                        IconButton(onClick = { onDeleteMember(m.id) }) { Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
fun PaymentMethodsScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("New Payment Method") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { if (newName.isNotBlank()) { onAdd(newName.trim()); newName = "" } }) { Text(strings.save) }
            }
        }
        items(state.paymentMethods.sortedBy { it.sortOrder }, key = { it.id }) { pm ->
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(pm.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (!pm.builtIn) {
                        IconButton(onClick = { onDelete(pm.id) }) { Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: FamilyHisabUiData,
    strings: LocalizedStrings,
    securityManager: PinSecurityManager,
    onUpdateProfile: (Map<String, Any?>, String) -> Unit,
    onNotify: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var appName by remember(state.profile.appName) { mutableStateOf(state.profile.appName) }
    var openingText by remember(state.profile.openingBalance) {
        mutableStateOf(if (state.profile.openingBalance == 0.0) "0" else state.profile.openingBalance.toString().removeSuffix(".0"))
    }
    var reminderTemplate by remember(state.profile.reminderTemplate) {
        mutableStateOf(state.profile.reminderTemplate.ifBlank { strings.defaultReminderTemplate })
    }
    var hasPin by remember { mutableStateOf(false) }
    var bioEnabled by remember { mutableStateOf(false) }
    var lockOnStart by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var recoveryInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        hasPin = securityManager.hasPin()
        bioEnabled = securityManager.isBiometricEnabled()
        lockOnStart = securityManager.isLockOnStartEnabled()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // App Name & Opening Balance
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Branding & Ledger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text(strings.appNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = openingText, onValueChange = { openingText = it },
                        label = { Text(strings.openingBalance) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = {
                        onUpdateProfile(
                            mapOf(
                                "appName" to appName.trim().ifBlank { "My Family Hisab" }.take(60),
                                "openingBalance" to (openingText.trim().toDoubleOrNull() ?: 0.0),
                            ),
                            "Saved branding & opening balance!"
                        )
                    }) { Text(strings.save) }
                }
            }
        }

        // Language (all 15 languages incl. Urdu & Arabic RTL!)
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.language, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportedLanguages.forEach { l ->
                            FilterChip(
                                selected = state.profile.languageCode == l.code,
                                onClick = { onUpdateProfile(mapOf("languageCode" to l.code), "Language: ${l.englishName}") },
                                label = { Text("${l.nativeName} (${l.englishName})") },
                            )
                        }
                    }
                }
            }
        }

        // Currency
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.currency, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DefaultSeedData.currencies.forEach { (code, sym) ->
                            FilterChip(
                                selected = state.profile.currencyCode == code,
                                onClick = { onUpdateProfile(mapOf("currencyCode" to code, "currencySymbol" to sym), "Currency: $code") },
                                label = { Text("$sym $code") },
                            )
                        }
                    }
                }
            }
        }

        // Theme
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.theme, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM", "LIGHT", "DARK").forEach { mode ->
                            FilterChip(
                                selected = state.profile.themeMode == mode,
                                onClick = { onUpdateProfile(mapOf("themeMode" to mode), "Theme: $mode") },
                                label = { Text(mode) },
                            )
                        }
                    }
                }
            }
        }

        // Security (PIN + Biometric)
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.securityPin, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { showPinDialog = true }, modifier = Modifier.weight(1f)) {
                            Text(if (hasPin) "Change PIN" else "Set 4-digit PIN")
                        }
                        if (hasPin) {
                            OutlinedButton(onClick = {
                                scope.launch {
                                    securityManager.clearPin()
                                    hasPin = false; bioEnabled = false; lockOnStart = false
                                    onNotify("PIN lock disabled.")
                                }
                            }) { Text("Disable") }
                        }
                    }
                    if (hasPin) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Lock on app startup")
                            Switch(checked = lockOnStart, onCheckedChange = { v ->
                                lockOnStart = v
                                scope.launch { securityManager.setLockOnStart(v) }
                            })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Fingerprint / Biometric Unlock")
                            Switch(checked = bioEnabled, onCheckedChange = { v ->
                                if (securityManager.isBiometricAvailable() || !v) {
                                    bioEnabled = v
                                    scope.launch { securityManager.setBiometricEnabled(v) }
                                } else {
                                    onNotify("Biometric hardware not enrolled on this device.")
                                }
                            })
                        }
                    }
                }
            }
        }

        // Reminder Message Template
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Custom Udhaar Reminder Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Use {amount} placeholder for pending balance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = reminderTemplate, onValueChange = { reminderTemplate = it }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { onUpdateProfile(mapOf("reminderTemplate" to reminderTemplate.take(500)), "Reminder message saved!") }) {
                        Text(strings.save)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(60.dp)) }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set 4-digit PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("4-digit PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = recoveryInput,
                        onValueChange = { recoveryInput = it },
                        label = { Text("Secret Recovery Word (Forgot PIN)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinInput.length == 4) {
                        scope.launch {
                            securityManager.setPin(pinInput, recoveryInput.ifBlank { null })
                            hasPin = true; lockOnStart = true
                            pinInput = ""; recoveryInput = ""
                            showPinDialog = false
                            onNotify("PIN saved securely (hashed).")
                        }
                    } else onNotify("Enter exactly 4 digits.")
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun HindiInstallGuideScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("My Family Hisab — इंस्टॉलेशन गाइड (हिन्दी)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("1. Google AI Studio के मेन्यू से प्रोजेक्ट को Export / APK Download करें या Android Studio में खोलें।", style = MaterialTheme.typography.bodyMedium)
                    Text("2. फ़ोन में APK डाउनलोड करने के बाद उस पर टैप करें और 'Install Unknown Apps' की अनुमति दें।", style = MaterialTheme.typography.bodyMedium)
                    Text("3. पहली बार खोलने पर अपने Google खाते से Sign in करें — आपका डेटा सुरक्षित रूप से Cloud Firestore में सिंक हो जाएगा।", style = MaterialTheme.typography.bodyMedium)
                    Text("4. बिना इंटरनेट के भी आप खर्च, आय, बचत और उधार जोड़ सकते हैं; इंटरनेट आते ही डेटा अपने आप सिंक हो जाएगा।", style = MaterialTheme.typography.bodyMedium)
                    Text("5. अपने पिछले 4 साल के Excel (.xlsx) या CSV रिकॉर्ड जोड़ने के लिए 'अधिक → पुराना डेटा इम्पोर्ट' पर जाएँ।", style = MaterialTheme.typography.bodyMedium)
                    Text("6. नया फ़ोन लेने पर बस उसी Google खाते से Sign in करें या 'Restore JSON' से बैकअप वापस लाएँ।", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
