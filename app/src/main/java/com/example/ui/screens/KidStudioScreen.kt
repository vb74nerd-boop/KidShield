package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomMediaStorage
import com.example.model.AppSkin
import com.example.model.AvatarAccessory
import com.example.model.AvatarCharacter
import com.example.model.AvatarFrameStyle
import com.example.model.CustomMediaSlot
import com.example.model.KidCustomizationConfig
import com.example.model.KidEmoticonLibrary
import com.example.model.WidgetAnimationStyle
import com.example.ui.animations.EmoticonBurstOverlay
import com.example.ui.animations.KidAvatarBadge
import com.example.ui.animations.KidBrandLogo
import com.example.ui.animations.kidAnimatedWidget
import com.example.ui.animations.kidBounceTap

private enum class StudioSection(val label: String) {
    SKINS("Skins & Motion"),
    AVATAR("Avatar Creator"),
    MEDIA("Logo & Photos"),
    EMOTICONS("Emoticons")
}

private val avatarPaletteHexes = listOf(
    0xFF4F46E5,
    0xFF0D8A7B,
    0xFFDB2777,
    0xFFEA580C,
    0xFF0EA5E9,
    0xFF059669,
    0xFF7C3AED,
    0xFFD97706
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KidStudioScreen(
    childName: String,
    config: KidCustomizationConfig,
    burstId: Int,
    isFullScreenLocked: Boolean,
    onBack: () -> Unit,
    onSelectSkin: (AppSkin) -> Unit,
    onSelectAnimation: (WidgetAnimationStyle) -> Unit,
    onUpdateAvatarCreator: (AvatarCharacter, AvatarAccessory, AvatarFrameStyle, Long) -> Unit,
    onToggleUseUploadedAvatar: (Boolean) -> Unit,
    onUploadCustomImage: (CustomMediaSlot, Uri) -> Unit,
    onResetCustomImage: (CustomMediaSlot) -> Unit,
    onSelectEmoticon: (String) -> Unit
) {
    BackHandler { onBack() }

    var activeSection by remember { mutableStateOf(StudioSection.SKINS) }
    var pendingSlot by remember { mutableStateOf(CustomMediaSlot.AVATAR) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadCustomImage(pendingSlot, uri)
        }
    }

    fun launchPicker(slot: CustomMediaSlot) {
        pendingSlot = slot
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = if (isFullScreenLocked) WindowInsets(0) else WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("kid_studio_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = "Kid Customization Studio",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${config.skin.displayName} · ${config.animationStyle.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Live Interactive Preview Card
                item {
                    val customBanner = remember(config.uploadedBannerPath) {
                        CustomMediaStorage.decodeFileBitmap(config.uploadedBannerPath)
                    }
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .kidAnimatedWidget(config.animationStyle, index = 0)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        ) {
                            if (customBanner != null) {
                                Image(
                                    bitmap = customBanner.asImageBitmap(),
                                    contentDescription = "Custom kid banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kid_studio_banner),
                                    contentDescription = "Kid customization studio artwork",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.65f),
                                                Color.Black.copy(alpha = 0.2f)
                                            )
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    KidAvatarBadge(
                                        config = config,
                                        size = 86.dp
                                    )
                                    EmoticonBurstOverlay(
                                        emoticon = config.activeEmoticon,
                                        burstId = burstId
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KidBrandLogo(
                                            uploadedLogoPath = config.uploadedLogoPath,
                                            size = 30.dp
                                        )
                                        Text(
                                            text = "$childName's Space",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "${config.avatarCharacter.displayName} · Mood ${config.activeEmoticon}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${config.skin.displayName} · ${config.animationStyle.displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Studio Section Switcher
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioSection.entries.forEach { section ->
                            val icon = when (section) {
                                StudioSection.SKINS -> Icons.Default.Palette
                                StudioSection.AVATAR -> Icons.Default.Face
                                StudioSection.MEDIA -> Icons.Default.AddPhotoAlternate
                                StudioSection.EMOTICONS -> Icons.Default.EmojiEmotions
                            }
                            FilterChip(
                                selected = activeSection == section,
                                onClick = { activeSection = section },
                                leadingIcon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(section.label) },
                                modifier = Modifier.testTag("studio_tab_${section.name.lowercase()}")
                            )
                        }
                    }
                }

                when (activeSection) {
                    StudioSection.SKINS -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "App Color Skins",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    AppSkin.entries.forEach { skin ->
                                        val selected = config.skin == skin
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .kidBounceTap { onSelectSkin(skin) }
                                                .testTag("skin_option_${skin.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    listOf(skin.primaryHex, skin.secondaryHex, skin.tertiaryHex).forEach { hex ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(hex))
                                                        )
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = skin.displayName,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = skin.tagline,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected skin",
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Animation,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "Widget Animation Library",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    WidgetAnimationStyle.entries.forEachIndexed { idx, style ->
                                        val selected = config.animationStyle == style
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .kidAnimatedWidget(style, index = idx)
                                                .kidBounceTap { onSelectAnimation(style) }
                                                .testTag("anim_option_${style.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = style.displayName,
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    Text(
                                                        text = style.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Active animation",
                                                        tint = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioSection.AVATAR -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "1. Pick Your Character",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AvatarCharacter.entries.forEach { character ->
                                            val selected = !config.useUploadedAvatar && config.avatarCharacter == character
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                                },
                                                modifier = Modifier
                                                    .kidBounceTap {
                                                        onUpdateAvatarCreator(
                                                            character,
                                                            config.avatarAccessory,
                                                            config.avatarFrameStyle,
                                                            character.accentHex
                                                        )
                                                    }
                                                    .testTag("avatar_char_${character.name.lowercase()}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(text = character.emoji, fontSize = 20.sp)
                                                    Text(
                                                        text = character.displayName,
                                                        style = MaterialTheme.typography.labelLarge
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text(
                                        text = "2. Accessory Badge",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AvatarAccessory.entries.forEach { accessory ->
                                            FilterChip(
                                                selected = config.avatarAccessory == accessory,
                                                onClick = {
                                                    onUpdateAvatarCreator(
                                                        config.avatarCharacter,
                                                        accessory,
                                                        config.avatarFrameStyle,
                                                        config.avatarBgHex
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        if (accessory.badgeEmoji.isNotEmpty()) {
                                                            "${accessory.badgeEmoji} ${accessory.displayName}"
                                                        } else {
                                                            accessory.displayName
                                                        }
                                                    )
                                                }
                                            )
                                        }
                                    }

                                    Text(
                                        text = "3. Animated Ring Frame",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AvatarFrameStyle.entries.forEach { frame ->
                                            FilterChip(
                                                selected = config.avatarFrameStyle == frame,
                                                onClick = {
                                                    onUpdateAvatarCreator(
                                                        config.avatarCharacter,
                                                        config.avatarAccessory,
                                                        frame,
                                                        config.avatarBgHex
                                                    )
                                                },
                                                label = { Text(frame.displayName) }
                                            )
                                        }
                                    }

                                    Text(
                                        text = "4. Avatar Glow Color",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        avatarPaletteHexes.forEach { hex ->
                                            val selected = config.avatarBgHex == hex
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                                    .border(
                                                        width = if (selected) 3.dp else 1.dp,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onBackground
                                                        } else {
                                                            Color.White.copy(alpha = 0.6f)
                                                        },
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        onUpdateAvatarCreator(
                                                            config.avatarCharacter,
                                                            config.avatarAccessory,
                                                            config.avatarFrameStyle,
                                                            hex
                                                        )
                                                    }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioSection.MEDIA -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "Custom Logo, Avatar & Wallpaper Upload",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Upload any photo from your device via Android Photo Picker — zero extra permissions needed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    MediaUploadRow(
                                        title = "Custom Brand / Family Logo",
                                        subtitle = if (config.uploadedLogoPath != null) "Custom logo active" else "Using KidShield logo",
                                        hasCustom = config.uploadedLogoPath != null,
                                        uploadTag = "upload_custom_logo_button",
                                        onUpload = { launchPicker(CustomMediaSlot.LOGO) },
                                        onReset = { onResetCustomImage(CustomMediaSlot.LOGO) }
                                    )

                                    MediaUploadRow(
                                        title = "Custom Kid Avatar Photo",
                                        subtitle = if (config.uploadedAvatarPath != null) "Photo uploaded" else "No custom photo yet",
                                        hasCustom = config.uploadedAvatarPath != null,
                                        uploadTag = "upload_custom_avatar_button",
                                        onUpload = { launchPicker(CustomMediaSlot.AVATAR) },
                                        onReset = { onResetCustomImage(CustomMediaSlot.AVATAR) }
                                    )

                                    if (config.uploadedAvatarPath != null) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Show uploaded photo instead of Avatar Creator",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Switch(
                                                checked = config.useUploadedAvatar,
                                                onCheckedChange = onToggleUseUploadedAvatar
                                            )
                                        }
                                    }

                                    MediaUploadRow(
                                        title = "Custom Hero Banner Wallpaper",
                                        subtitle = if (config.uploadedBannerPath != null) "Custom wallpaper active" else "Using Kid Studio artwork",
                                        hasCustom = config.uploadedBannerPath != null,
                                        uploadTag = "upload_custom_banner_button",
                                        onUpload = { launchPicker(CustomMediaSlot.BANNER) },
                                        onReset = { onResetCustomImage(CustomMediaSlot.BANNER) }
                                    )
                                }
                            }
                        }
                    }

                    StudioSection.EMOTICONS -> {
                        item {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Mood Emoticons & Animated Stickers",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Tap an emoticon to launch an animated burst and pin it to your Avatar badge.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        KidEmoticonLibrary.defaultMoods.forEach { emoji ->
                                            val selected = config.activeEmoticon == emoji
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.tertiaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                                },
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .kidBounceTap { onSelectEmoticon(emoji) }
                                                    .testTag("studio_emoticon_$emoji")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(text = emoji, fontSize = 26.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun MediaUploadRow(
    title: String,
    subtitle: String,
    hasCustom: Boolean,
    uploadTag: String,
    onUpload: () -> Unit,
    onReset: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hasCustom) {
                OutlinedButton(onClick = onReset) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset $title",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Button(
                onClick = onUpload,
                modifier = Modifier.testTag(uploadTag)
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload")
            }
        }
    }
}
