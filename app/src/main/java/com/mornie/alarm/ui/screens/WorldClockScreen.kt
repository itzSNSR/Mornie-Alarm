package com.mornie.alarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mornie.alarm.core.LocalAppContainer
import com.mornie.alarm.core.TimeUtils
import com.mornie.alarm.data.UserSettings
import com.mornie.alarm.data.WorldClockCityEntity
import com.mornie.alarm.ui.components.CardShape
import com.mornie.alarm.ui.components.EmptyState
import com.mornie.alarm.ui.components.MascotKind
import com.mornie.alarm.ui.components.MascotMood
import com.mornie.alarm.ui.components.MornieCard
import com.mornie.alarm.ui.components.MornieMascot
import com.mornie.alarm.ui.components.MornieScaffold
import com.mornie.alarm.ui.components.MornieTextField
import com.mornie.alarm.ui.components.PillButton
import com.mornie.alarm.ui.components.PillStyle
import com.mornie.alarm.ui.components.ScreenTitle
import com.mornie.alarm.ui.components.SectionHeader
import com.mornie.alarm.ui.components.SmallCardShape
import com.mornie.alarm.ui.components.SoftDivider
import com.mornie.alarm.ui.components.Wordmark
import com.mornie.alarm.ui.theme.Lavender
import com.mornie.alarm.ui.theme.LocalMorniePalette
import com.mornie.alarm.ui.theme.Sunshine
import com.mornie.alarm.ui.theme.darken
import com.mornie.alarm.ui.theme.lighten
import com.mornie.alarm.ui.util.rememberIs24Hour
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@Composable
fun WorldClockScreen(onOpenSettings: () -> Unit) {
    val container = LocalAppContainer.current
    val palette = LocalMorniePalette.current
    val scope = rememberCoroutineScope()
    val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
    val is24 = rememberIs24Hour(settings)
    val cities by container.db.worldClockDao().observeAll().collectAsStateWithLifecycle(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var showManage by remember { mutableStateOf(false) }
    var showCompare by remember { mutableStateOf(false) }
    var selectedCity by remember { mutableStateOf<WorldClockCityEntity?>(null) }
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1000)
        }
    }

    if (showAdd) {
        AddCitySheet(
            existingZones = cities.map { it.zoneId }.toSet(),
            onAdd = { city ->
                scope.launch {
                    container.db.worldClockDao().insert(
                        WorldClockCityEntity(
                            zoneId = city.zoneId,
                            cityName = city.name,
                            country = city.country,
                            orderIndex = cities.size,
                        ),
                    )
                    com.mornie.alarm.widgets.MornieWidgetUpdater.updateAll(container.context)
                }
            },
            onClose = { showAdd = false },
        )
        return
    }
    if (showManage) {
        ManageCitiesScreen(
            cities = cities,
            onMove = { from, to ->
                val list = cities.toMutableList()
                if (to in list.indices) {
                    val item = list.removeAt(from)
                    list.add(to, item)
                    scope.launch { container.db.worldClockDao().reorder(list) }
                }
            },
            onRemove = { city -> scope.launch { container.db.worldClockDao().delete(city.id) } },
            onClose = { showManage = false },
        )
        return
    }
    if (showCompare) {
        CompareTimesScreen(cities = cities, now = now, is24 = is24, onClose = { showCompare = false })
        return
    }
    selectedCity?.let { city ->
        CityDetailScreen(city = city, now = now, is24 = is24, onBack = { selectedCity = null })
        return
    }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = 130.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wordmark(modifier = Modifier.weight(1f))
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.onSurfaceMuted)
                    }
                }
            }
            item {
                ScreenTitle(
                    title = "World clock",
                    subtitle = "${TimeUtils.formatDate(java.time.LocalDate.now())} · Local time",
                )
            }
            item {
                LocalTimeCard(now = now, is24 = is24)
            }
            item {
                SectionHeader(
                    title = "Saved cities",
                    actionLabel = if (cities.isNotEmpty()) "Manage" else null,
                    onAction = { showManage = true },
                )
            }
            if (cities.isEmpty()) {
                item {
                    EmptyState(
                        title = "No saved cities",
                        body = "Add any city to see its local time at a glance. Everything works offline.",
                        mood = MascotMood.CALM,
                        actionLabel = "Add your first city",
                        onAction = { showAdd = true },
                    )
                }
            } else {
                itemsIndexed(cities, key = { _, city -> city.id }) { index, city ->
                    CityCard(city = city, now = now, is24 = is24, index = index, onClick = { selectedCity = city })
                }
                item {
                    PillButton(
                        text = "Compare time zones",
                        style = PillStyle.Ghost,
                        onClick = { showCompare = true },
                    )
                }
                item {
                    PillButton(text = "Add city", leading = Icons.Rounded.Add, onClick = { showAdd = true })
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun LocalTimeCard(now: Long, is24: Boolean) {
    val palette = LocalMorniePalette.current
    val zone = ZoneId.systemDefault()
    val zoned = Instant.ofEpochMilli(now).atZone(zone)
    MornieCard(contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Local", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        TimeUtils.formatTime(zoned.hour, zoned.minute, is24),
                        style = MaterialTheme.typography.displaySmall,
                        color = palette.onSurface,
                    )
                    Text(
                        "  ${TimeUtils.zoneAbbreviation(zone, now)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onSurfaceMuted,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                Text(
                    TimeUtils.formatDate(zoned.toLocalDate()),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(palette.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (is24) "24h" else "12h", style = MaterialTheme.typography.labelSmall, color = palette.onSurfaceMuted)
            }
        }
    }
}

@Composable
private fun CityCard(city: WorldClockCityEntity, now: Long, is24: Boolean, index: Int, onClick: () -> Unit) {
    val palette = LocalMorniePalette.current
    val zone = runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault())
    val zoned = Instant.ofEpochMilli(now).atZone(zone)
    val isNight = zoned.hour < 6 || zoned.hour >= 19
    val base = if (isNight) Lavender else Sunshine
    val relativeDay = when {
        zoned.toLocalDate() == java.time.LocalDate.now() -> "Today"
        zoned.toLocalDate().isAfter(java.time.LocalDate.now()) -> "Tomorrow"
        else -> "Yesterday"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(
                Brush.linearGradient(
                    listOf(base.lighten(0.22f), base, base.darken(0.12f)),
                ),
            )
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(city.cityName, style = MaterialTheme.typography.titleMedium, color = Color(0xFF4A3928))
                Text(
                    city.country.ifBlank { "World clock" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6B5233),
                )
            }
            MornieMascot(
                kind = if (isNight) MascotKind.MOON else MascotKind.SUN,
                mood = MascotMood.HAPPY,
                modifier = Modifier.size(52.dp),
            )
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                TimeUtils.formatTime(zoned.hour, zoned.minute, is24),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold),
                color = Color(0xFF3F3021),
            )
        }
        Text(
            "$relativeDay · ${TimeUtils.zoneOffsetLabel(zone, ZoneId.systemDefault(), now)}",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF5B4632),
        )
    }
}

@Composable
private fun AddCitySheet(
    existingZones: Set<String>,
    onAdd: (CityEntry) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    var query by remember { mutableStateOf("") }
    val results = remember(query) { CityDatabase.search(query).filter { it.zoneId !in existingZones } }
    val popular = remember { CityDatabase.popular.filter { it.zoneId !in existingZones } }

    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ScreenTitle(title = "Add a city", subtitle = "Find a city or time zone", onBack = onClose) }
            item {
                MornieTextField(
                    label = "Search",
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "City, country or zone",
                )
            }
            if (query.isNotBlank() && results.isEmpty()) {
                item {
                    EmptyState(
                        title = "No matching cities",
                        body = "Try a different spelling or search by country.",
                        mood = MascotMood.THINKING,
                    )
                }
            }
            if (results.isNotEmpty()) {
                item {
                    Text(
                        "SEARCH RESULTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted,
                    )
                }
                items(results, key = { it.zoneId + it.name }) { city ->
                    CityResultRow(city) { onAdd(city) }
                }
            }
            if (query.isBlank() || results.isEmpty()) {
                item {
                    Text("POPULAR CITIES", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                }
                items(popular, key = { it.zoneId + it.name }) { city ->
                    CityResultRow(city) { onAdd(city) }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
            item { PillButton(text = "Done", onClick = onClose) }
        }
    }
}

@Composable
private fun CityResultRow(city: CityEntry, onAdd: () -> Unit) {
    val palette = LocalMorniePalette.current
    val now = System.currentTimeMillis()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmallCardShape)
            .background(palette.surface)
            .clickable(onClick = onAdd)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(city.name, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
            Text(
                "${city.country} · ${TimeUtils.zoneAbbreviation(ZoneId.of(city.zoneId), now)}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurfaceMuted,
            )
        }
        Text("Add", style = MaterialTheme.typography.labelLarge, color = palette.onSurfaceMuted)
    }
}

@Composable
private fun ManageCitiesScreen(
    cities: List<WorldClockCityEntity>,
    onMove: (Int, Int) -> Unit,
    onRemove: (WorldClockCityEntity) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { ScreenTitle(title = "Manage cities", subtitle = "Reorder or remove saved cities.", onBack = onClose) }
            itemsIndexed(cities, key = { _, city -> city.id }) { index, city ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmallCardShape)
                        .background(palette.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "%02d".format(index + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceFaint,
                        modifier = Modifier.width(28.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(city.cityName, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                        Text(
                            "${city.country} · ${TimeUtils.zoneAbbreviation(ZoneId.of(city.zoneId))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    IconButton(onClick = { if (index > 0) onMove(index, index - 1) }) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { if (index < cities.size - 1) onMove(index, index + 1) }) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = palette.onSurfaceMuted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onRemove(city) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = palette.onSurfaceFaint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            item {
                Text(
                    "Your list, your order. Removing a city does not affect your alarms.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CompareTimesScreen(
    cities: List<WorldClockCityEntity>,
    now: Long,
    is24: Boolean,
    onClose: () -> Unit,
) {
    val palette = LocalMorniePalette.current
    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ScreenTitle(title = "Compare times", subtitle = "Plan across different time zones.", onBack = onClose) }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    Text("Local · base time", style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceMuted)
                    val local = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
                    Text(
                        TimeUtils.formatTime(local.hour, local.minute, is24),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.onSurface,
                    )
                    Text(
                        TimeUtils.formatShortDate(local.toLocalDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item { SectionHeader(title = "Same moment, different clocks") }
            items(cities, key = { it.id }) { city ->
                val zone = runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault())
                val zoned = Instant.ofEpochMilli(now).atZone(zone)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SmallCardShape)
                        .background(palette.surface)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(city.cityName, style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                        Text(
                            "${TimeUtils.formatTime(zoned.hour, zoned.minute, is24)} · ${TimeUtils.formatShortDate(zoned.toLocalDate())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onSurfaceMuted,
                        )
                    }
                    Text(
                        TimeUtils.zoneOffsetLabel(zone, ZoneId.systemDefault(), now),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                Text(
                    "Dates and offsets adapt to the selected date, including daylight-saving rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun CityDetailScreen(city: WorldClockCityEntity, now: Long, is24: Boolean, onBack: () -> Unit) {
    val palette = LocalMorniePalette.current
    val zone = runCatching { ZoneId.of(city.zoneId) }.getOrDefault(ZoneId.systemDefault())
    val zoned = Instant.ofEpochMilli(now).atZone(zone)
    MornieScaffold { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding() + 8.dp,
                bottom = 132.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenTitle(
                    title = city.cityName,
                    subtitle = city.country.ifBlank { "World clock" },
                    onBack = onBack,
                )
            }
            item {
                MornieCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        TimeUtils.formatTime(zoned.hour, zoned.minute, is24),
                        style = MaterialTheme.typography.displayMedium,
                        color = palette.onSurface,
                    )
                    Text(
                        TimeUtils.formatDate(zoned.toLocalDate()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onSurfaceMuted,
                    )
                }
            }
            item {
                MornieCard(contentPadding = PaddingValues(16.dp)) {
                    DetailRow("Time zone", city.zoneId)
                    SoftDivider()
                    DetailRow("UTC offset", TimeUtils.zoneAbbreviation(zone, now))
                    SoftDivider()
                    DetailRow("Day phase", if (zoned.hour < 6 || zoned.hour >= 19) "Night" else "Day")
                    SoftDivider()
                    DetailRow("Time difference", TimeUtils.zoneOffsetLabel(zone, ZoneId.systemDefault(), now))
                }
            }
            item {
                Text(
                    "Uses your device clock and the IANA time-zone database. No network request is made.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    val palette = LocalMorniePalette.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceMuted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
    }
}

data class CityEntry(val name: String, val country: String, val zoneId: String)

/**
 * Offline city list. Zone identifiers are IANA names resolved through java.time, so
 * daylight-saving transitions are always correct; no offset is hardcoded.
 */
object CityDatabase {
    val all = listOf(
        CityEntry("New Delhi", "India", "Asia/Kolkata"),
        CityEntry("Mumbai", "India", "Asia/Kolkata"),
        CityEntry("Kochi", "India", "Asia/Kolkata"),
        CityEntry("Chennai", "India", "Asia/Kolkata"),
        CityEntry("London", "United Kingdom", "Europe/London"),
        CityEntry("Dublin", "Ireland", "Europe/Dublin"),
        CityEntry("New York", "United States", "America/New_York"),
        CityEntry("Los Angeles", "United States", "America/Los_Angeles"),
        CityEntry("Chicago", "United States", "America/Chicago"),
        CityEntry("Toronto", "Canada", "America/Toronto"),
        CityEntry("Vancouver", "Canada", "America/Vancouver"),
        CityEntry("Mexico City", "Mexico", "America/Mexico_City"),
        CityEntry("São Paulo", "Brazil", "America/Sao_Paulo"),
        CityEntry("Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires"),
        CityEntry("Paris", "France", "Europe/Paris"),
        CityEntry("Berlin", "Germany", "Europe/Berlin"),
        CityEntry("Madrid", "Spain", "Europe/Madrid"),
        CityEntry("Rome", "Italy", "Europe/Rome"),
        CityEntry("Amsterdam", "Netherlands", "Europe/Amsterdam"),
        CityEntry("Zurich", "Switzerland", "Europe/Zurich"),
        CityEntry("Istanbul", "Türkiye", "Europe/Istanbul"),
        CityEntry("Moscow", "Russia", "Europe/Moscow"),
        CityEntry("Dubai", "United Arab Emirates", "Asia/Dubai"),
        CityEntry("Doha", "Qatar", "Asia/Qatar"),
        CityEntry("Riyadh", "Saudi Arabia", "Asia/Riyadh"),
        CityEntry("Karachi", "Pakistan", "Asia/Karachi"),
        CityEntry("Dhaka", "Bangladesh", "Asia/Dhaka"),
        CityEntry("Colombo", "Sri Lanka", "Asia/Colombo"),
        CityEntry("Kathmandu", "Nepal", "Asia/Kathmandu"),
        CityEntry("Singapore", "Singapore", "Asia/Singapore"),
        CityEntry("Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
        CityEntry("Jakarta", "Indonesia", "Asia/Jakarta"),
        CityEntry("Bangkok", "Thailand", "Asia/Bangkok"),
        CityEntry("Hong Kong", "Hong Kong", "Asia/Hong_Kong"),
        CityEntry("Shanghai", "China", "Asia/Shanghai"),
        CityEntry("Tokyo", "Japan", "Asia/Tokyo"),
        CityEntry("Seoul", "South Korea", "Asia/Seoul"),
        CityEntry("Sydney", "Australia", "Australia/Sydney"),
        CityEntry("Melbourne", "Australia", "Australia/Melbourne"),
        CityEntry("Perth", "Australia", "Australia/Perth"),
        CityEntry("Auckland", "New Zealand", "Pacific/Auckland"),
        CityEntry("Honolulu", "United States", "Pacific/Honolulu"),
        CityEntry("Johannesburg", "South Africa", "Africa/Johannesburg"),
        CityEntry("Cairo", "Egypt", "Africa/Cairo"),
        CityEntry("Nairobi", "Kenya", "Africa/Nairobi"),
        CityEntry("Lagos", "Nigeria", "Africa/Lagos"),
        CityEntry("Casablanca", "Morocco", "Africa/Casablanca"),
    )

    val popular = listOf(
        "Asia/Dubai", "Asia/Kolkata", "Asia/Singapore", "Australia/Sydney", "Europe/London",
        "America/New_York", "Europe/Paris", "Asia/Tokyo", "America/Los_Angeles",
    ).mapNotNull { zone -> all.firstOrNull { it.zoneId == zone } }

    fun search(query: String): List<CityEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return all.filter { city ->
            city.name.lowercase().contains(q) ||
                city.country.lowercase().contains(q) ||
                city.zoneId.lowercase().contains(q) ||
                city.zoneId.substringAfterLast('/').replace('_', ' ').lowercase().contains(q)
        }.sortedBy { it.name }
    }
}
