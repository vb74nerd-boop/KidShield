package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R

private val RoiDarkBg = Color(0xFF0A0D18)
private val RoiCardBg = Color(0xFF111626)
private val RoiBorder = Color(0xFF282E4A)
private val RoiGold = Color(0xFFEAB308)
private val RoiTeal = Color(0xFF2DD4BF)
private val RoiBlue = Color(0xFF60A5FA)

@Composable
fun ContactCreditsScreen(
    isFullScreenLocked: Boolean = false,
    onBack: () -> Unit,
    onOpenComplianceCarousel: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    fun openUrl(url: String) {
        if (isFullScreenLocked) {
            Toast.makeText(context, "External links disabled in Child Kiosk Mode", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    fun sendEmail(email: String) {
        if (isFullScreenLocked) {
            Toast.makeText(context, "External apps disabled in Child Kiosk Mode", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:$email")
                putExtra(Intent.EXTRA_SUBJECT, "KidShield Parental Control — Contact")
            }
            context.startActivity(intent)
        }
    }

    fun copyEmail(email: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Creator Email", email))
        Toast.makeText(context, "Copied $email", Toast.LENGTH_SHORT).show()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = RoiDarkBg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxSize()
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("credits_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = "Contact & Credits",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    Surface(
                        onClick = onOpenComplianceCarousel,
                        shape = RoundedCornerShape(20.dp),
                        color = RoiCardBg,
                        modifier = Modifier.border(1.dp, RoiBorder, RoundedCornerShape(20.dp))
                    ) {
                        Text(
                            text = "GDPR & Privacy",
                            style = MaterialTheme.typography.labelMedium,
                            color = RoiTeal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // The ROI Architect Banner
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = RoiCardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RoiBorder, MaterialTheme.shapes.large)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_roi_banner),
                                    contentDescription = "The ROI Architect banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    RoiDarkBg.copy(alpha = 0.72f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    }

                    // CREATOR & ARCHITECT Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = RoiCardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RoiBorder, MaterialTheme.shapes.large)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_giovanni_avatar),
                                    contentDescription = "Giovanni Burdi portrait",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, RoiBorder, RoundedCornerShape(16.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "CREATOR & ARCHITECT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = RoiTeal
                                    )
                                    Text(
                                        text = "Giovanni Burdi",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "WebMaster & Developer · Founder of The ROI Architect™",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCBD5E1)
                                    )
                                }
                            }
                        }
                    }

                    // CONTATTO UFFICIALE Card
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = RoiCardBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, RoiBorder, MaterialTheme.shapes.large)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_giovanni_contact),
                                        contentDescription = "Giovanni Burdi contact photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, RoiBorder, RoundedCornerShape(16.dp))
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "CONTATTO UFFICIALE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF94A3B8)
                                        )
                                        Text(
                                            text = "Giovanni Burdi · Web Developer",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "giovanni.burdi@gmail.com",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = RoiBlue
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { sendEmail("giovanni.burdi@gmail.com") },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF1D4ED8),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("contact_email_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Direct Contact")
                                    }
                                    Surface(
                                        onClick = { copyEmail("giovanni.burdi@gmail.com") },
                                        shape = RoundedCornerShape(24.dp),
                                        color = Color(0xFF1E293B),
                                        modifier = Modifier.height(40.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy email address",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Copy",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // OFFICIAL CHANNELS & PORTFOLIO Header
                    item {
                        Text(
                            text = "OFFICIAL CHANNELS & PORTFOLIO",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF94A3B8),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    item {
                        ChannelCard(
                            title = "Official Website — GBHub",
                            subtitle = "gbhub-nu.vercel.app",
                            icon = Icons.Default.Language,
                            accentColor = RoiTeal,
                            onClick = { openUrl("https://gbhub-nu.vercel.app") }
                        )
                    }
                    item {
                        ChannelCard(
                            title = "Giovanni Burdi — LinkedIn",
                            subtitle = "Connect on LinkedIn",
                            icon = Icons.Default.Work,
                            accentColor = RoiBlue,
                            onClick = { openUrl("https://gbhub-nu.vercel.app") }
                        )
                    }
                    item {
                        ChannelCard(
                            title = "The ROI Architect™ — Company",
                            subtitle = "LinkedIn Organization",
                            icon = Icons.Default.Business,
                            accentColor = RoiGold,
                            onClick = { openUrl("https://gbhub-nu.vercel.app") }
                        )
                    }
                    item {
                        ChannelCard(
                            title = "The ViewPoint — Newsletter",
                            subtitle = "LinkedIn Editorial Newsletter",
                            icon = Icons.Default.Newspaper,
                            accentColor = Color(0xFFA78BFA),
                            onClick = { openUrl("https://gbhub-nu.vercel.app") }
                        )
                    }
                    item {
                        ChannelCard(
                            title = "Linktree Portfolio",
                            subtitle = "Curated projects & channels",
                            icon = Icons.Default.AccountTree,
                            accentColor = Color(0xFF4ADE80),
                            onClick = { openUrl("https://gbhub-nu.vercel.app") }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }

                // Footer bar matching reference card
                Surface(
                    color = Color(0xFF070910),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "The ROI Architect™ · by Giovanni Burdi",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Let's Scale What Matters",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoiGold
                            )
                        }
                        Surface(
                            onClick = onBack,
                            shape = RoundedCornerShape(10.dp),
                            color = RoiCardBg,
                            modifier = Modifier.border(1.dp, RoiBorder, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "Close",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoiCardBg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, RoiBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.OpenInNew,
                contentDescription = "Open $title",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
