package com.reau.app.hemi

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reau.app.ui.components.cardEdge
import com.reau.app.ui.components.cardFill
import com.reau.app.BuildConfig
import com.reau.app.R
import com.reau.app.dash.DashReadings
import com.reau.app.dash.DashReport
import com.reau.app.settings.Credits
import com.reau.app.ui.components.CardAction
import com.reau.app.ui.components.EmberFill
import com.reau.app.ui.components.GoldButton
import com.reau.app.ui.components.GroupLabel
import com.reau.app.ui.components.MsIcon
import com.reau.app.ui.components.ShortcutTile
import com.reau.app.ui.components.hairline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Hemi's own part of the main screen: what the dial says, the garage under it, the bar shared with the garage, and who made it.

/** Opens the garage (its own process) at one of its pages. */
fun openGarage(context: Context, page: String) {
    val intent = Intent().setClassName(context.packageName, "com.himalayan450.garage.GarageActivity").putExtra("hash", page)
        .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    context.startActivity(intent)
}

/** How old a range the dash gave may be and still stand on the dial as the bike's own. */
private const val RANGE_FRESH_MS = 24 * 60 * 60_000L

/** What the dial says: the range the bike gave, else the garage's guess, else the bike's name. */
@Composable
fun dialFace(): DialFace {
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        HemiLink.refreshGarage(context)
        onPauseOrDispose { }
    }
    val garage by HemiLink.garage.collectAsStateWithLifecycle()
    val readings by DashReadings.all.collectAsStateWithLifecycle()
    val low = DashReport.lowFuel(readings["0C05"]?.hex) == true
    val reading = readings["0C07"]?.takeIf { System.currentTimeMillis() - it.atMs < RANGE_FRESH_MS }
    val bike = DashReport.rangeKm(reading?.hex)
    val km = bike ?: garage.estimatedRangeKm ?: return DialFace("HEMI", stringResource(R.string.hemi_dial_ready))
    val small = when {
        bike != null && low -> R.string.hemi_dial_low
        bike != null -> R.string.hemi_dial_range
        else -> R.string.hemi_dial_range_est
    }
    return DialFace(km.toString(), stringResource(small), garage.fullRangeKm?.let { (km.toFloat() / it).coerceIn(0f, 1f) }, warn = bike != null && low)
}

/** The garage on the main screen: the next ride with its photo and the way to it, the 3D bike and the dream ladder. */
@Composable
fun GarageSection(say: (String) -> Unit) {
    val context = LocalContext.current
    val garage by HemiLink.garage.collectAsStateWithLifecycle()
    GroupLabel(null, stringResource(R.string.hemi_garage))
    NextRide(garage, say)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ShortcutTile(
            R.drawable.ic_hemi_cube, stringResource(R.string.hemi_bike3d), stringResource(R.string.hemi_bike3d_sub), { openGarage(context, "bike") },
            Modifier.weight(1f).fillMaxHeight(), tag = "hemi_bike3d",
        )
        val ladder = if (garage.ladderName.isEmpty()) stringResource(R.string.hemi_ladder_none) else stringResource(R.string.hemi_ladder_sub, garage.ladderName, garage.ladderPct)
        ShortcutTile(R.drawable.ic_hemi_ladder, stringResource(R.string.hemi_ladder), ladder, { openGarage(context, "ladder") }, Modifier.weight(1f).fillMaxHeight(), tag = "hemi_ladder")
    }
}

@Composable
private fun NextRide(garage: HemiLink.Garage, say: (String) -> Unit) {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, garage.nextImage) { value = withContext(Dispatchers.IO) { photo(context, garage.nextImage) } }
    val shape = MaterialTheme.shapes.large
    val failed = stringResource(R.string.hemi_navigate_failed)
    Box(
        Modifier.fillMaxWidth().height(168.dp).clip(shape).background(Color(0xFF14100D)).border(1.dp, cardEdge(), shape)
            .clickable(role = Role.Button) { openGarage(context, if (garage.nextId.isEmpty()) "routes" else "dest-${garage.nextId}") }.testTag("hemi_next_ride"),
    ) {
        photo?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x4D000000), .4f to Color(0x33000000), 1f to Color(0xF2000000))))
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.hemi_next_ride), color = Color(0xFFFFD2AB), style = MaterialTheme.typography.labelMedium)
                if (garage.nextName.isEmpty()) {
                    Text(stringResource(R.string.hemi_next_none), color = Color(HanleInk.INK), style = MaterialTheme.typography.titleMedium)
                } else {
                    Text(garage.nextName, color = Color(HanleInk.INK), style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.hemi_next_km, garage.nextKm.toString()), color = Color(0xFFE0D8CF), style = MaterialTheme.typography.bodySmall)
                }
            }
            if (garage.nextUrl.isNotEmpty()) GoldButton(CardAction(stringResource(R.string.hemi_navigate), "hemi_navigate") { if (!openWeb(context, garage.nextUrl)) say(failed) })
        }
    }
}

/** The destination's photo, from the garage's own pictures inside the app, at about the card's size. */
private fun photo(context: Context, image: String): ImageBitmap? {
    if (image.isEmpty()) return null
    return runCatching {
        context.assets.open("www/$image").use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 }) }?.asImageBitmap()
    }.getOrNull()
}

private fun openWeb(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    true
} catch (_: ActivityNotFoundException) {
    false
}

/** Hemi's one switch (the waiting face on the dash) and who made this version, with the way to his GitHub. */
@Composable
fun HemiCard(say: (String) -> Unit) {
    val context = LocalContext.current
    val shape = MaterialTheme.shapes.large
    val colors = MaterialTheme.colorScheme
    var face by remember { mutableStateOf(HemiLink.faceOn(context)) }
    Column(Modifier.fillMaxWidth().clip(shape).background(cardFill()).border(1.dp, cardEdge(), shape)) {
        Row(
            Modifier.fillMaxWidth().toggleable(face, role = Role.Switch) {
                face = it
                HemiLink.setFaceOn(context, it)
            }.padding(16.dp).testTag("hemi_face"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.hemi_face), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Text(stringResource(R.string.hemi_face_sub), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Switch(face, null)
        }
        HorizontalDivider(thickness = 1.dp, color = hairline(0.16f, 0.4f))
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { if (!openWeb(context, Credits.HEMI_URL)) say(Credits.HEMI_URL) }.padding(16.dp).testTag("hemi_about"),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.hemi_about, BuildConfig.VERSION_NAME, Credits.HEMI_AUTHOR), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Text(Credits.HEMI_URL.removePrefix("https://"), style = MaterialTheme.typography.bodyMedium, color = if (com.reau.app.ui.theme.LocalREauDark.current) colors.primary else colors.onSurface)
                Text(stringResource(R.string.hemi_about_sub, BuildConfig.REAU_BASE), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            MsIcon(R.drawable.ic_ms_open_in_new, 20.dp, colors.onSurfaceVariant)
        }
    }
}

/** One place of the bar. [page] is the garage's page; null is the dash, where the bar is drawn. */
private enum class Place(@param:DrawableRes val icon: Int, val label: Int, val page: String?) {
    DASH(R.drawable.ic_hemi_dash, R.string.nav_dash, null),
    COCKPIT(R.drawable.ic_hemi_cockpit, R.string.nav_cockpit, "cockpit"),
    RIDE(R.drawable.ic_hemi_ride, R.string.nav_ride, "live"),
    ROUTES(R.drawable.ic_hemi_routes, R.string.nav_routes, "routes"),
    MORE(R.drawable.ic_hemi_more, R.string.nav_more, "more"),
}

/** The bar at the foot, the same five places in the same order as the garage's own, with the ride in the middle, so the two halves read as one app. */
@Composable
fun HemiBar() {
    val context = LocalContext.current
    val dark = com.reau.app.ui.theme.LocalREauDark.current
    val colors = MaterialTheme.colorScheme
    val pill = RoundedCornerShape(30.dp)
    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(pill).background(if (dark) Color(0x80090503) else colors.surfaceContainer).background(cardFill())
                .border(1.dp, cardEdge(), pill).padding(4.dp),
        ) {
            for (place in Place.entries) {
                val here = place.page == null
                val ride = place == Place.RIDE
                val ink = when {
                    ride -> colors.onPrimary
                    here -> if (dark) colors.primary else colors.onSurface
                    else -> colors.onSurfaceVariant
                }
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp))
                        .then(if (ride) Modifier.background(EmberFill) else Modifier)
                        .clickable(enabled = !here, role = Role.Tab) { openGarage(context, place.page.orEmpty()) }
                        .semantics { selected = here }.testTag("nav_${place.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    MsIcon(place.icon, 23.dp, ink)
                    Text(stringResource(place.label), color = ink, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = if (ride) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
