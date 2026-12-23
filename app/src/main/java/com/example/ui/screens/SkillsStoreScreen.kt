package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ForkRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FetchedSkillFile
import com.example.model.InstallState
import com.example.model.RemoteSkillRepo
import com.example.model.StoreCategory
import com.example.model.StoreUiState
import com.example.ui.components.MorphingInstallButton
import com.example.ui.components.animatedCyberBorder
import com.example.ui.components.shimmerSweep
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanStream
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.CyberEmeraldContainer
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianBorderBright
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OnCyberEmerald
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioGoldContainer
import com.example.ui.theme.staggeredReveal
import com.example.ui.theme.tactilePressScale

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SkillsStoreScreen(
    searchQuery: String,
    selectedCategory: StoreCategory,
    storeState: StoreUiState,
    installStates: Map<Long, InstallState>,
    previewRepo: RemoteSkillRepo?,
    previewFile: FetchedSkillFile?,
    isLoadingPreview: Boolean,
    previewError: String?,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (StoreCategory) -> Unit,
    onRefresh: () -> Unit,
    onOpenPreview: (RemoteSkillRepo) -> Unit,
    onClosePreview: () -> Unit,
    onInstall: (RemoteSkillRepo, FetchedSkillFile?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    if (previewRepo != null) {
        BackHandler { onClosePreview() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        SharedTransitionLayout(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            AnimatedContent(
                targetState = previewRepo,
                transitionSpec = {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                },
                label = "store_shared_morph"
            ) { currentPreview ->
                if (currentPreview == null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Header & Live Search Bar
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "GitHub Skills Store",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text(
                                        text = "Live search & direct raw SKILL.md installer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRefresh()
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ObsidianCard)
                                        .testTag("refresh_store_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Refresh GitHub store",
                                        tint = CyberEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianCard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animatedCyberBorder(
                                        active = searchQuery.isNotEmpty() || storeState is StoreUiState.Loading,
                                        cornerRadius = 16.dp,
                                        strokeWidth = 1.4.dp
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = stringResource(R.string.cd_search_github),
                                        tint = CyberEmerald,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (searchQuery.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.search_placeholder),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery,
                                            onValueChange = onSearchChange,
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onBackground
                                            ),
                                            cursorBrush = SolidColor(CyberEmerald),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 10.dp)
                                                .testTag("store_search_input")
                                        )
                                    }
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchChange("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.cd_clear_search),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Animated Category Filter Pills
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(StoreCategory.entries) { category ->
                                val selected = category == selectedCategory
                                val bg by animateColorAsState(
                                    targetValue = if (selected) CyberEmeraldContainer else ObsidianCard,
                                    label = "cat_bg"
                                )
                                val fg by animateColorAsState(
                                    targetValue = if (selected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    label = "cat_fg"
                                )
                                val border by animateColorAsState(
                                    targetValue = if (selected) CyberEmerald else ObsidianBorder,
                                    label = "cat_border"
                                )
                                val catSrc = remember { MutableInteractionSource() }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .tactilePressScale(catSrc, targetScale = 0.93f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .shimmerSweep(
                                            enabled = selected,
                                            color = CyberEmerald,
                                            durationMs = 2_000,
                                            maxAlpha = 0.25f
                                        )
                                        .clickable(
                                            interactionSource = catSrc,
                                            indication = null,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCategorySelected(category)
                                            }
                                        )
                                        .testTag("store_category_${category.name.lowercase()}")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = category.label,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        when (storeState) {
                            is StoreUiState.Loading -> {
                                LoadingShimmerList()
                            }

                            is StoreUiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudOff,
                                            contentDescription = "Offline error",
                                            tint = CoralError,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "GitHub Unavailable",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            text = storeState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = onRefresh,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CyberEmerald,
                                                contentColor = OnCyberEmerald
                                            )
                                        ) {
                                            Text("Retry Search")
                                        }
                                    }
                                }
                            }

                            is StoreUiState.Success -> {
                                if (storeState.repos.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .padding(28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.empty_store_title),
                                                style = MaterialTheme.typography.titleLarge
                                            )
                                            Text(
                                                text = stringResource(R.string.empty_store_body),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 4.dp,
                                            bottom = 24.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        itemsIndexed(
                                            items = storeState.repos,
                                            key = { _, r -> r.id }
                                        ) { index, repo ->
                                            val state = installStates[repo.id] ?: InstallState.IDLE
                                            val cardSource = remember { MutableInteractionSource() }
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = ObsidianCard,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (state == InstallState.INSTALLED) {
                                                        CyberEmerald.copy(alpha = 0.5f)
                                                    } else ObsidianBorder
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .staggeredReveal(
                                                        index = index,
                                                        key = "${repo.id}_${storeState.fetchedAtMillis}"
                                                    )
                                                    .sharedBounds(
                                                        sharedContentState = rememberSharedContentState(
                                                            key = "repo_${repo.id}"
                                                        ),
                                                        animatedVisibilityScope = this@AnimatedContent,
                                                        boundsTransform = { _, _ ->
                                                            spring(
                                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            )
                                                        }
                                                    )
                                                    .tactilePressScale(cardSource)
                                                    .clickable(
                                                        interactionSource = cardSource,
                                                        indication = null,
                                                        onClick = { onOpenPreview(repo) }
                                                    )
                                                    .testTag("store_repo_card_${repo.id}")
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = repo.ownerLogin,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = CyberEmerald
                                                            )
                                                            Text(
                                                                text = repo.name,
                                                                style = MaterialTheme.typography.titleMedium.copy(
                                                                    fontWeight = FontWeight.Bold
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = StudioGoldContainer
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(
                                                                    horizontal = 8.dp,
                                                                    vertical = 4.dp
                                                                ),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Star,
                                                                    contentDescription = "Stars",
                                                                    tint = StudioGold,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = formatCount(repo.stars),
                                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                                        fontWeight = FontWeight.Bold
                                                                    ),
                                                                    color = StudioGold
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Text(
                                                        text = repo.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            if (!repo.language.isNullOrBlank()) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    color = ObsidianElevated
                                                                ) {
                                                                    Text(
                                                                        text = repo.language,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = CyanStream,
                                                                        modifier = Modifier.padding(
                                                                            horizontal = 7.dp,
                                                                            vertical = 3.dp
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.ForkRight,
                                                                    contentDescription = "Forks",
                                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = formatCount(repo.forks),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }

                                                        MorphingInstallButton(
                                                            state = state,
                                                            onClick = { onInstall(repo, null) },
                                                            testTag = "install_repo_${repo.id}"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Morphed Shared-Bounds Detail Preview Surface
                    val state = installStates[currentPreview.id] ?: InstallState.IDLE
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, CyberEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(
                                    key = "repo_${currentPreview.id}"
                                ),
                                animatedVisibilityScope = this@AnimatedContent,
                                boundsTransform = { _, _ ->
                                    spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = onClosePreview,
                                    modifier = Modifier.testTag("close_preview_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to store"
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentPreview.fullName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "★ ${formatCount(currentPreview.stars)}  •  ${currentPreview.language ?: "Multi"}  •  branch: ${currentPreview.defaultBranch}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioGold
                                    )
                                }
                            }

                            Text(
                                text = currentPreview.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = previewFile?.fileName ?: "SKILL.md / README.md",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = CyberEmerald
                                )
                                MorphingInstallButton(
                                    state = state,
                                    labelIdle = "Download & Install",
                                    onClick = { onInstall(currentPreview, previewFile) },
                                    testTag = "preview_install_button"
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ObsidianVoid,
                                border = BorderStroke(1.dp, ObsidianBorderBright),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                when {
                                    isLoadingPreview -> {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                CircularProgressIndicator(color = CyberEmerald)
                                                Text(
                                                    text = "Fetching raw skill file from GitHub…",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }

                                    previewError != null -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(20.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = previewError,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = CoralError,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .horizontalScroll(rememberScrollState())
                                                .padding(14.dp)
                                        ) {
                                            Text(
                                                text = previewFile?.content.orEmpty(),
                                                style = CodeTextStyle,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingShimmerList() {
    val highMotion = LocalHighMotion.current
    val pulseAlpha = if (highMotion) {
        val transition = rememberInfiniteTransition(label = "store_shimmer")
        val a by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.78f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "shimmer_alpha"
        )
        a
    } else {
        0.55f
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(5) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(116.dp)
                    .alpha(pulseAlpha)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.45f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianElevated)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianElevated)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(ObsidianElevated)
                    )
                }
            }
        }
    }
}

private fun formatCount(count: Int): String {
    return when {
        count >= 1000 -> String.format("%.1fk", count / 1000f)
        else -> count.toString()
    }
}
