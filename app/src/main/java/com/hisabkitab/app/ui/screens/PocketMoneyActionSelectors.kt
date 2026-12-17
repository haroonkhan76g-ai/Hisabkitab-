package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.repositories.PocketMoneyEndpoint
import com.hisabkitab.app.repositories.PocketMoneyReturnTarget
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.PocketMoneyLocalizedLabels
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.utilities.TransactionBalanceCalculator
import com.hisabkitab.app.viewmodels.PocketMoneyActionUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AvailableWalletSelectorCard(
    title: String,
    uiState: PocketMoneyActionUiState,
    labels: PocketMoneyLocalizedLabels,
    onWalletSelected: (Long) -> Unit
) {
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (uiState.availableWallets.isEmpty()) {
                Text(
                    text = "No active spending wallet available.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalHisabKitabColors.current.expense
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.availableWallets.forEach { wallet ->
                        val bal = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
                        val balText = PocketMoneyStrings.formatRupees(bal, uiState.currency, labels.language)
                        FilterChip(
                            selected = uiState.selectedAvailableWalletId == wallet.id,
                            onClick = { onWalletSelected(wallet.id) },
                            label = { Text("${wallet.name} ($balText)") },
                            modifier = Modifier.testTag("pm_available_wallet_${wallet.id}")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AllocateTargetCard(
    uiState: PocketMoneyActionUiState,
    labels: PocketMoneyLocalizedLabels,
    onScopeSelected: (PocketMoneyTargetScope) -> Unit,
    onSubWalletSelected: (Long) -> Unit
) {
    val lang = labels.language
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels.destinationLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.allocateTargetScope == PocketMoneyTargetScope.MAIN,
                    onClick = { onScopeSelected(PocketMoneyTargetScope.MAIN) },
                    label = {
                        Text(
                            "${labels.mainPocketMoney} (${
                                PocketMoneyStrings.formatRupees(uiState.mainBalanceRupees, uiState.currency, lang)
                            })"
                        )
                    },
                    modifier = Modifier.testTag("pm_alloc_target_main")
                )
                uiState.activeSubWallets.forEach { sub ->
                    val name = labels.subWalletDisplayName(sub.name, sub.defaultKey)
                    val bal = PocketMoneyStrings.formatRupees(sub.balanceRupees, uiState.currency, lang)
                    FilterChip(
                        selected = uiState.allocateTargetScope == PocketMoneyTargetScope.SUB_WALLET &&
                            uiState.allocateTargetSubWalletId == sub.id,
                        onClick = { onSubWalletSelected(sub.id) },
                        label = { Text("$name ($bal)") },
                        modifier = Modifier.testTag("pm_alloc_target_sub_${sub.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PocketMoneyEndpointSelectorCard(
    title: String,
    selected: PocketMoneyEndpoint,
    uiState: PocketMoneyActionUiState,
    labels: PocketMoneyLocalizedLabels,
    tagPrefix: String,
    onSelected: (PocketMoneyEndpoint) -> Unit
) {
    val lang = labels.language
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selected == PocketMoneyEndpoint.Main,
                    onClick = { onSelected(PocketMoneyEndpoint.Main) },
                    label = {
                        Text(
                            "${labels.mainPocketMoney} (${
                                PocketMoneyStrings.formatRupees(uiState.mainBalanceRupees, uiState.currency, lang)
                            })"
                        )
                    },
                    modifier = Modifier.testTag("${tagPrefix}_main")
                )
                uiState.activeSubWallets.forEach { sub ->
                    val name = labels.subWalletDisplayName(sub.name, sub.defaultKey)
                    val bal = PocketMoneyStrings.formatRupees(sub.balanceRupees, uiState.currency, lang)
                    FilterChip(
                        selected = selected == PocketMoneyEndpoint.SubWallet(sub.id),
                        onClick = { onSelected(PocketMoneyEndpoint.SubWallet(sub.id)) },
                        label = { Text("$name ($bal)") },
                        modifier = Modifier.testTag("${tagPrefix}_sub_${sub.id}")
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReturnDestinationCard(
    uiState: PocketMoneyActionUiState,
    labels: PocketMoneyLocalizedLabels,
    onReturnTargetSelected: (PocketMoneyReturnTarget) -> Unit,
    onWalletSelected: (Long) -> Unit
) {
    val lang = labels.language
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(labels.destinationLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.fromEndpoint is PocketMoneyEndpoint.SubWallet) {
                    FilterChip(
                        selected = uiState.returnTarget == PocketMoneyReturnTarget.MainPocketMoney,
                        onClick = { onReturnTargetSelected(PocketMoneyReturnTarget.MainPocketMoney) },
                        label = {
                            Text(
                                "${labels.mainPocketMoney} (${
                                    PocketMoneyStrings.formatRupees(uiState.mainBalanceRupees, uiState.currency, lang)
                                })"
                            )
                        },
                        modifier = Modifier.testTag("pm_return_to_main")
                    )
                }
                uiState.availableWallets.forEach { wallet ->
                    val bal = TransactionBalanceCalculator.minorToRupees(wallet.balanceMinor)
                    val balText = PocketMoneyStrings.formatRupees(bal, uiState.currency, lang)
                    FilterChip(
                        selected = uiState.returnTarget == PocketMoneyReturnTarget.AvailableWallet(wallet.id),
                        onClick = {
                            onWalletSelected(wallet.id)
                            onReturnTargetSelected(PocketMoneyReturnTarget.AvailableWallet(wallet.id))
                        },
                        label = { Text("${wallet.name} ($balText)") },
                        modifier = Modifier.testTag("pm_return_to_wallet_${wallet.id}")
                    )
                }
            }
        }
    }
}
