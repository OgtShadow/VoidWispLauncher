package com.ogtshadow.voidwisplauncher.weather

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherDimensions
import com.ogtshadow.voidwisplauncher.ui.theme.LauncherTypography

@Composable
fun WeatherIcon(
    code: Int,
    isDay: Boolean = true,
    iconSize: Dp = LauncherDimensions.iconSize
) {
    val icon = when (code) {
        0 -> if (isDay) R.drawable.weather_sun else R.drawable.weather_moon
        in 1..3, 45, 48 -> R.drawable.weather_cloud
        in 51..57 -> R.drawable.weather_drizzle
        in 61..67, in 80..82 -> R.drawable.weather_rain
        in 71..77, 85, 86 -> R.drawable.weather_snow
        in 95..99 -> R.drawable.weather_lightning
        else -> null
    }
    if (icon == null) {
        Text(
            stringResource(R.string.weather_unknown),
            color = MaterialTheme.colorScheme.onBackground,
            style = LauncherTypography.label
        )
    } else {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(weatherDescription(code)),
            modifier = Modifier.size(iconSize),
            tint = MaterialTheme.colorScheme.onBackground
        )
    }
}

internal fun weatherDescription(code: Int): Int = when (code) {
    0 -> R.string.weather_clear
    in 1..3 -> R.string.weather_cloudy
    45, 48 -> R.string.weather_fog
    in 51..57 -> R.string.weather_drizzle
    in 61..67, in 80..82 -> R.string.weather_rain
    in 71..77, 85, 86 -> R.string.weather_snow
    in 95..99 -> R.string.weather_storm
    else -> R.string.weather_unknown
}
