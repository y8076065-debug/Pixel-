package com.example.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.PastelCard
import com.example.ui.theme.LocalDesignTokens

private data class LibraryTile(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val tag: String,
  val tint: Color,
  val onClick: () -> Unit,
)

@Composable
fun LibraryScreen(
  onOpenGoals: () -> Unit,
  onOpenCountdowns: () -> Unit,
  onOpenJournal: () -> Unit,
  onOpenMemoryLane: () -> Unit,
  onOpenMoodEnergy: () -> Unit,
  onOpenWrapped: () -> Unit,
  onOpenInspiration: () -> Unit,
  onOpenQuickInbox: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenWidgetsCustomize: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val tiles =
    listOf(
      LibraryTile("Goals & Milestones", "Numeric targets, checklists & linked habits", Icons.Outlined.Flag, "lib_goals", tokens.accent, onOpenGoals),
      LibraryTile("Countdowns", "Days left to trips, launches & milestones", Icons.Outlined.HourglassBottom, "lib_countdowns", tokens.tertiaryAccent, onOpenCountdowns),
      LibraryTile("Daily Journal", "Multi-entry reflections, photos & PIN privacy", Icons.Outlined.MenuBook, "lib_journal", tokens.secondaryAccent, onOpenJournal),
      LibraryTile("Memory Lane", "Unified stream & On This Day highlights", Icons.Outlined.PhotoAlbum, "lib_memories", tokens.secondaryAccent, onOpenMemoryLane),
      LibraryTile("Mood & Energy", "Gentle 1–5 check-ins & energy trends", Icons.Outlined.FavoriteBorder, "lib_mood", tokens.accent, onOpenMoodEnergy),
      LibraryTile("Little Days Wrapped", "Monthly & yearly story cards + image share", Icons.Outlined.AutoAwesome, "lib_wrapped", tokens.tertiaryAccent, onOpenWrapped),
      LibraryTile("Daily Inspiration", "Calm quotes deck & custom affirmations", Icons.Outlined.FormatQuote, "lib_inspiration", tokens.accent, onOpenInspiration),
      LibraryTile("Quick Inbox", "Triage captured thoughts into tasks, events & habits", Icons.Outlined.Inbox, "lib_inbox", tokens.tertiaryAccent, onOpenQuickInbox),
      LibraryTile("Search Everything", "Search tasks, journals, events, goals & sessions", Icons.Outlined.Search, "lib_search", tokens.accent, onOpenSearch),
      LibraryTile("Customize Widgets", "Reorder, resize & toggle Today's dashboard widgets", Icons.Outlined.DashboardCustomize, "lib_widgets", tokens.secondaryAccent, onOpenWidgetsCustomize),
      LibraryTile("Theme, Backups & Settings", "8 Design Modes, selective export & full restore", Icons.Outlined.Settings, "lib_settings", tokens.accent, onOpenSettings),
    )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Column {
        Text("Library", style = MaterialTheme.typography.displayMedium)
        Text(
          "Your calm Life OS spaces, memories & tools",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
    }

    items(tiles, key = { it.tag }) { tile ->
      PastelCard(
        tintColor = tile.tint,
        onClick = tile.onClick,
        modifier = Modifier.fillMaxWidth().testTag(tile.tag),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = tile.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(tile.title, style = MaterialTheme.typography.titleMedium)
            Text(
              tile.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item { Spacer(modifier = Modifier.height(80.dp)) }
  }
}
