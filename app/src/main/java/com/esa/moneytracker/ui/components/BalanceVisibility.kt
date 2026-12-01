package com.esa.moneytracker.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.esa.moneytracker.R
import com.esa.moneytracker.util.CurrencyFormatter

internal val LocalBalancesVisible = compositionLocalOf { false }

@Composable
internal fun balanceText(amount: Long, signed: Boolean = false): String = when {
    !LocalBalancesVisible.current -> "Rp ••••••"
    signed -> CurrencyFormatter.signedRupiah(amount)
    else -> CurrencyFormatter.rupiah(amount)
}

@Composable
internal fun BalanceVisibilityButton(
    onToggle: () -> Unit,
    tint: Color = LocalContentColor.current,
) {
    val visible = LocalBalancesVisible.current
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = stringResource(
                if (visible) R.string.hide_balances else R.string.show_balances,
            ),
            tint = tint,
        )
    }
}
