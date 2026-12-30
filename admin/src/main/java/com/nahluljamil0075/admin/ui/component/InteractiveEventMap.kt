package com.nahluljamil0075.admin.ui.component

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.net.Uri
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.Locale

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun InteractiveEventMap(
    mapsUrl: String,
    location: String,
    onOpenExternalMaps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var coordinates by remember(mapsUrl, location) { mutableStateOf<Pair<Double, Double>?>(null) }
    var isResolving by remember(mapsUrl, location) { mutableStateOf(true) }

    LaunchedEffect(mapsUrl, location) {
        isResolving = true
        coordinates = withContext(Dispatchers.IO) {
            resolveMapCoordinates(
                context = context,
                linkMaps = mapsUrl,
                fallbackLocation = location
            )
        }
        isResolving = false
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val currentCoords = coordinates
        if (isResolving) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
            }
        } else if (currentCoords != null) {
            val mapKey = "${currentCoords.first},${currentCoords.second},$location"
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        setOnTouchListener { view, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(true)
                                }
                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    view.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                            false
                        }
                        tag = mapKey
                        loadLeafletMapHtml(this, currentCoords.first, currentCoords.second, location)
                    }
                },
                update = { webView ->
                    if (webView.tag != mapKey) {
                        webView.tag = mapKey
                        loadLeafletMapHtml(webView, currentCoords.first, currentCoords.second, location)
                    }
                }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Titik lokasi belum ditemukan. Ketuk Buka Maps untuk melihat lokasi.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Surface(
            onClick = onOpenExternalMaps,
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Buka Maps",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun loadLeafletMapHtml(
    webView: WebView,
    lat: Double,
    lng: Double,
    locationLabel: String
) {
    val safeLabel = locationLabel
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", " ")
    val popupScript = if (safeLabel.isNotBlank()) {
        ".bindPopup('<b>$safeLabel</b>')"
    } else {
        ""
    }
    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
            <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
            <style>
                * { box-sizing: border-box; }
                html, body, #map { margin: 0; padding: 0; width: 100vw; height: 100vh; overflow: hidden; background: #F1F5F9; }
                .leaflet-control-attribution { font-size: 9px; background: rgba(255,255,255,0.75) !important; }
                .pin-icon { background: transparent; border: none; }
            </style>
        </head>
        <body>
            <div id="map"></div>
            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
            <script>
                var map = L.map('map', {
                    zoomControl: true,
                    attributionControl: true
                }).setView([$lat, $lng], 17);
                map.attributionControl.setPrefix(false);
                map.attributionControl.setPosition('bottomleft');
                L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
                    maxZoom: 19,
                    attribution: '&copy; OpenStreetMap'
                }).addTo(map);

                L.circle([$lat, $lng], {
                    color: '#1E3A8A',
                    fillColor: '#3B82F6',
                    fillOpacity: 0.18,
                    weight: 1.5,
                    radius: 28
                }).addTo(map);

                var pinIcon = L.divIcon({
                    className: 'pin-icon',
                    html: '<svg xmlns="http://www.w3.org/2000/svg" width="36" height="44" viewBox="0 0 36 44"><path d="M18 0C8.06 0 0 8.06 0 18c0 12.6 18 26 18 26s18-13.4 18-26C36 8.06 27.94 0 18 0z" fill="#DC2626" stroke="#FFFFFF" stroke-width="2.5"/><circle cx="18" cy="17" r="6" fill="#FFFFFF"/></svg>',
                    iconSize: [36, 44],
                    iconAnchor: [18, 44],
                    popupAnchor: [0, -40]
                });

                L.marker([$lat, $lng], { icon: pinIcon }).addTo(map)$popupScript;
            </script>
        </body>
        </html>
    """.trimIndent()
    webView.loadDataWithBaseURL(
        "https://eventra.app/",
        html,
        "text/html",
        "UTF-8",
        null
    )
}

private fun resolveMapCoordinates(
    context: Context,
    linkMaps: String,
    fallbackLocation: String
): Pair<Double, Double>? {
    val trimmedLink = linkMaps.trim()
    val expandedUrlsAndBody = if (trimmedLink.isNotBlank()) {
        expandMapUrlChain(trimmedLink)
    } else {
        emptyList<String>() to ""
    }

    val allUrls = expandedUrlsAndBody.first
    val bodyPreview = expandedUrlsAndBody.second

    for (rawUrl in allUrls) {
        val decoded = safeUriDecode(rawUrl)
        val directCoords = extractCoordinates(rawUrl) ?: extractCoordinates(decoded)
        if (directCoords != null) {
            val lat = directCoords.first.toDoubleOrNull()
            val lng = directCoords.second.toDoubleOrNull()
            if (lat != null && lng != null) return lat to lng
        }
    }

    if (bodyPreview.isNotBlank()) {
        val bodyCoords = extractCoordinates(bodyPreview)
        if (bodyCoords != null) {
            val lat = bodyCoords.first.toDoubleOrNull()
            val lng = bodyCoords.second.toDoubleOrNull()
            if (lat != null && lng != null) return lat to lng
        }
    }

    val candidates = buildList {
        for (rawUrl in allUrls) {
            val queryFromUrl = extractQueryFromMapUrl(safeUriDecode(rawUrl)).trim()
            if (queryFromUrl.isNotBlank()) add(queryFromUrl)
        }
        val trimmedLoc = fallbackLocation.trim()
        if (trimmedLoc.isNotBlank()) {
            add(trimmedLoc)
            if (trimmedLoc.contains(",")) {
                val afterComma = trimmedLoc.substringAfter(",").trim()
                if (afterComma.isNotBlank()) add(afterComma)
                val beforeComma = trimmedLoc.substringBefore(",").trim()
                if (beforeComma.isNotBlank()) add(beforeComma)
            }
            val words = trimmedLoc.split(Regex("""\s+""")).filter { it.isNotBlank() }
            if (words.size > 2) {
                add(words.takeLast(2).joinToString(" "))
            }
        }
    }.distinct()

    for (candidate in candidates) {
        val androidCoords = geocodeWithAndroid(context, candidate)
        if (androidCoords != null) return androidCoords

        val osmCoords = geocodeLocationName(candidate)
        if (osmCoords != null) return osmCoords
    }
    return null
}

@Suppress("DEPRECATION")
private fun geocodeWithAndroid(context: Context, query: String): Pair<Double, Double>? {
    if (!Geocoder.isPresent()) return null
    return try {
        val geocoder = Geocoder(context, Locale("id", "ID"))
        val results = geocoder.getFromLocationName(query, 1)
        val first = results?.firstOrNull()
        if (first != null) first.latitude to first.longitude else null
    } catch (_: Exception) {
        null
    }
}

private fun safeUriDecode(value: String): String {
    return try {
        Uri.decode(value)
    } catch (_: Exception) {
        value
    }
}

private fun geocodeLocationName(query: String): Pair<Double, Double>? {
    return try {
        val client = OkHttpClient()
        val request = Request.Builder()
            .url("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=${Uri.encode(query)}")
            .header("User-Agent", "EventraApp/1.0")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            val array = JSONArray(body)
            if (array.length() > 0) {
                val obj = array.getJSONObject(0)
                val lat = obj.optString("lat").toDoubleOrNull()
                val lon = obj.optString("lon").toDoubleOrNull()
                if (lat != null && lon != null) lat to lon else null
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun expandMapUrlChain(rawUrl: String): Pair<List<String>, String> {
    val formatted = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
        rawUrl
    } else {
        "https://$rawUrl"
    }

    val collected = mutableListOf(formatted)
    if (
        !formatted.contains("maps.app.goo.gl", ignoreCase = true) &&
        !formatted.contains("goo.gl/maps", ignoreCase = true) &&
        !formatted.contains("g.co/", ignoreCase = true)
    ) {
        return collected to ""
    }

    return try {
        val client = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
        var current = formatted
        var lastBody = ""
        repeat(6) {
            val request = Request.Builder()
                .url(current)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36")
                .build()
            client.newCall(request).execute().use { response ->
                val locationHeader = response.header("Location").orEmpty()
                if (locationHeader.isNotBlank()) {
                    val resolvedNext = response.request.url.resolve(locationHeader)?.toString() ?: locationHeader
                    collected.add(resolvedNext)
                    current = resolvedNext
                } else {
                    lastBody = response.body?.string().orEmpty().take(64_000)
                    return collected to lastBody
                }
            }
        }
        collected to lastBody
    } catch (_: Exception) {
        collected to ""
    }
}

private fun extractCoordinates(url: String): Pair<String, String>? {
    if (url.isBlank()) return null
    val patterns = listOf(
        Regex("""!3d(-?\d+\.\d+)!4d(-?\d+\.\d+)"""),
        Regex("""[?&](?:q|query|ll|destination|center)=(-?\d+\.\d+)(?:,|%2C)(-?\d+\.\d+)"""),
        Regex("""@(-?\d+\.\d+),(-?\d+\.\d+)""")
    )
    for (pattern in patterns) {
        val match = pattern.find(url)
        if (match != null) {
            return match.groupValues[1] to match.groupValues[2]
        }
    }
    return null
}

private fun extractQueryFromMapUrl(url: String): String {
    if (url.isBlank()) return ""
    return try {
        val uri = Uri.parse(url)
        val paramQuery = uri.getQueryParameter("q")
            ?: uri.getQueryParameter("query")
            ?: ""
        if (paramQuery.isNotBlank()) return paramQuery

        val placeMatch = Regex("""/maps/place/([^/]+)""").find(url)
        if (placeMatch != null) {
            Uri.decode(placeMatch.groupValues[1]).replace("+", " ")
        } else {
            ""
        }
    } catch (_: Exception) {
        ""
    }
}
