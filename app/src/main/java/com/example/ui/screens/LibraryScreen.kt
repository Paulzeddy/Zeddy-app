package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GameCategory
import com.example.model.GameRegistry
import com.example.ui.components.GameGridCard
import com.example.viewmodel.ArcadeUiState
import com.example.viewmodel.LibrarySort

@Composable
fun LibraryScreen(
    uiState: ArcadeUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (GameCategory?) -> Unit,
    onToggleFavorites: () -> Unit,
    onSelectSort: (LibrarySort) -> Unit,
    onPlayGame: (String) -> Unit,
    onToggleFavoriteGame: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredGames = remember(
        uiState.searchQuery,
        uiState.selectedCategory,
        uiState.favoritesOnly,
        uiState.sortMode,
        uiState.records
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        val base = GameRegistry.allGames.filter { game ->
            val matchesCat = uiState.selectedCategory == null || game.category == uiState.selectedCategory
            val matchesFav = !uiState.favoritesOnly || (uiState.records[game.id]?.isFavorite == true)
            val matchesSearch = q.isEmpty() ||
                game.title.lowercase().contains(q) ||
                game.tagline.lowercase().contains(q) ||
                game.category.displayName.lowercase().contains(q)
            matchesCat && matchesFav && matchesSearch
        }
        when (uiState.sortMode) {
            LibrarySort.DEFAULT -> base
            LibrarySort.AZ -> base.sortedBy { it.title }
            LibrarySort.HIGH_SCORE -> base.sortedByDescending { uiState.records[it.id]?.highScore ?: 0 }
            LibrarySort.MOST_PLAYED -> base.sortedByDescending { uiState.records[it.id]?.timesPlayed ?: 0 }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Game Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "${filteredGames.size} of ${GameRegistry.allGames.size} playable games",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilterChip(
                selected = uiState.favoritesOnly,
                onClick = onToggleFavorites,
                label = { Text("Favorites") },
                leadingIcon = {
                    Icon(
                        imageVector = if (uiState.favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                modifier = Modifier.testTag("library_favorites_filter")
            )
        }

        Spacer(Modifier.height(12.dp))

        // Search Field
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search ${GameRegistry.allGames.size} games (e.g. Soccer, Chess, 2048)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Category filter row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = uiState.selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("All (${GameRegistry.allGames.size})") },
                    modifier = Modifier.testTag("cat_chip_all")
                )
            }
            items(GameCategory.entries) { cat ->
                val catCount = remember(cat) { GameRegistry.getByCategory(cat).size }
                FilterChip(
                    selected = uiState.selectedCategory == cat,
                    onClick = {
                        onSelectCategory(if (uiState.selectedCategory == cat) null else cat)
                    },
                    label = { Text("${cat.shortName} ($catCount)") },
                    leadingIcon = {
                        Icon(cat.icon, contentDescription = null, tint = cat.accent, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("cat_chip_${cat.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Sort bar
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibrarySort.entries) { sort ->
                AssistChip(
                    onClick = { onSelectSort(sort) },
                    label = { Text(sort.label) },
                    colors = if (uiState.sortMode == sort) {
                        AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        AssistChipDefaults.assistChipColors()
                    }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (filteredGames.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No matching games found", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Try clearing your search or category filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredGames, key = { it.id }) { game ->
                    GameGridCard(
                        game = game,
                        record = uiState.records[game.id],
                        onPlay = { onPlayGame(game.id) },
                        onToggleFavorite = { onToggleFavoriteGame(game.id) }
                    )
                }
            }
        }
    }
}
