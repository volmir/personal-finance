package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.util.localization.LocalAppStrings

internal const val ABOUT_REPOSITORY_URL = "https://github.com/volmir/personal-finance"
internal const val ABOUT_LICENSE_URL = "https://github.com/volmir/personal-finance/blob/main/LICENSE"
internal const val ABOUT_CFS_SOURCE_URL = "https://habr.com/ru/articles/712642/"
internal const val ABOUT_FIDELITY_SOURCE_URL =
    "https://www.fidelity.com/viewpoints/retirement/how-much-do-i-need-to-retire"
internal const val ABOUT_BOOK_SOURCE_URL =
    "https://us.macmillan.com/books/9780374715243/fourthousandweeks/"

internal fun openExternalLink(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Устройство без обработчика ссылки не должно закрывать экран.
    }
}

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    versionName: String = BuildConfig.VERSION_NAME,
    onOpenUrl: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("about_screen")
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .heightIn(min = 56.dp)
                .padding(start = 5.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("about_back")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    strings.aboutBack,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                strings.aboutTitle,
                modifier = Modifier.padding(start = 15.dp).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                Modifier.fillMaxWidth().testTag("about_header_card"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        strings.appName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        strings.aboutVersion(versionName),
                        modifier = Modifier.testTag("about_version"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AboutCard {
                Text(
                    strings.aboutIntro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AboutCard {
                AboutCardHeading(strings.aboutMethodologyTitle)
                Text(
                    strings.aboutMethodologyBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AboutCard {
                AboutCardHeading(strings.aboutDataTitle)
                Text(
                    strings.aboutDataBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AboutCard {
                AboutCardHeading(strings.aboutCodeLicenseTitle)
                AboutLinksRow(onOpenUrl)
            }

            AboutSourcesCard(onOpenUrl)
        }
    }
}

@Composable
private fun AboutCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content
        )
    }
}

@Composable
private fun AboutCardHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutLinksRow(onOpenUrl: (String) -> Unit) {
    val strings = LocalAppStrings.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        AboutLink(
            text = strings.aboutRepositoryLink,
            url = ABOUT_REPOSITORY_URL,
            testTag = "about_repository_link",
            onOpenUrl = onOpenUrl
        )
        AboutLink(
            text = strings.aboutLicenseLink,
            url = ABOUT_LICENSE_URL,
            testTag = "about_license_link",
            onOpenUrl = onOpenUrl
        )
    }
}

@Composable
private fun AboutSourcesCard(onOpenUrl: (String) -> Unit) {
    val strings = LocalAppStrings.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val toggleLabel = if (expanded) strings.metricCardCollapse else strings.metricCardExpand

    Surface(
        Modifier.fillMaxWidth().testTag("about_sources_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("about_sources_toggle")
                    .clickable(
                        role = Role.Button,
                        onClickLabel = toggleLabel
                    ) { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    strings.aboutIdeasTitle,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = toggleLabel,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            if (expanded) {
                Column(
                    Modifier
                        .testTag("about_sources_body")
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AboutSource(
                        text = strings.aboutSourceCfsText,
                        link = strings.aboutSourceCfsLink,
                        url = ABOUT_CFS_SOURCE_URL,
                        testTag = "about_source_cfs_link",
                        onOpenUrl = onOpenUrl
                    )
                    AboutSource(
                        text = strings.aboutSourceFidelityText,
                        link = strings.aboutSourceFidelityLink,
                        url = ABOUT_FIDELITY_SOURCE_URL,
                        testTag = "about_source_fidelity_link",
                        onOpenUrl = onOpenUrl
                    )
                    AboutSource(
                        text = strings.aboutSourceBookText,
                        link = strings.aboutSourceBookLink,
                        url = ABOUT_BOOK_SOURCE_URL,
                        testTag = "about_source_book_link",
                        onOpenUrl = onOpenUrl
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSource(
    text: String,
    link: String,
    url: String,
    testTag: String,
    onOpenUrl: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        AboutLink(
            text = link,
            url = url,
            testTag = testTag,
            onOpenUrl = onOpenUrl,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun AboutLink(
    text: String,
    url: String,
    testTag: String,
    onOpenUrl: (String) -> Unit,
    style: TextStyle = MaterialTheme.typography.labelLarge
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .testTag(testTag)
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = strings.aboutOpenLink
            ) { onOpenUrl(url) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = style,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline
        )
    }
}
