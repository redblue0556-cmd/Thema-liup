package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.AppInfo
import com.example.domain.model.IconStyleMode
import com.example.ui.engine.LiquidGlassSurface
import com.example.ui.engine.frostedPillSurface
import com.example.ui.theme.FrostedWhite
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import kotlinx.coroutines.launch

enum class DrawerFilterTab(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    USER_ONLY("User Apps")
}

@Composable
fun AppDrawerOverlay(
    apps: List<AppInfo>,
    pinnedKeys: Set<String>,
    placedHomeKeys: Set<String>,
    searchQuery: String,
    activeFilter: DrawerFilterTab,
    iconStyleMode: IconStyleMode,
    accentColor: Color,
    refractionIntensity: Float,
    shaderTime: Float,
    autoFocusSearch: Boolean,
    loadIcon: suspend (String) -> ImageBitmap?,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (DrawerFilterTab) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onTogglePin: (AppInfo) -> Unit,
    onTogglePlaceHome: (AppInfo) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onDismiss)

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val indexLetters by remember(apps) {
        derivedStateOf {
            apps.map { it.indexLetter }.distinct()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
            .imePadding()
            .testTag("app_drawer_overlay"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Drawer Header + Close pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.drawer_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = FrostedWhite
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .frostedPillSurface(shape = CircleShape, fillColor = Color(0x28FFFFFF))
                        .testTag("close_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.close_drawer_cd),
                        tint = FrostedWhite
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Liquid Glass Search Field
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                accentColor = accentColor,
                refractionIntensity = refractionIntensity,
                shaderTime = shaderTime,
                showBubbles = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_apps_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedSlate
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = FrostedWhite),
                            cursorBrush = SolidColor(accentColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("drawer_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.clear_search_cd),
                                tint = SilverMist,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawerFilterTab.entries.forEach { tab ->
                    val selected = tab == activeFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(tab) },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.24f),
                            selectedLabelColor = FrostedWhite,
                            containerColor = Color(0x24141C30),
                            labelColor = SilverMist
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color(0x2EFFFFFF),
                            selectedBorderColor = accentColor.copy(alpha = 0.72f)
                        ),
                        modifier = Modifier.testTag("drawer_filter_${tab.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // App Grid + A-Z Scrubber
            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_apps_found),
                        style = MaterialTheme.typography.bodyLarge,
                        color = SilverMist
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 84.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp, end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("drawer_app_grid")
                    ) {
                        items(
                            items = apps,
                            key = { it.componentKey },
                            contentType = { "app_tile" }
                        ) { app ->
                            val isPinned = pinnedKeys.contains(app.componentKey)
                            val isPlacedOnHome = placedHomeKeys.contains(app.componentKey)
                            Box {
                                MonochromeAppTile(
                                    app = app,
                                    iconStyleMode = iconStyleMode,
                                    accentColor = accentColor,
                                    loadIcon = loadIcon,
                                    onClick = { onAppClick(app) },
                                    onLongClick = { contextMenuApp = app },
                                    iconSize = 54.dp,
                                    showLabel = true,
                                    isPinnedBadge = isPinned || isPlacedOnHome,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                DropdownMenu(
                                    expanded = contextMenuApp?.componentKey == app.componentKey,
                                    onDismissRequest = { contextMenuApp = null },
                                    modifier = Modifier.background(ObsidianSurface)
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isPlacedOnHome) {
                                                    stringResource(R.string.remove_from_home)
                                                } else {
                                                    stringResource(R.string.place_on_home)
                                                },
                                                color = FrostedWhite
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = null,
                                                tint = accentColor
                                            )
                                        },
                                        onClick = {
                                            contextMenuApp = null
                                            onTogglePlaceHome(app)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isPinned) {
                                                    stringResource(R.string.unpin_from_dock)
                                                } else {
                                                    stringResource(R.string.pin_to_dock)
                                                },
                                                color = FrostedWhite
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.PushPin,
                                                contentDescription = null,
                                                tint = accentColor
                                            )
                                        },
                                        onClick = {
                                            contextMenuApp = null
                                            onTogglePin(app)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.app_info),
                                                color = FrostedWhite
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Info,
                                                contentDescription = null,
                                                tint = SilverMist
                                            )
                                        },
                                        onClick = {
                                            contextMenuApp = null
                                            onOpenAppInfo(app)
                                        }
                                    )
                                    if (!app.isSystemApp) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(R.string.uninstall_app),
                                                    color = Color(0xFFFF8A9B)
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFFFF8A9B)
                                                )
                                            },
                                            onClick = {
                                                contextMenuApp = null
                                                onUninstallApp(app)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Alphabetical A-Z Scrubber Rail
                    if (indexLetters.size > 4 && searchQuery.isBlank()) {
                        Column(
                            modifier = Modifier
                                .padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
                                .frostedPillSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    fillColor = Color(0x2810182B),
                                    rimColor = Color(0x26FFFFFF)
                                )
                                .padding(vertical = 8.dp, horizontal = 5.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            indexLetters.forEach { letter ->
                                Text(
                                    text = letter.toString(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SilverMist,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            val targetIndex = apps.indexOfFirst { it.indexLetter == letter }
                                            if (targetIndex >= 0) {
                                                scope.launch {
                                                    gridState.animateScrollToItem(targetIndex)
                                                }
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
