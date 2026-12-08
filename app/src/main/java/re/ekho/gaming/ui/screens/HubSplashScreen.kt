package re.ekho.gaming.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.theme.GameTheme

@Composable
fun HubSplashScreen(
    theme: GameTheme,
    appVersionName: String,
    onFinished: () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.84f) }

    LaunchedEffect(Unit) {
        launch {
            alpha.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        launch {
            scale.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
        delay(1050L)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(alpha.value)
                .scale(scale.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = CoreR.drawable.ekho_creator_logo),
                contentDescription = "Logo EkHo Gaming",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(116.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "EKHO GAMING",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp, letterSpacing = 2.sp),
                color = theme.textPrimary,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Hub de jeux arcade • v$appVersionName",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.accentPrimary
            )
        }
    }
}
