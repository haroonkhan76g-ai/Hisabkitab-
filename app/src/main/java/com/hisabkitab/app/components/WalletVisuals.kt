package com.hisabkitab.app.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.theme.ChampagneGold
import com.hisabkitab.app.theme.EmeraldPrimary
import com.hisabkitab.app.theme.TealSlate
import com.hisabkitab.app.theme.WalletCrimsonRose
import com.hisabkitab.app.theme.WalletMintJade
import com.hisabkitab.app.theme.WalletSlateNavy
import com.hisabkitab.app.theme.WalletWarmBronze

fun WalletIcon.toImageVector(): ImageVector = when (this) {
    WalletIcon.WALLET -> Icons.Rounded.AccountBalanceWallet
    WalletIcon.CASH -> Icons.Rounded.Payments
    WalletIcon.BANK -> Icons.Rounded.AccountBalance
    WalletIcon.MOBILE_WALLET -> Icons.Rounded.PhoneAndroid
    WalletIcon.SAVINGS -> Icons.Rounded.Savings
    WalletIcon.CARD -> Icons.Rounded.CreditCard
    WalletIcon.VAULT -> Icons.Rounded.Lock
    WalletIcon.BRIEFCASE -> Icons.Rounded.BusinessCenter
}

fun WalletColor.toAccentColor(): Color = when (this) {
    WalletColor.EMERALD -> EmeraldPrimary
    WalletColor.TEAL -> TealSlate
    WalletColor.CHAMPAGNE_GOLD -> ChampagneGold
    WalletColor.MINT_JADE -> WalletMintJade
    WalletColor.CRIMSON_ROSE -> WalletCrimsonRose
    WalletColor.SLATE_NAVY -> WalletSlateNavy
    WalletColor.WARM_BRONZE -> WalletWarmBronze
}
