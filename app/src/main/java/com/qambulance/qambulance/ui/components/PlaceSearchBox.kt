package com.qambulance.qambulance.ui.components

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.qambulance.qambulance.AppStrings
import com.qambulance.qambulance.data.model.LocationCoordinates
import com.qambulance.qambulance.maps.PlaceSearchRepository
import com.qambulance.qambulance.maps.PlaceSearchResult
import com.qambulance.qambulance.ui.theme.AppTheme
import kotlinx.coroutines.delay

@Composable
fun PlaceSearchBox(
    locationBias: LocationCoordinates?,
    historyEnabled: Boolean,
    dataSaver: Boolean,
    isMapExpanded: Boolean,
    onClearHistory: Int,
    onSelect: (PlaceSearchResult) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = AppTheme.colors
    val repository = remember { PlaceSearchRepository() }
    val preferences = remember { context.getSharedPreferences("map_search", Context.MODE_PRIVATE) }
    val history =
        remember(historyEnabled) {
            mutableStateListOf<String>().apply {
                if (historyEnabled) {
                    addAll(
                        preferences
                            .getString("history", "")
                            .orEmpty()
                            .split('\n')
                            .filter(String::isNotBlank)
                            .take(10),
                    )
                }
            }
        }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var submittedQuery by remember { mutableStateOf("") }
    LaunchedEffect(onClearHistory) {
        if (onClearHistory > 0) {
            history.clear()
            expanded = false
            showHistory = false
            preferences.edit {
                remove("history")
            }
        }
    }
    LaunchedEffect(isMapExpanded) {
        if (isMapExpanded) {
            expanded = false
            showHistory = false
        }
    }
    LaunchedEffect(query, locationBias, dataSaver, submittedQuery) {
        val text = query.trim()
        if (text.length < 2) {
            results = emptyList()
            isLoading = false
            error = null
            return@LaunchedEffect
        }
        if (dataSaver && submittedQuery != text) {
            results = emptyList()
            isLoading = false
            return@LaunchedEffect
        }
        delay(450)
        isLoading = true
        error = null
        repository.search(text, locationBias?.latitude, locationBias?.longitude).fold(
            onSuccess = { results = it },
            onFailure = {
                results = emptyList()
                error = AppStrings.placeSearchUnavailable
            },
        )
        isLoading = false
    }
    Column(modifier = modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                expanded = it.isNotBlank()
                showHistory = false
            },
            modifier = Modifier.fillMaxWidth().testTag("place_search_input"),
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = AppStrings.searchPlaces) },
            trailingIcon = {
                when {
                    dataSaver && query.trim().length >= 2 ->
                        IconButton(onClick = {
                            submittedQuery = query.trim()
                            expanded = true
                        }) {
                            Icon(Icons.Default.Search, contentDescription = AppStrings.searchPlaces)
                        }
                    query.isNotEmpty() ->
                        IconButton(onClick = {
                            query = ""
                            expanded = false
                            showHistory = false
                        }) {
                            Icon(Icons.Default.Close, contentDescription = AppStrings.clearSearch)
                        }
                    historyEnabled && history.isNotEmpty() ->
                        IconButton(onClick = {
                            expanded = true
                            showHistory = true
                        }) {
                            Icon(Icons.Default.History, contentDescription = AppStrings.showRecentSearches)
                        }
                }
            },
            placeholder = { Text(AppStrings.searchPlaceholder) },
        )
        if (expanded && (query.isNotBlank() || showHistory)) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("place_search_dropdown"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colors.cardBackground),
                elevation = CardDefaults.cardElevation(8.dp),
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(
                            onClick = {
                                expanded = false
                                showHistory = false
                            },
                            modifier = Modifier.testTag("place_search_close"),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = AppStrings.close)
                        }
                    }
                    when {
                        isLoading ->
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(Modifier.padding(2.dp), strokeWidth = 2.dp)
                                Text(AppStrings.searchingPlaces)
                            }
                        error != null -> Text(error!!, Modifier.padding(14.dp), color = colors.textSecondary)
                        query.isNotBlank() && results.isEmpty() ->
                            Text(
                                AppStrings.noPlacesFound,
                                Modifier.padding(14.dp),
                                color = colors.textSecondary,
                            )
                        query.isNotBlank() ->
                            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                                items(results) { result ->
                                    val distance =
                                        locationBias?.let {
                                            val meters = haversineMeters(it.latitude, it.longitude, result.latitude, result.longitude)
                                            if (meters < 1000) {
                                                AppStrings.metersAway.format(meters.toInt())
                                            } else {
                                                AppStrings.kilometersAway.format(meters / 1000.0)
                                            }
                                        }
                                    SearchResultRow(
                                        result.name,
                                        listOfNotNull(result.secondaryText.takeIf(String::isNotBlank), distance).joinToString(" · "),
                                        result.category,
                                    ) {
                                        if (historyEnabled) {
                                            history.remove(result.name)
                                            history.add(0, result.name)
                                            while (history.size > 10) history.removeAt(history.lastIndex)
                                            preferences.edit {
                                                putString("history", history.joinToString("\n"))
                                            }
                                        }
                                        onSelect(result)
                                        query = result.name
                                        expanded = false
                                    }
                                }
                            }
                        showHistory ->
                            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                                items(history.toList()) { item ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        SearchResultRow(item, AppStrings.recentSearch, null) {
                                            query = item
                                            showHistory = false
                                        }
                                        IconButton(onClick = {
                                            history.remove(item)
                                            preferences.edit {
                                                putString("history", history.joinToString("\n"))
                                            }
                                        }) { Icon(Icons.Default.Delete, contentDescription = AppStrings.removeSearch.format(item)) }
                                    }
                                }
                            }
                    }
                    Text(
                        AppStrings.searchAttribution,
                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = colors.textSecondary,
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

private fun haversineMeters(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double,
): Double {
    val earth = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a =
        kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2).let { it * it }
    return earth * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
}

@Composable
private fun SearchResultRow(
    name: String,
    secondary: String,
    category: String?,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(name, fontWeight = FontWeight.SemiBold)
        val sub = listOfNotNull(secondary.takeIf(String::isNotBlank), category).joinToString(" · ")
        if (sub.isNotBlank()) {
            Text(
                sub,
                color = AppTheme.colors.textSecondary,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            )
        }
    }
}
