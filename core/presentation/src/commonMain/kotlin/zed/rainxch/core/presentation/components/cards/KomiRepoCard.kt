package zed.rainxch.core.presentation.components.cards

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import zed.rainxch.core.domain.model.repository.DiscoveryPlatform
import zed.rainxch.core.presentation.components.GitHubStoreImage
import zed.rainxch.core.presentation.components.chips.KomiChip
import zed.rainxch.core.presentation.components.chips.KomiChipKind
import zed.rainxch.core.presentation.components.chips.KomiChipSize
import zed.rainxch.core.presentation.components.dividers.KomiVerticalDivider
import zed.rainxch.core.presentation.components.reviews.CompactRating
import zed.rainxch.core.presentation.components.surfaces.KomiScreentone
import zed.rainxch.core.presentation.components.surfaces.KomiSurface
import zed.rainxch.core.presentation.components.surfaces.KomiSurfaceElevation
import zed.rainxch.core.presentation.components.text.KomiText
import zed.rainxch.core.presentation.components.text.KomiTextRole
import zed.rainxch.core.presentation.locals.LocalPersonality
import zed.rainxch.core.presentation.personality.ClassicPersonality
import zed.rainxch.core.presentation.personality.MangaPersonality
import zed.rainxch.core.presentation.personality.manga.decoration.StarburstShape
import zed.rainxch.core.presentation.personality.manga.decoration.halftoneOverlay
import zed.rainxch.core.presentation.personality.manga.decoration.screentoneFill
import zed.rainxch.core.presentation.personality.model.PersonalityColors
import zed.rainxch.core.presentation.utils.formatReleasedAgo
import zed.rainxch.core.presentation.utils.toIcon
import zed.rainxch.core.presentation.utils.toLabel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun KomiRepoCard(
    name: String,
    owner: String,
    language: String,
    description: String,
    platforms: ImmutableList<DiscoveryPlatform>,
    stars: Int,
    downloads: Int,
    releasedAgoDays: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    monogram: String? = null,
    imageUrl: String? = null,
    feed: KomiRepoCardFeed = KomiRepoCardFeed.Plain,
    rank: Int = 1,
    version: String? = null,
    dailyStars: Int = 0,
    compact: Boolean = false,
    index: Int = 0,
    tilt: Boolean = false,
    releasedAt: String? = null,
    ratingAverage: Double? = null,
    ratingCount: Int = 0,
    aiSummary: String? = null,
    aiSummaryLoading: Boolean = false,
    aiSummaryError: String? = null,
    onGenerateAiSummary: (() -> Unit)? = null,
) {
    val colors = LocalPersonality.current.colors
    val tiltDeg =
        if (tilt) {
            if (index % 2 != 0) 0.4f else -0.4f
        } else {
            0f
        }
    val gap = if (compact) 9.dp else 11.dp
    val splitAiPanel = !compact && onGenerateAiSummary != null

    KomiSurface(
        modifier = modifier.fillMaxWidth(),
        elevation = KomiSurfaceElevation.Card,
        screentone = KomiScreentone.Corner,
        onClick = if (splitAiPanel) null else onOpen,
        onLongClick = if (splitAiPanel) null else onLongPress,
        tilt = tiltDeg,
        contentPadding = PaddingValues(if (compact) 13.dp else 15.dp),
    ) {
        if (compact) {
            RepoCardMainContent(
                name = name,
                owner = owner,
                language = language,
                description = description,
                platforms = platforms,
                stars = stars,
                downloads = downloads,
                releasedAgoDays = releasedAgoDays,
                monogram = monogram,
                imageUrl = imageUrl,
                feed = feed,
                rank = rank,
                version = version,
                dailyStars = dailyStars,
                compact = true,
                releasedAt = releasedAt,
                ratingAverage = ratingAverage,
                ratingCount = ratingCount,
                colors = colors,
                gap = gap,
            )
        } else {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                RepoCardMainContent(
                    name = name,
                    owner = owner,
                    language = language,
                    description = description,
                    platforms = platforms,
                    stars = stars,
                    downloads = downloads,
                    releasedAgoDays = releasedAgoDays,
                    monogram = monogram,
                    imageUrl = imageUrl,
                    feed = feed,
                    rank = rank,
                    version = version,
                    dailyStars = dailyStars,
                    compact = false,
                    releasedAt = releasedAt,
                    ratingAverage = ratingAverage,
                    ratingCount = ratingCount,
                    colors = colors,
                    gap = gap,
                    modifier =
                        Modifier
                            .weight(2f)
                            .combinedClickable(
                                onClick = onOpen,
                                onLongClick = onLongPress,
                            ),
                )
                KomiVerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    thickness = 1.dp,
                )
                AiSummaryPanel(
                    summary = aiSummary,
                    loading = aiSummaryLoading,
                    error = aiSummaryError,
                    onGenerate = onGenerateAiSummary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun inkAvatarFilter(dark: Boolean): ColorFilter {
    val saturation = 0.15f
    val contrast = if (dark) 1.05f else 1.15f
    val brightness = if (dark) 0.95f else 1.02f
    val keep = 1f - saturation
    val cb = contrast * brightness
    val t = (-.5f * contrast + .5f) * 255f
    val lr = 0.299f
    val lg = 0.587f
    val lb = 0.114f
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                cb * (lr * keep + saturation),
                cb * (lg * keep),
                cb * (lb * keep),
                0f,
                t,
                cb * (lr * keep),
                cb * (lg * keep + saturation),
                cb * (lb * keep),
                0f,
                t,
                cb * (lr * keep),
                cb * (lg * keep),
                cb * (lb * keep + saturation),
                0f,
                t,
                0f,
                0f,
                0f,
                1f,
                0f,
            ),
        ),
    )
}

private val InkAvatarFilterDay = inkAvatarFilter(dark = false)
private val InkAvatarFilterNight = inkAvatarFilter(dark = true)

@Composable
private fun CardIconTile(
    monogram: String,
    imageUrl: String?,
    size: Dp,
    colors: PersonalityColors,
) {
    val hasImage = !imageUrl.isNullOrBlank()
    when (LocalPersonality.current) {
        is MangaPersonality -> {
            Box(
                modifier =
                    Modifier
                        .size(size)
                        .clipToBounds()
                        .background(color = colors.surface)
                        .then(
                            if (hasImage) {
                                Modifier
                            } else {
                                Modifier.screentoneFill(
                                    color = colors.onSurface,
                                    opacity = colors.screentoneOpacity + 0.06f,
                                )
                            },
                        ).border(width = 2.5.dp, color = colors.outline),
                contentAlignment = Alignment.Center,
            ) {
                if (hasImage) {
                    GitHubStoreImage(
                        imageModel = { imageUrl },
                        modifier =
                            Modifier
                                .matchParentSize()
                                .halftoneOverlay(
                                    color = colors.onSurface,
                                    opacity = colors.screentoneOpacity + 0.06f,
                                ),
                        colorFilter = if (colors.isDark) InkAvatarFilterNight else InkAvatarFilterDay,
                    )
                } else {
                    MonogramText(monogram = monogram, color = colors.onSurface, fontSize = (size.value * 0.46f).sp)
                }
            }
        }

        is ClassicPersonality -> {
            Box(
                modifier =
                    Modifier
                        .size(size)
                        .clip(RoundedCornerShape(14.dp))
                        .background(color = colors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (hasImage) {
                    GitHubStoreImage(
                        imageModel = { imageUrl },
                        modifier = Modifier.matchParentSize(),
                    )
                } else {
                    MonogramText(monogram = monogram, color = colors.onSurface, fontSize = (size.value * 0.42f).sp)
                }
            }
        }
    }
}

@Composable
private fun CardBadge(
    feed: KomiRepoCardFeed,
    rank: Int,
    dailyStars: Int,
    version: String?,
    releasedAgoDays: Int,
    colors: PersonalityColors,
) {
    if (feed == KomiRepoCardFeed.Plain) return
    when (LocalPersonality.current) {
        is MangaPersonality -> {
            when (feed) {
                KomiRepoCardFeed.Popular -> {
                    RankStamp(rank = rank, colors = colors)
                }

                KomiRepoCardFeed.Trending -> {
                    if (dailyStars > 0) {
                        BurstBadge(text = "+${fmtCompact(dailyStars)}", colors = colors)
                    }
                }

                KomiRepoCardFeed.Release -> {
                    NewReleaseStamp(
                        version = version,
                        showStamp = releasedAgoDays <= 7,
                        colors = colors,
                    )
                }

                KomiRepoCardFeed.Plain -> {}
            }
        }

        is ClassicPersonality -> {
            ClassicBadge(
                feed = feed,
                rank = rank,
                dailyStars = dailyStars,
                releasedAgoDays = releasedAgoDays,
                colors = colors,
            )
        }
    }
}

@Composable
private fun RankStamp(
    rank: Int,
    colors: PersonalityColors,
) {
    Box(modifier = Modifier.size(52.dp).rotate(-8f), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(colors.primary)
                    .border(width = 2.5.dp, color = colors.outline, shape = CircleShape),
        )
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .padding(
                        3.dp,
                    ).border(
                        width = 1.5.dp,
                        color = colors.onPrimary.copy(alpha = 0.55f),
                        shape = CircleShape,
                    ),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            KomiText(text = "NO.", role = KomiTextRole.Overline, color = colors.onPrimary)
            KomiText(text = rank.toString().padStart(2, '0'), role = KomiTextRole.Numeral, color = colors.onPrimary)
        }
    }
}

@Composable
private fun BurstBadge(
    text: String,
    colors: PersonalityColors,
) {
    Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .background(color = colors.primary, shape = StarburstShape())
                    .border(width = 2.dp, color = colors.outline, shape = StarburstShape()),
        )
        KomiText(
            text = text,
            role = KomiTextRole.Stamp,
            color = colors.onPrimary,
            modifier = Modifier.rotate(-6f),
        )
    }
}

@Composable
private fun NewReleaseStamp(
    version: String?,
    showStamp: Boolean,
    colors: PersonalityColors,
) {
    if (!showStamp) return
    Column(horizontalAlignment = Alignment.End) {
        Box(
            modifier =
                Modifier
                    .rotate(2f)
                    .background(color = colors.primary)
                    .border(width = 2.dp, color = colors.outline)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            KomiText(text = "New Release", role = KomiTextRole.Overline, color = colors.onPrimary)
        }
        if (version != null) {
            KomiText(
                text = "v$version",
                role = KomiTextRole.Mono,
                color = colors.onSurface,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ClassicBadge(
    feed: KomiRepoCardFeed,
    rank: Int,
    dailyStars: Int,
    releasedAgoDays: Int,
    colors: PersonalityColors,
) {
    val text =
        when (feed) {
            KomiRepoCardFeed.Popular -> "No. $rank"
            KomiRepoCardFeed.Trending -> "+${fmtCompact(dailyStars)}"
            KomiRepoCardFeed.Release -> "New"
            KomiRepoCardFeed.Plain -> ""
        }
    val show =
        (feed != KomiRepoCardFeed.Release || releasedAgoDays <= 7) &&
            (feed != KomiRepoCardFeed.Trending || dailyStars > 0)
    if (text.isNotEmpty() && show) {
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(color = colors.primaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            KomiText(text = text, role = KomiTextRole.LabelSmall, color = colors.onPrimaryContainer)
        }
    }
}

@Composable
private fun Stat(
    icon: ImageVector,
    value: String,
    colors: PersonalityColors,
    hero: Boolean = false,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = if (hero) colors.primary else colors.onSurface,
        )
        KomiText(text = value, role = KomiTextRole.Caption, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

// The monogram stands in for an app icon, so it scales with its tile rather than following the type scale.
@Composable
private fun MonogramText(
    monogram: String,
    color: Color,
    fontSize: TextUnit,
) {
    Text(
        text = monogram.uppercase(),
        color = color,
        maxLines = 1,
        style =
            LocalPersonality.current.type.display
                .copy(fontSize = fontSize, lineHeight = fontSize),
    )
}

@Composable
private fun Diamond(color: Color) {
    Box(modifier = Modifier.size(4.dp).rotate(45f).background(color))
}

private fun fmtCompact(n: Int): String =
    when {
        n >= 1_000_000 -> shorten(n / 1_000_000.0, n >= 10_000_000) + "M"
        n >= 1_000 -> shorten(n / 1_000.0, n >= 10_000) + "k"
        else -> n.toString()
    }

private fun shorten(
    value: Double,
    zeroDecimals: Boolean,
): String {
    if (zeroDecimals) return value.roundToInt().toString()
    val rounded = (value * 10).roundToInt() / 10.0
    return if (rounded == rounded.toLong().toDouble()) {
        rounded
            .toLong()
            .toString()
    } else {
        rounded.toString()
    }
}

@Suppress("CyclomaticComplexMethod")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepoCardMainContent(
    name: String,
    owner: String,
    language: String,
    description: String,
    platforms: ImmutableList<DiscoveryPlatform>,
    stars: Int,
    downloads: Int,
    releasedAgoDays: Int,
    monogram: String?,
    imageUrl: String?,
    feed: KomiRepoCardFeed,
    rank: Int,
    version: String?,
    dailyStars: Int,
    compact: Boolean,
    releasedAt: String?,
    ratingAverage: Double?,
    ratingCount: Int,
    colors: PersonalityColors,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            CardIconTile(
                monogram = monogram ?: name.take(2),
                imageUrl = imageUrl,
                size = if (compact) 40.dp else 60.dp,
                colors = colors,
            )
            Column(modifier = Modifier.weight(1f)) {
                KomiText(
                    text = name,
                    role = KomiTextRole.CardTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    KomiText(
                        text = "@$owner",
                        role = KomiTextRole.Caption,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!compact) {
                        Diamond(color = colors.onSurfaceVariant)
                        KomiText(
                            text = language,
                            role = KomiTextRole.Caption,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                if (ratingAverage != null && ratingCount > 0) {
                    CompactRating(
                        average = ratingAverage,
                        count = ratingCount,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (!compact) {
                CardBadge(
                    feed = feed,
                    rank = rank,
                    dailyStars = dailyStars,
                    version = version,
                    releasedAgoDays = releasedAgoDays,
                    colors = colors,
                )
            }
        }

        KomiText(
            text = description,
            role = KomiTextRole.Body,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = gap),
        )

        if (compact && (platforms.isNotEmpty() || feed != KomiRepoCardFeed.Plain)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = gap),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                platforms.forEach { platform ->
                    platform.toIcon()?.let { icon ->
                        Icon(
                            imageVector = icon,
                            contentDescription = platform.toLabel(),
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                CardBadge(
                    feed = feed,
                    rank = rank,
                    dailyStars = dailyStars,
                    version = version,
                    releasedAgoDays = releasedAgoDays,
                    colors = colors,
                )
            }
        } else if (platforms.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = gap),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                platforms.forEach { platform ->
                    KomiChip(
                        label = platform.toLabel(),
                        kind = KomiChipKind.Info,
                        size = KomiChipSize.Md,
                        leadingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                platform.toIcon()?.let { icon ->
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = colors.onSurface,
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(top = if (compact) 9.dp else 12.dp),
            thickness = 2.dp,
            color = colors.divider,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = if (compact) 9.dp else 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Stat(
                    icon = Icons.Filled.Star,
                    value = fmtCompact(stars),
                    colors = colors,
                    hero = true,
                )
                Stat(
                    icon = Icons.Outlined.Download,
                    value = fmtCompact(downloads),
                    colors = colors,
                )
                if (!compact) {
                    formatReleasedAgo(releasedAt)?.let { ago ->
                        Stat(
                            icon = Icons.Outlined.Schedule,
                            value = ago,
                            colors = colors,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!compact) {
                    KomiText(
                        text = "Read",
                        role = KomiTextRole.LabelSmall,
                        color = colors.onSurface,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = colors.onSurface,
                )
            }
        }
    }
}
