package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.CreatorProfile
import com.example.model.IndianCities
import com.example.ui.components.CreatorAvatar
import com.example.ui.strings.AppStrings
import com.example.ui.viewmodel.CreatorWithDistance
import com.example.ui.viewmodel.UserCoordinates
import org.json.JSONArray
import org.json.JSONObject

private class CreatorMapJsBridge(
    private val onCreatorSelected: (String) -> Unit
) {
    @JavascriptInterface
    fun selectCreator(creatorId: String) {
        onCreatorSelected(creatorId)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapScreen(
    creators: List<CreatorWithDistance>,
    focusedCreatorId: String?,
    selectedMapCity: String?,
    userLocation: UserCoordinates?,
    darkMode: Boolean,
    strings: AppStrings,
    onSelectCity: (String?) -> Unit,
    onClearFocusedCreator: () -> Unit,
    onVisitChannel: (CreatorProfile) -> Unit,
    onCollaborate: (CreatorProfile) -> Unit
) {
    var selectedCreator by remember { mutableStateOf<CreatorWithDistance?>(null) }
    var isMapReady by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(focusedCreatorId, creators) {
        if (focusedCreatorId != null) {
            selectedCreator = creators.firstOrNull {
                it.creator.id == focusedCreatorId || it.creator.userId == focusedCreatorId
            }
        }
    }

    val markersJson = remember(creators) {
        JSONArray().apply {
            creators.forEach { item ->
                val c = item.creator
                put(
                    JSONObject().apply {
                        put("id", c.id.ifBlank { c.userId })
                        put("name", c.name)
                        put("category", c.category)
                        put("city", c.city)
                        put("areaName", c.areaName)
                        put("lat", c.latitude)
                        put("lng", c.longitude)
                        put("followers", c.formattedFollowers(strings.isHindi))
                    }
                )
            }
        }.toString()
    }

    val mapCenter = remember(selectedCreator, selectedMapCity, userLocation) {
        when {
            selectedCreator != null -> Triple(
                selectedCreator!!.creator.latitude,
                selectedCreator!!.creator.longitude,
                13
            )
            selectedMapCity != null -> {
                val cityObj = IndianCities.presets.firstOrNull {
                    it.city.equals(selectedMapCity, ignoreCase = true)
                }
                if (cityObj != null) Triple(cityObj.latitude, cityObj.longitude, 12)
                else Triple(23.5, 78.9, 5)
            }
            userLocation != null -> Triple(userLocation.latitude, userLocation.longitude, 11)
            else -> Triple(23.5, 78.9, 5)
        }
    }

    LaunchedEffect(markersJson, isMapReady, darkMode) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isMapReady) {
            val safeJson = JSONObject.quote(markersJson)
            wv.evaluateJavascript("window.updateCreators($safeJson, $darkMode);", null)
        }
    }

    LaunchedEffect(mapCenter, isMapReady) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (isMapReady) {
            wv.evaluateJavascript(
                "window.focusLocation(${mapCenter.first}, ${mapCenter.second}, ${mapCenter.third});",
                null
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isMapReady = true
                            val safeJson = JSONObject.quote(markersJson)
                            view?.evaluateJavascript("window.updateCreators($safeJson, $darkMode);", null)
                            view?.evaluateJavascript(
                                "window.focusLocation(${mapCenter.first}, ${mapCenter.second}, ${mapCenter.third});",
                                null
                            )
                        }
                    }
                    addJavascriptInterface(
                        CreatorMapJsBridge { id ->
                            post {
                                selectedCreator = creators.firstOrNull {
                                    it.creator.id == id || it.creator.userId == id
                                }
                            }
                        },
                        "CreatorMapBridge"
                    )
                    loadDataWithBaseURL(
                        "https://creatorkhoj.local/",
                        buildLeafletHtml(darkMode),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("leaflet_map_webview")
        )

        // Top City Quick-Jump Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            if (!isMapReady) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedMapCity == null,
                        onClick = {
                            onSelectCity(null)
                            selectedCreator = null
                            onClearFocusedCreator()
                        },
                        label = { Text(if (strings.isHindi) "पूरा भारत" else "All India") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
                items(listOf("Katni", "Jabalpur", "Bhopal", "Indore", "Delhi")) { city ->
                    FilterChip(
                        selected = selectedMapCity == city,
                        onClick = {
                            onSelectCity(city)
                            selectedCreator = null
                            onClearFocusedCreator()
                        },
                        label = { Text(city) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            if (selectedCreator == null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shadowElevation = 2.dp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.mapHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Bottom Selected Creator Mini-Card
        AnimatedVisibility(
            visible = selectedCreator != null,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        ) {
            selectedCreator?.let { item ->
                val creator = item.creator
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_creator_mini_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CreatorAvatar(
                                name = creator.name,
                                photoData = creator.photoData,
                                size = 48.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = creator.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${creator.areaName}, ${creator.city} • ${creator.formattedFollowers(strings.isHindi)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedCreator = null
                                    onClearFocusedCreator()
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close mini card")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = creator.bio,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onVisitChannel(creator) },
                                enabled = creator.primaryChannelUrl() != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.visitChannel, maxLines = 1)
                            }
                            Button(
                                onClick = { onCollaborate(creator) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Rounded.Handshake, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.collaborate, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildLeafletHtml(initialDark: Boolean): String = """
<!DOCTYPE html>
<html>
<head>
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
  <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
  <style>
    html, body, #map {
      height: 100%;
      width: 100%;
      margin: 0;
      padding: 0;
      background: ${if (initialDark) "#0E1022" else "#FAF7F4"};
      font-family: sans-serif;
    }
    .dark-tiles {
      filter: invert(100%) hue-rotate(180deg) brightness(95%) contrast(90%);
    }
    .ck-pin {
      display: flex;
      align-items: center;
      justify-content: center;
      width: 36px;
      height: 36px;
      border-radius: 50% 50% 50% 0;
      transform: rotate(-45deg);
      border: 2.5px solid #FFFFFF;
      box-shadow: 0 3px 10px rgba(0,0,0,0.35);
    }
    .ck-pin span {
      transform: rotate(45deg);
      color: #FFFFFF;
      font-weight: 700;
      font-size: 13px;
    }
  </style>
</head>
<body>
  <div id="map"></div>
  <script>
    var map = L.map('map', { zoomControl: false }).setView([23.5, 78.9], 5);
    var tileLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap'
    }).addTo(map);

    var markerGroup = L.layerGroup().addTo(map);

    function colorForCategory(cat) {
      if (cat === 'YouTuber') return '#E62117';
      if (cat === 'Instagrammer') return '#D62976';
      if (cat === 'Vlogger') return '#FF5A36';
      if (cat === 'Gamer') return '#5A67D8';
      if (cat === 'Tech') return '#0E8A78';
      return '#E89B1C';
    }

    window.updateCreators = function(jsonStr, isDark) {
      var tiles = document.querySelector('.leaflet-tile-pane');
      if (tiles) {
        if (isDark) tiles.classList.add('dark-tiles');
        else tiles.classList.remove('dark-tiles');
      }
      markerGroup.clearLayers();
      var list = [];
      try { list = JSON.parse(jsonStr); } catch (e) { return; }
      list.forEach(function(item) {
        var initial = (item.name || 'C').trim().charAt(0).toUpperCase();
        var color = colorForCategory(item.category);
        var icon = L.divIcon({
          className: '',
          html: '<div class="ck-pin" style="background:' + color + '"><span>' + initial + '</span></div>',
          iconSize: [36, 36],
          iconAnchor: [18, 36]
        });
        var marker = L.marker([item.lat, item.lng], { icon: icon });
        marker.on('click', function() {
          map.flyTo([item.lat, item.lng], Math.max(map.getZoom(), 12), { duration: 0.45 });
          if (window.CreatorMapBridge) {
            window.CreatorMapBridge.selectCreator(item.id);
          }
        });
        markerGroup.addLayer(marker);
      });
    };

    window.focusLocation = function(lat, lng, zoom) {
      map.flyTo([lat, lng], zoom, { duration: 0.55 });
    };
  </script>
</body>
</html>
""".trimIndent()
