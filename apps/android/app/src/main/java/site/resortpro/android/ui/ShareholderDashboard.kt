package site.resortpro.android.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.text.NumberFormat
import java.util.Date
import site.resortpro.android.BuildConfig
import site.resortpro.android.R
import site.resortpro.android.feature.auth.*

@Composable
fun ShareholderDashboard(
    state: AuthUiState,
    session: AuthenticatedSession,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onEnableAppLock: () -> Unit,
    onDeclineAppLock: () -> Unit,
) {
    if (RolePolicy.homeKind(session.user.role) != HomeKind.SHAREHOLDER) return
    val unavailable = stringResource(R.string.shareholder_unavailable)
    fun number(value: Double): String = if (value.isFinite()) NumberFormat.getNumberInstance().apply {
        maximumFractionDigits = 2
    }.format(value) else unavailable
    Scaffold { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(session.tenant?.name ?: "ResortPro", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.shareholder_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.shareholder_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!BuildConfig.OFFLINE_UI_PREVIEW) TextButton(onClick = onLogout, enabled = !state.isSubmitting) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
            if (state.offerAppLock) item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.lock_offer_title), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.lock_offer_body))
                        Row {
                            TextButton(onClick = onEnableAppLock) { Text(stringResource(R.string.lock_offer_enable)) }
                            TextButton(onClick = onDeclineAppLock) { Text(stringResource(R.string.lock_offer_decline)) }
                        }
                    }
                }
            }
            when {
                state.isHomeLoading -> item { CircularProgressIndicator() }
                state.homeError != null -> item {
                    Text(stringResource(R.string.shareholder_error), color = MaterialTheme.colorScheme.error)
                    Text(state.homeError)
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.shareholder_retry)) }
                }
                state.home is HomeContent.Investment -> {
                    val summary = state.home.summary
                    item {
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.shareholder_estimate), style = MaterialTheme.typography.titleMedium)
                                Text(number(summary.estimatedShareThisMonth), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.shareholder_note), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(stringResource(R.string.shareholder_ownership), style = MaterialTheme.typography.labelLarge)
                                val ownership = summary.ownershipPercent
                                Text(if (ownership.isFinite() && ownership in 0.0..100.0) "${number(ownership)}%" else unavailable, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                                HorizontalDivider()
                                Text(stringResource(R.string.shareholder_profit), style = MaterialTheme.typography.labelLarge)
                                Text(number(summary.netProfitThisMonth), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    item {
                        Text(stringResource(R.string.shareholder_currency_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        state.homeSyncedAt?.let {
                            val time = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                            Text(stringResource(if (state.homeFromCache) R.string.shareholder_cached else R.string.shareholder_updated, time), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                else -> item { Text(stringResource(R.string.shareholder_unavailable)) }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
fun PreviewRoleSelector(role: String, onSelect: (String) -> Unit) {
    if (!BuildConfig.OFFLINE_UI_PREVIEW) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text(stringResource(R.string.preview_role, role)) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("OWNER", "MANAGER", "RECEPTIONIST", "STAFF", "SHAREHOLDER").forEach { item ->
                DropdownMenuItem(text = { Text(item) }, onClick = { expanded = false; onSelect(item) })
            }
        }
    }
}
