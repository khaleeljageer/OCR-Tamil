package com.jskaleel.vizhi_tamil.ui.screens.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jskaleel.vizhi_tamil.BuildConfig
import com.jskaleel.vizhi_tamil.R
import com.jskaleel.vizhi_tamil.ui.components.AccessibleHeader
import com.jskaleel.vizhi_tamil.ui.components.RoundIconButton
import com.jskaleel.vizhi_tamil.ui.components.ScreenNarration
import com.jskaleel.vizhi_tamil.ui.components.SettingsCard
import com.jskaleel.vizhi_tamil.ui.icons.VizhiIcons
import com.jskaleel.vizhi_tamil.ui.screens.settings.LinkRow
import com.jskaleel.vizhi_tamil.ui.theme.LocalVizhiUi

@Composable
fun AboutScreenRoute(
    onOpenLegal: (asset: String, title: String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val links = AboutLinks(
        onOpenPrivacy = {
            onOpenLegal("privacy_policy.html", context.getString(R.string.about_privacy))
        },
        onOpenTerms = {
            onOpenLegal("terms_conditions.html", context.getString(R.string.about_terms))
        },
        onSupport = { context.openUrl(SUPPORT_URL) },
        onRate = { context.openPlayStore() },
    )
    if (LocalVizhiUi.current.isAccessible) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.statusBarsPadding()) {
                AccessibleHeader(
                    title = stringResource(R.string.about_title),
                    navigation = {
                        RoundIconButton(VizhiIcons.Back, stringResource(R.string.action_back), onBack)
                    },
                )
                AboutBody(
                    links = links,
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                )
                ScreenNarration(stringResource(R.string.narration_about))
            }
        }
    } else {
        StandardAbout(links = links, onBack = onBack)
    }
}

data class AboutLinks(
    val onOpenPrivacy: () -> Unit,
    val onOpenTerms: () -> Unit,
    val onSupport: () -> Unit,
    val onRate: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandardAbout(links: AboutLinks, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(VizhiIcons.Back, stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        AboutBody(links = links, modifier = Modifier.padding(padding))
    }
}

@Composable
private fun AboutBody(links: AboutLinks, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    VizhiIcons.Eye,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(44.dp),
                )
            }
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SettingsCard(title = stringResource(R.string.about_what_title)) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.about_what_body), style = MaterialTheme.typography.bodyLarge)
                Text("•  " + stringResource(R.string.about_point_offline), style = MaterialTheme.typography.bodyLarge)
                Text("•  " + stringResource(R.string.about_point_voice), style = MaterialTheme.typography.bodyLarge)
                Text("•  " + stringResource(R.string.about_point_private), style = MaterialTheme.typography.bodyLarge)
                Text("•  " + stringResource(R.string.about_point_modes), style = MaterialTheme.typography.bodyLarge)
            }
        }

        SettingsCard(contentPadding = 4.dp) {
            LinkRow(VizhiIcons.Document, stringResource(R.string.about_privacy), null, links.onOpenPrivacy)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinkRow(VizhiIcons.Document, stringResource(R.string.about_terms), null, links.onOpenTerms)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinkRow(VizhiIcons.Info, stringResource(R.string.about_support), null, links.onSupport)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LinkRow(VizhiIcons.Check, stringResource(R.string.about_rate), null, links.onRate)
        }

        Text(
            stringResource(R.string.about_credits),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, url, Toast.LENGTH_SHORT).show()
    }
}

private fun Context.openPlayStore() {
    val id = packageName
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$id")))
    } catch (_: ActivityNotFoundException) {
        openUrl("https://play.google.com/store/apps/details?id=$id")
    }
}

private const val SUPPORT_URL = "https://www.buymeacoffee.com/E2zwPk0aJ"
