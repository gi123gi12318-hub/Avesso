package com.zaitxcode.opencut.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.zaitxcode.opencut.R

/** Brand colours shared by the logo, the launcher icon and the theme. */
object BrandColors {
    val Accent = Color(0xFFFF642E)
    val AccentDeep = Color(0xFFDB4618)
    val Ink = Color(0xFF141211)
    val Paper = Color(0xFFF5F0EB)
}

@Composable
fun BrandMark(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.avesso_mark), null, modifier.size(size))
}

/** Mark plus the Avesso wordmark. */
@Composable
fun BrandLogo(
    markSize: Dp = 44.dp,
    fontSize: Int = 26,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        BrandMark(size = markSize)
        Spacer(Modifier.width(12.dp))
        BrandWordmark(fontSize = fontSize, tint = tint)
    }
}

/** The wordmark alone, used where the mark is already present. */
@Composable
fun BrandWordmark(
    fontSize: Int = 26,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "avesso",
        modifier = modifier,
        color = tint,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.5).sp,
    )
}

/** Centred lockup used by the onboarding and splash screens. */
@Composable
fun BrandCentered(
    markSize: Dp = 72.dp,
    fontSize: Int = 34,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        BrandMark(size = markSize)
        Spacer(Modifier.width(14.dp))
        BrandWordmark(fontSize = fontSize)
    }
}

/** The "free forever" pill shown next to the logo. */
@Composable
fun FreeBadge(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.home_free_badge),
        color = BrandColors.Accent,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = modifier
            .clip(CircleShape)
            .background(BrandColors.Accent.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
