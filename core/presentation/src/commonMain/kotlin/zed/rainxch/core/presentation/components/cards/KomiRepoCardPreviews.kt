package zed.rainxch.core.presentation.components.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.collections.immutable.persistentListOf
import zed.rainxch.core.domain.model.repository.DiscoveryPlatform
import zed.rainxch.core.presentation.personality.classicPersonality
import zed.rainxch.core.presentation.personality.manga.MangaAccent
import zed.rainxch.core.presentation.personality.manga.MangaPaper
import zed.rainxch.core.presentation.personality.mangaPersonality
import zed.rainxch.core.presentation.personality.utils.PersonalityPreview
import zed.rainxch.core.presentation.spacing.Spacing

@Composable
private fun PreviewCards() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        KomiRepoCard(
            name = "immich",
            owner = "immich-app",
            language = "TypeScript",
            description = "High-performance self-hosted photo and video management. Back up and browse your library from any device.",
            platforms = persistentListOf(DiscoveryPlatform.Android),
            stars = 102900,
            downloads = 4946278,
            releasedAgoDays = 4,
            feed = KomiRepoCardFeed.Popular,
            rank = 1,
            dailyStars = 1820,
            onOpen = {},
        )
        KomiRepoCard(
            name = "localsend",
            owner = "localsend",
            language = "Dart",
            description = "Open-source AirDrop alternative that shares files to nearby devices over your local network.",
            platforms =
                persistentListOf(
                    DiscoveryPlatform.Android,
                    DiscoveryPlatform.Windows,
                    DiscoveryPlatform.Macos,
                    DiscoveryPlatform.Linux,
                ),
            stars = 62100,
            downloads = 8330000,
            releasedAgoDays = 5,
            feed = KomiRepoCardFeed.Trending,
            dailyStars = 980,
            version = "1.17.0",
            onOpen = {},
        )
        KomiRepoCard(
            name = "jellyfin",
            owner = "jellyfin",
            language = "C#",
            description = "The free software media system that puts you in control of streaming your media.",
            platforms = persistentListOf(DiscoveryPlatform.Android, DiscoveryPlatform.Linux),
            stars = 38400,
            downloads = 12040000,
            releasedAgoDays = 3,
            feed = KomiRepoCardFeed.Release,
            version = "10.9.11",
            onOpen = {},
        )
    }
}

@Preview
@Composable
private fun KomiRepoCardMangaPreview() {
    PersonalityPreview(mangaPersonality()) { PreviewCards() }
}

@Preview
@Composable
private fun KomiRepoCardMangaNightPreview() {
    PersonalityPreview(
        mangaPersonality(
            paper = MangaPaper.NIGHT,
            accent = MangaAccent.SUN,
        ),
    ) { PreviewCards() }
}

@Preview
@Composable
private fun KomiRepoCardClassicPreview() {
    PersonalityPreview(classicPersonality()) { PreviewCards() }
}
