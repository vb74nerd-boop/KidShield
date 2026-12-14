package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.launch

private data class ComplianceSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val bulletPoints: List<Pair<String, String>>
)

@Composable
fun WelcomeComplianceCarousel(
    alreadyAccepted: Boolean,
    onAcceptPolicy: () -> Unit,
    onDismissReplay: () -> Unit,
    onOpenCredits: () -> Unit
) {
    if (alreadyAccepted) {
        BackHandler { onDismissReplay() }
    }

    val slides = remember {
        listOf(
            ComplianceSlide(
                badge = "WELCOME TO KIDSHIELD",
                title = "Family Screen Time, Built on Trust",
                subtitle = "Monitor daily device usage, set fair app limits, and protect family schedules with complete transparency.",
                icon = Icons.Default.Shield,
                bulletPoints = listOf(
                    "On-Device Control" to "Screen-time rules, bedtime schedules, and your 4-digit Parent PIN remain stored locally on this device.",
                    "Explicit Permissions" to "Usage Access is requested openly and only activated when you grant permission in Android Settings.",
                    "Transparent Design" to "Before you start, please review our GDPR, Privacy, and Cookie / Local Storage commitments."
                )
            ),
            ComplianceSlide(
                badge = "GDPR CONFORMITY · EU REG. 2016/679",
                title = "Your Data Rights Under GDPR",
                subtitle = "KidShield follows GDPR principles of lawfulness, data minimization, purpose limitation, and user control.",
                icon = Icons.Default.Gavel,
                bulletPoints = listOf(
                    "Lawful Basis & Consent" to "Device usage statistics (PACKAGE_USAGE_STATS) are processed solely after explicit parental consent.",
                    "Data Minimization" to "No personal identity profiles, advertising IDs, or background location tracking are collected.",
                    "Right to Access & Erasure" to "Inspect activity events anytime in Safety, clear logs with one tap, or uninstall to erase all local data."
                )
            ),
            ComplianceSlide(
                badge = "PRIVACY COMPLIANCE",
                title = "Child & Family Privacy Safeguards",
                subtitle = "Designed to protect minors' digital wellbeing without monetizing or brokering family activity.",
                icon = Icons.Default.PrivacyTip,
                bulletPoints = listOf(
                    "No Third-Party Ad Tracking" to "App usage telemetry stays in your local Room & DataStore storage and is never sold or shared with advertisers.",
                    "Salted PIN Security" to "Your Parent PIN is hashed locally with SHA-256 and a random cryptographic salt.",
                    "On-Demand AI Requests" to "Fact-Check Search and Music Studio requests run only when you actively submit a prompt."
                )
            ),
            ComplianceSlide(
                badge = "COOKIE & LOCAL STORAGE POLICY",
                title = "Zero Tracking Cookies · Consent",
                subtitle = "As a native Android application, KidShield does not use browser or advertising cookies.",
                icon = Icons.Default.Cookie,
                bulletPoints = listOf(
                    "Strictly Necessary Local Storage" to "Jetpack DataStore and Room SQLite store only your app limits, bedtime windows, PIN hash, and audit log.",
                    "Security Attestation" to "Firebase App Check uses strictly necessary security tokens to protect AI Hub endpoints from abuse.",
                    "External Citations" to "Links opened in your browser from Fact-Check or Credits follow those external websites' own cookie notices."
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    var gdprConsentChecked by remember(alreadyAccepted) { mutableStateOf(alreadyAccepted) }
    var cookieConsentChecked by remember(alreadyAccepted) { mutableStateOf(alreadyAccepted) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.07f)
                        )
                    )
                )
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_art),
                            contentDescription = "KidShield logo",
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(10.dp)
                                )
                        )
                        Column {
                            Text(
                                text = "KidShield",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "GDPR & Privacy Onboarding",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onOpenCredits,
                            modifier = Modifier.testTag("welcome_credits_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Credits")
                        }
                        if (alreadyAccepted) {
                            TextButton(onClick = onDismissReplay) {
                                Text("Close")
                            }
                        } else if (pagerState.currentPage < slides.lastIndex) {
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(slides.lastIndex)
                                    }
                                },
                                modifier = Modifier.testTag("welcome_skip_to_consent")
                            ) {
                                Text("Consent")
                            }
                        }
                    }
                }

                // Carousel Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) { pageIndex ->
                    val slide = slides[pageIndex]
                    val isLastSlide = pageIndex == slides.lastIndex
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (pageIndex == 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.large)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_guardian_hero),
                                    contentDescription = "KidShield family safety artwork",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.55f)
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = slide.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = slide.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        slide.bulletPoints.forEach { (heading, body) ->
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = heading,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (isLastSlide) {
                            Card(
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { gdprConsentChecked = !gdprConsentChecked }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = gdprConsentChecked,
                                            onCheckedChange = { gdprConsentChecked = it },
                                            modifier = Modifier.testTag("consent_gdpr_checkbox")
                                        )
                                        Text(
                                            text = "I acknowledge the GDPR Conformity & Family Privacy Policy.",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { cookieConsentChecked = !cookieConsentChecked }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = cookieConsentChecked,
                                            onCheckedChange = { cookieConsentChecked = it },
                                            modifier = Modifier.testTag("consent_cookie_checkbox")
                                        )
                                        Text(
                                            text = "I accept the Cookie & Strictly Necessary Local Storage Policy.",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Pager Dots + Controls
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(slides.size) { idx ->
                            val selected = pagerState.currentPage == idx
                            val width by animateDpAsState(
                                targetValue = if (selected) 24.dp else 8.dp,
                                label = "dotWidth"
                            )
                            val color by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                label = "dotColor"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pagerState.currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Back")
                            }
                        }

                        if (pagerState.currentPage < slides.lastIndex) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_next_button")
                            ) {
                                Text("Next")
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (alreadyAccepted) {
                                        onDismissReplay()
                                    } else {
                                        onAcceptPolicy()
                                    }
                                },
                                enabled = alreadyAccepted || (gdprConsentChecked && cookieConsentChecked),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("welcome_accept_button")
                            ) {
                                Text(
                                    text = if (alreadyAccepted) "Done" else "Accept & Continue",
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
