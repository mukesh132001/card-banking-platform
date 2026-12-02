package com.mukii.bank.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Navy = Color(0xFF1F4E79)

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    secondary = Color(0xFF3A6EA5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9CC3EE),
    onPrimary = Color(0xFF003258),
    secondary = Color(0xFFA9C7EA),
)

/** Money coming in. Amounts also carry a +/- sign, so color is never the only cue. */
val CreditGreen = Color(0xFF2E8B57)

@Composable
fun CardBankTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
