package com.tamixa.ui.screen.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tamixa.composeapp.generated.resources.Res
import com.tamixa.composeapp.generated.resources.ancient_avatar_boy
import com.tamixa.composeapp.generated.resources.az_rhymes
import com.tamixa.composeapp.generated.resources.heritage_obj_family
import com.tamixa.composeapp.generated.resources.heritage_obj_puppets
import com.tamixa.composeapp.generated.resources.heritage_obj_rashomon
import com.tamixa.composeapp.generated.resources.onboarding_voice_hero
import com.tamixa.composeapp.generated.resources.tw_ico_gk
import com.tamixa.composeapp.generated.resources.tw_ico_learn
import com.tamixa.composeapp.generated.resources.wall_poster_01_elephant
import com.tamixa.composeapp.generated.resources.wall_poster_02_peacock
import com.tamixa.composeapp.generated.resources.wall_poster_03_tortoise_hare
import com.tamixa.composeapp.generated.resources.wall_poster_04_lion_cub
import com.tamixa.composeapp.generated.resources.wall_poster_05_monkey
import com.tamixa.composeapp.generated.resources.wall_poster_06_owl
import com.tamixa.composeapp.generated.resources.wall_poster_07_dragon
import com.tamixa.composeapp.generated.resources.wall_poster_08_castle
import com.tamixa.composeapp.generated.resources.wall_poster_09_mermaid
import com.tamixa.composeapp.generated.resources.wall_poster_10_magic_lamp
import com.tamixa.composeapp.generated.resources.wall_poster_11_wizard_girl
import com.tamixa.composeapp.generated.resources.wall_poster_12_flying_ship
import com.tamixa.composeapp.generated.resources.wall_poster_13_fairy_forest
import com.tamixa.composeapp.generated.resources.wall_poster_14_unicorn
import com.tamixa.composeapp.generated.resources.wall_poster_15_space
import com.tamixa.composeapp.generated.resources.wall_poster_16_crow_pot
import com.tamixa.composeapp.generated.resources.wall_poster_17_tiger
import com.tamixa.composeapp.generated.resources.wall_poster_18_giant_tree
import com.tamixa.composeapp.generated.resources.wall_poster_19_snow_bear
import com.tamixa.composeapp.generated.resources.wall_poster_20_kite_festival
import com.tamixa.ui.components.platformIsReduceMotionEnabled
import com.tamixa.ui.screen.HomeDestination
import com.tamixa.ui.strings.TwilightStrings
import com.tamixa.ui.theme.TwilightPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import com.tamixa.ui.screen.home.ZoomWallLayout as L

/*
 * Emerald home hero, motion "Straighten Back Into Wall" (gallery design 127, picked by the user on 2026-11-28; replaces
 * 123 "Pan Then Push", same features, posters and live scenes). A wall of story posters, slanted 10°, scrolls behind the
 * screen with eight gold-framed feature posters inside it. The hero opens on the moving wall. On a feature's turn the
 * wall stops, its poster lights up with its name, the rest dims, and the camera glides in (1.5×) while turning, so the
 * slanted wall straightens level onto the poster; the live scene (already playing) grows out of it to fill the hero.
 * When its time is up the scene shrinks back into its own poster in the moving wall, and the camera goes on to the next.
 * One frame clock drives everything; values are read only in the layer/draw phase, so Home does not recompose every
 * frame. With reduced motion the wall stands still and the first feature's scene simply shows.
 */

internal enum class WallScene { Avatar, Voice, Family, Rashomon, Arena, Learn, World, Songs }

internal class WallFeature(
    val art: DrawableResource,
    val cropArt: Boolean,
    /** The feature's jewel accent (poster and card background); feature identity colours from the approved design. */
    val color: Color,
    val tag: () -> String,
    val title: () -> String,
    val line: () -> String,
    val destination: HomeDestination,
    val scene: WallScene,
)

/** Order matches the gallery: Avatar, Voice, Family first (the three showcase features), then the story and learning features. */
internal val wallFeatures = listOf(
    WallFeature(Res.drawable.ancient_avatar_boy, false, Color(0xFF1D5FA8), TwilightStrings::wallAvatarTag, TwilightStrings::wallAvatarTitle, TwilightStrings::wallAvatarLine, HomeDestination.MyFamily, WallScene.Avatar),
    WallFeature(Res.drawable.onboarding_voice_hero, true, Color(0xFF8A3A12), TwilightStrings::wallVoiceTag, TwilightStrings::wallVoiceTitle, TwilightStrings::wallVoiceLine, HomeDestination.MyFamily, WallScene.Voice),
    WallFeature(Res.drawable.heritage_obj_family, false, Color(0xFF6B1E3A), TwilightStrings::wallFamilyTag, TwilightStrings::wallFamilyTitle, TwilightStrings::wallFamilyLine, HomeDestination.MyFamily, WallScene.Family),
    WallFeature(Res.drawable.heritage_obj_rashomon, false, Color(0xFF7A1F4A), TwilightStrings::wallRashomonTag, TwilightStrings::wallRashomonTitle, TwilightStrings::wallRashomonLine, HomeDestination.Rashomon, WallScene.Rashomon),
    WallFeature(Res.drawable.heritage_obj_puppets, false, Color(0xFF0F7A5C), TwilightStrings::wallArenaTitle, TwilightStrings::wallArenaTitle, TwilightStrings::wallArenaLine, HomeDestination.StoryArena, WallScene.Arena),
    WallFeature(Res.drawable.tw_ico_learn, false, Color(0xFFB23A48), TwilightStrings::wallLearnTitle, TwilightStrings::wallLearnTitle, TwilightStrings::wallLearnLine, HomeDestination.SchoolClasses, WallScene.Learn),
    WallFeature(Res.drawable.tw_ico_gk, false, Color(0xFF2C6FB8), TwilightStrings::wallWorldTitle, TwilightStrings::wallWorldTitle, TwilightStrings::wallWorldLine, HomeDestination.GeneralKnowledge, WallScene.World),
    WallFeature(Res.drawable.az_rhymes, false, Color(0xFFC2410C), TwilightStrings::wallSongsTitle, TwilightStrings::wallSongsTitle, TwilightStrings::wallSongsLine, HomeDestination.Rhymes, WallScene.Songs),
)

/** Wall story posters (Gemini art, 2026-11-27): animals, fantasy and magic scenes made for the moving wall; bundled, so the wall works offline. */
private val wallPosters = listOf(Res.drawable.wall_poster_01_elephant, Res.drawable.wall_poster_02_peacock, Res.drawable.wall_poster_03_tortoise_hare, Res.drawable.wall_poster_04_lion_cub, Res.drawable.wall_poster_05_monkey, Res.drawable.wall_poster_06_owl, Res.drawable.wall_poster_07_dragon, Res.drawable.wall_poster_08_castle, Res.drawable.wall_poster_09_mermaid, Res.drawable.wall_poster_10_magic_lamp, Res.drawable.wall_poster_11_wizard_girl, Res.drawable.wall_poster_12_flying_ship, Res.drawable.wall_poster_13_fairy_forest, Res.drawable.wall_poster_14_unicorn, Res.drawable.wall_poster_15_space, Res.drawable.wall_poster_16_crow_pot, Res.drawable.wall_poster_17_tiger, Res.drawable.wall_poster_18_giant_tree, Res.drawable.wall_poster_19_snow_bear, Res.drawable.wall_poster_20_kite_festival)

private val CardTop = 92.dp
/** Room under the scene for the caption and the Open button. */
private val CaptionSpace = 196.dp

/** Straighten Back Into Wall timings (ms), from the approved gallery design 127. */
private const val INTRO_MS = 1600L
private const val HOLD_MS = 2800L
private const val SHRINK_MS = 900
private const val CAMERA_MS = 1100
private const val GROW_MS = 1000
private const val RETURN_MS = 1400
private val PowerInOut = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)

/** A rectangle on screen (dp): centre, size and the angle it is turned by. */
private class Quad(val cx: Float, val cy: Float, val w: Float, val h: Float, val angle: Float)

/**
 * Hero state for design 127. All animation values are read only in layer/draw blocks, so Home recomposes only when a
 * scene, slot or caption changes, not every frame.
 */
@Stable
private class WallState {
    /** Seconds since start (scenes, light) and the wall's own time, which slows to a stop while the camera works. */
    val clock = mutableFloatStateOf(0f)
    val wallT = mutableFloatStateOf(0f)
    val wallRate = Animatable(1f)
    /** The scene filling the hero, or -1 (the wall shows: at the start, and between two scenes). */
    var shown by mutableIntStateOf(-1)
    /** The scene shrinking back into its poster [leaveSlot], or -1; [shrink] goes 1 → 0. */
    var leaving by mutableIntStateOf(-1)
    var leaveSlot by mutableStateOf<Pair<Int, Int>?>(null)
    val shrink = Animatable(1f)
    /** Fallback exit (no poster of it on screen): the scene glides forward and fades. */
    val exit = Animatable(0f)
    /** The next feature's poster the camera goes to, and the scene growing out of it ([grow] 0 → 1). */
    var slot by mutableStateOf<Pair<Int, Int>?>(null)
    var incoming by mutableIntStateOf(-1)
    val grow = Animatable(0f)
    val highlight = Animatable(0f)
    val dim = Animatable(0f)
    val tag = Animatable(0f)
    val camX = Animatable(0f)
    val camY = Animatable(0f)
    val camScale = Animatable(1f)
    val camRot = Animatable(0f)
    var pivotX by mutableFloatStateOf(0f)
    var pivotY by mutableFloatStateOf(0f)
    /** Caption: the feature it names (-1 = none yet) and its fade. */
    var captionFor by mutableIntStateOf(-1)
    val caption = Animatable(0f)

    /** The highlighted poster on screen: its wall place through the camera, with the highlight scale, turned with the wall. */
    fun slotQuad(heroW: Float, heroH: Float): Quad? {
        val (row, index) = slot ?: return null
        val (wx, wy) = L.slantedCenter(row, index, wallT.floatValue, heroW, heroH)
        val (cx, cy) = L.throughCamera(wx, wy, pivotX, pivotY, camX.value, camY.value, camScale.value, camRot.value)
        val s = camScale.value * (1f + (L.HIGHLIGHT_SCALE - 1f) * highlight.value)
        return Quad(cx, cy, L.TILE_W * s, L.TILE_H * s, L.WALL_SLANT + camRot.value)
    }

    /** The poster the leaving scene shrinks into (camera at rest, the wall still moving). */
    fun leaveQuad(heroW: Float, heroH: Float): Quad? {
        val (row, index) = leaveSlot ?: return null
        val (cx, cy) = L.slantedCenter(row, index, wallT.floatValue, heroW, heroH)
        return Quad(cx, cy, L.TILE_W, L.TILE_H, L.WALL_SLANT)
    }
}

/** Clips a layer to its centred inner box ([insetX], [insetY] px on each side) with rounded corners. */
private class InsetShape(private val insetX: Float, private val insetY: Float, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(insetX, insetY, size.width - insetX, size.height - insetY, CornerRadius(radius)))
}

/**
 * Draws a full-hero scene so that exactly the rectangle "between" the full hero (p = 1) and [q] (p = 0) shows, turned
 * like it: the card is scaled about its centre, clipped to the centred box of that shape, turned and moved there.
 */
private fun androidx.compose.ui.graphics.GraphicsLayerScope.placeCard(q: Quad, p: Float, heroW: Float, heroH: Float) {
    val w = q.w + (heroW - q.w) * p
    val h = q.h + (heroH - q.h) * p
    val cx = q.cx + (heroW / 2f - q.cx) * p
    val cy = q.cy + (heroH / 2f - q.cy) * p
    val s = maxOf(w / heroW, h / heroH)
    val insetX = (heroW - w / s) / 2f
    val insetY = (heroH - h / s) / 2f
    transformOrigin = TransformOrigin.Center
    scaleX = s; scaleY = s
    rotationZ = q.angle * (1f - p)
    translationX = (cx - heroW / 2f) * density
    translationY = (cy - heroH / 2f) * density
    clip = true
    shape = InsetShape(insetX * density, insetY * density, (12f * (1f - p) / s) * density)
}

@Composable
internal fun ZoomWallHero(
    /** Height of the visible Home area (above the bottom bar); the hero fills most of it. 0 before it is measured. */
    heroHeight: Dp,
    onSearch: () -> Unit,
    /** Profile button in the top-right corner (the bottom bar has Home · Tamixa · Stories only). */
    onProfile: () -> Unit,
    onOpen: (HomeDestination) -> Unit,
) {
    val reduceMotion = platformIsReduceMotionEnabled()
    val st = remember { WallState() }
    if (reduceMotion) {
        LaunchedEffect(Unit) { st.shown = 0; st.captionFor = 0; st.caption.snapTo(1f) }
    } else {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = now
                st.clock.floatValue += dt
                st.wallT.floatValue += dt * st.wallRate.value
            }
        }
    }

    // About 80 % of the visible Home height (the story carousels peek in below), between 520 and 620 dp.
    val heroHeightDp = if (heroHeight < 300.dp) 580.dp else (heroHeight * 0.8f).coerceIn(520.dp, 620.dp)
    val sceneHeightDp = (heroHeightDp - CardTop - CaptionSpace).coerceIn(300.dp, 470.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().height(heroHeightDp).clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(TwilightPalette.night)) {
        val heroW = maxWidth.value
        val heroH = heroHeightDp.value

        if (!reduceMotion) {
            LaunchedEffect(heroW, heroH) {
                // The hero opens on the moving wall; the first feature comes out of its poster after a moment.
                delay(INTRO_MS)
                var k = -1
                while (true) {
                    val next = (k + 1) % L.FEATURE_COUNT
                    if (k >= 0) {
                        // 1) the caption goes and the scene shrinks back into its own poster in the moving wall
                        launch { st.caption.animateTo(0f, tween(200)) }
                        st.leaveSlot = L.pickPoster(k, st.wallT.floatValue, heroW, heroH, onScreenOnly = true)
                        st.leaving = k
                        st.shown = -1
                        if (st.leaveSlot != null) {
                            st.shrink.snapTo(1f)
                            st.shrink.animateTo(0f, tween(SHRINK_MS, easing = PowerInOut))
                        } else {
                            st.exit.snapTo(0f)
                            st.exit.animateTo(1f, tween(800, easing = PowerInOut))
                        }
                        st.leaving = -1
                        st.leaveSlot = null
                    }
                    delay(100)
                    // 2) the wall stops, the next poster lights up with its name, the rest dims, and the camera glides
                    //    in and turns so the slanted wall straightens level onto the poster
                    val slot = L.pickPoster(next, st.wallT.floatValue, heroW, heroH)
                    if (slot == null) { k = next; delay(HOLD_MS); continue }
                    st.slot = slot
                    launch { st.wallRate.animateTo(0f, tween(500)) }
                    launch { st.highlight.snapTo(0f); st.highlight.animateTo(1f, tween(500, easing = PowerInOut)) }
                    launch { st.dim.animateTo(1f, tween(500)) }
                    launch { st.tag.snapTo(0f); st.tag.animateTo(1f, tween(350)) }
                    val (qx, qy) = L.slantedCenter(slot.first, slot.second, st.wallT.floatValue, heroW, heroH)
                    st.pivotX = qx; st.pivotY = qy
                    launch { st.camX.animateTo(heroW / 2f - qx, tween(CAMERA_MS, easing = PowerInOut)) }
                    launch { st.camY.animateTo(heroH * 0.5f - qy, tween(CAMERA_MS, easing = PowerInOut)) }
                    launch { st.camRot.animateTo(-L.WALL_SLANT, tween(CAMERA_MS, easing = PowerInOut)) }
                    st.camScale.animateTo(L.PUSH_ZOOM, tween(CAMERA_MS, easing = PowerInOut))
                    // 3) the live scene (already playing) grows out of the poster to fill the hero
                    launch { st.tag.animateTo(0f, tween(250)) }
                    launch { st.dim.animateTo(0f, tween(400)) }
                    st.grow.snapTo(0f)
                    st.incoming = next
                    st.grow.animateTo(1f, tween(GROW_MS, easing = PowerInOut))
                    st.shown = next
                    st.incoming = -1
                    st.slot = null
                    st.highlight.snapTo(0f)
                    k = next
                    // 4) the wall runs again and the camera settles back; the caption comes in
                    launch { st.wallRate.animateTo(1f, tween(1200)) }
                    launch { st.camX.animateTo(0f, tween(RETURN_MS, easing = PowerInOut)) }
                    launch { st.camY.animateTo(0f, tween(RETURN_MS, easing = PowerInOut)) }
                    launch { st.camScale.animateTo(1f, tween(RETURN_MS, easing = PowerInOut)) }
                    launch { st.camRot.animateTo(0f, tween(RETURN_MS, easing = PowerInOut)) }
                    st.captionFor = next
                    st.caption.animateTo(1f, tween(450))
                    delay(HOLD_MS)
                }
            }
        }

        // 1) the slanted scrolling wall, seen through the camera (zoom + turn about the chosen poster)
        Box(Modifier.fillMaxSize().graphicsLayer {
            transformOrigin = TransformOrigin(0f, 0f)
            val s = st.camScale.value
            val r = st.camRot.value
            scaleX = s; scaleY = s
            rotationZ = r
            // keep the pivot where the camera puts it: t = pivot + cam - R(s * pivot)
            val (rpx, rpy) = L.rotate(st.pivotX * s, st.pivotY * s, 0f, 0f, r)
            translationX = (st.pivotX + st.camX.value - rpx) * density
            translationY = (st.pivotY + st.camY.value - rpy) * density
        }) {
            Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = L.WALL_SLANT }) {
                StoryWall(st, heroW.dp)
            }
        }
        WallLight(st.clock)
        // the rest of the wall dims while the chosen poster is highlighted
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = st.dim.value * 0.62f }.background(Color(0xFF010D0E)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xE6010D0E), 0.16f to Color.Transparent, 0.62f to Color.Transparent, 0.97f to Color(0xF2010D0E))))

        // 2) the highlighted poster (drawn above the dimmed wall) and its gold name tag
        st.slot?.let { slot ->
            val f = wallFeatures[L.featureAt(slot.first, slot.second)]
            Box(Modifier.requiredSize(L.TILE_W.dp, L.TILE_H.dp).graphicsLayer {
                val q = st.slotQuad(heroW, heroH) ?: return@graphicsLayer
                transformOrigin = TransformOrigin.Center
                val s = q.w / L.TILE_W
                scaleX = s; scaleY = s
                rotationZ = q.angle
                translationX = (q.cx - L.TILE_W / 2f) * density
                translationY = (q.cy - L.TILE_H / 2f) * density
                alpha = if (st.incoming >= 0) 0f else 1f
            }.shadow(16.dp, RoundedCornerShape(10.dp), ambientColor = TwilightPalette.goldBright, spotColor = TwilightPalette.goldBright)) {
                FeaturePoster(f, Modifier.fillMaxSize())
            }
            Text(
                f.tag(),
                style = TextStyle(color = Color(0xFF2A1A02), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.graphicsLayer {
                    val q = st.slotQuad(heroW, heroH) ?: return@graphicsLayer
                    translationX = q.cx * density - size.width / 2f
                    translationY = (minOf(q.cy + q.h / 2f + 10f, heroH - 40f)) * density
                    alpha = st.tag.value
                }.clip(RoundedCornerShape(50)).background(TwilightPalette.goldBright).padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }

        // 3) the scene going back into its poster (or, with no poster on screen, gliding forward and fading)
        if (st.leaving >= 0) {
            val lf = wallFeatures[st.leaving]
            FeatureScene(
                lf, st.clock, sceneHeightDp,
                Modifier.fillMaxSize().graphicsLayer {
                    val q = st.leaveQuad(heroW, heroH)
                    if (q != null) {
                        placeCard(q, st.shrink.value, heroW, heroH)
                    } else {
                        val e = st.exit.value
                        scaleX = 1f + 0.35f * e; scaleY = 1f + 0.35f * e
                        alpha = 1f - e
                    }
                },
                posterOverlayAlpha = { if (st.leaveSlot != null) ((0.35f - st.shrink.value) / 0.35f).coerceIn(0f, 1f) else 0f },
            )
        }

        // 4) the scene growing out of the highlighted poster, or filling the hero
        val sceneIndex = if (st.incoming >= 0) st.incoming else st.shown
        if (sceneIndex >= 0) {
            val f = wallFeatures[sceneIndex]
            FeatureScene(
                f, st.clock, sceneHeightDp,
                Modifier.fillMaxSize().graphicsLayer {
                    if (st.incoming < 0) return@graphicsLayer
                    val q = st.slotQuad(heroW, heroH) ?: return@graphicsLayer
                    placeCard(q, st.grow.value, heroW, heroH)
                }
                    .semantics { contentDescription = f.title(); role = Role.Button }
                    .clickable { onOpen(f.destination) },
                posterOverlayAlpha = { if (st.incoming >= 0) (1f - st.grow.value / 0.3f).coerceIn(0f, 1f) else 0f },
            )
        }

        // 5) top bar: "TAMIXA presents" + search
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 4.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("T", style = TextStyle(color = TwilightPalette.goldBright, fontSize = 22.sp, fontWeight = FontWeight.Black))
            Text("  " + TwilightStrings.wallPresents(), style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp), modifier = Modifier.weight(1f))
            IconButton(onClick = onSearch) { Icon(Icons.Outlined.Search, contentDescription = com.tamixa.ui.strings.Strings.search(), tint = TwilightPalette.goldBright) }
            IconButton(onClick = onProfile) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(50)).background(TwilightPalette.navyMid)
                        .border(1.5.dp, TwilightPalette.goldBright, RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(androidx.compose.material.icons.Icons.Filled.Person, contentDescription = com.tamixa.ui.strings.Strings.profile(), tint = TwilightPalette.goldBright, modifier = Modifier.size(20.dp))
                }
            }
        }

        // 6) caption + open button (changes with the feature, whole words only); hidden while the wall shows
        if (st.captionFor >= 0) {
            AnimatedContent(
                targetState = st.captionFor,
                transitionSpec = { (fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 6 }) togetherWith (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 8 }) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp).offset(y = CardTop + sceneHeightDp + 14.dp).graphicsLayer { alpha = st.caption.value },
                label = "wallCaption",
            ) { i ->
                val cf = wallFeatures[i]
                Column {
                    Text(cf.tag(), style = TextStyle(color = Color(0xFF2A1A02), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(TwilightPalette.goldBright).padding(horizontal = 8.dp, vertical = 2.dp))
                    Text(cf.title(), style = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                    Text(cf.line(), style = TextStyle(color = Color(0xFFDFEEE9), fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                    WallOpenButton { onOpen(cf.destination) }
                }
            }
        }
    }
}

/**
 * One feature filling the whole hero: its jewel colour glowing behind the live mini-scene (wall faintly visible at the
 * edges), dark at top and bottom for the bar and caption. [posterOverlayAlpha] shows the poster picture on top while the
 * scene is still growing out of it.
 */
@Composable
private fun FeatureScene(f: WallFeature, clock: State<Float>, sceneHeight: Dp, modifier: Modifier, posterOverlayAlpha: () -> Float = { 0f }) {
    Box(modifier.background(Brush.radialGradient(listOf(f.color, f.color.copy(alpha = 0.72f), Color(0x99010D0E))))) {
        Box(Modifier.fillMaxWidth().offset(y = CardTop).height(sceneHeight)) {
            when (f.scene) {
                WallScene.Avatar -> AvatarScene(clock)
                WallScene.Voice -> VoiceScene(clock)
                WallScene.Family -> FamilyScene(clock)
                WallScene.Rashomon -> RashomonScene(clock, f.art, f.color)
                WallScene.Arena -> ArenaScene(clock, f.art, f.color)
                WallScene.Learn -> LearnScene(clock, f.art, f.color)
                WallScene.World -> WorldScene(clock, f.art, f.color)
                WallScene.Songs -> SongsScene(clock, f.art, f.color)
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0xCC010D0E), 0.12f to Color.Transparent, 0.58f to Color.Transparent, 0.9f to Color(0xF2010D0E))))
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = posterOverlayAlpha() }.background(Brush.radialGradient(listOf(f.color, Color(0xFF05100F))))) {
            Image(painterResource(f.art), null, Modifier.fillMaxSize().padding(if (f.cropArt) 0.dp else 28.dp), contentScale = if (f.cropArt) ContentScale.Crop else ContentScale.Fit)
        }
    }
}


@Composable
private fun WallOpenButton(onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).background(Brush.verticalGradient(listOf(Color(0xFFFFF1B8), TwilightPalette.goldBright, TwilightPalette.goldDeep)))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(TwilightStrings.wallOpen(), style = TextStyle(color = Color(0xFF2A1A02), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold))
        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF2A1A02), modifier = Modifier.size(18.dp))
    }
}

/** Six straight rows of story posters with the feature posters mixed in; rows slide in alternate directions on the wall's own clock. */
@Composable
private fun StoryWall(st: WallState, heroW: Dp) {
    val wallW = heroW * 1.8f
    val wallH = L.WALL_H.dp
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(wallW, wallH)) {
            for (row in 0 until L.ROWS) {
                Row(
                    Modifier.offset(y = (row * L.ROW_PITCH).dp).wrapContentWidth(Alignment.Start, unbounded = true).graphicsLayer { translationX = L.rowOffset(row, st.wallT.floatValue) * density },
                    horizontalArrangement = Arrangement.spacedBy(L.GAP.dp),
                ) {
                    for (i in 0 until L.ITEMS_PER_ROW * 2) {
                        val tile = Modifier.requiredSize(L.TILE_W.dp, L.TILE_H.dp)
                        if (L.isFeatureSlot(i)) {
                            // the highlighted poster is drawn above the dimmed wall instead
                            FeaturePoster(wallFeatures[L.featureAt(row, i)], tile.graphicsLayer { alpha = if (st.slot == (row to i) || st.leaveSlot == (row to i)) 0f else 1f })
                        } else {
                            val si = L.storyAt(row, i)
                            Box(tile.clip(RoundedCornerShape(10.dp)).background(TwilightPalette.navyMid).graphicsLayer { alpha = 0.85f }) {
                                Image(painterResource(wallPosters[si % wallPosters.size]), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun FeaturePoster(f: WallFeature, modifier: Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Brush.radialGradient(listOf(f.color, Color(0xFF05100F))))
            .border(2.dp, TwilightPalette.goldBright, RoundedCornerShape(10.dp)),
    ) {
        Image(painterResource(f.art), null, Modifier.fillMaxSize().padding(if (f.cropArt) 0.dp else 6.dp), contentScale = if (f.cropArt) ContentScale.Crop else ContentScale.Fit)
    }
}

/** A soft diagonal beam of light sweeps across the wall every 6 s, and gold sparkles twinkle over it (draw phase only). */
@Composable
private fun WallLight(clock: State<Float>) {
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
        val t = clock.value
        val p = (t % 6f) / 6f
        val bw = size.width * 0.35f
        val x = -size.width * 0.7f + p * size.width * 2.4f
        rotate(18f) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color(0x22FFFFFF), Color(0x40FFF1B8), Color(0x22FFFFFF), Color.Transparent), startX = x, endX = x + bw),
                topLeft = androidx.compose.ui.geometry.Offset(x, -size.height * 0.5f),
                size = androidx.compose.ui.geometry.Size(bw, size.height * 2f),
            )
        }
        for (i in 0 until 18) {
            val sx = ((i * 41 + 13) % 97) / 97f * size.width
            val sy = ((i * 67 + 29) % 89) / 89f * size.height
            val a = (0.5f + 0.5f * kotlin.math.sin(t * 2.2f + i * 1.9f)).let { it * it * it }
            drawCircle(Color(0xFFFFF1B8).copy(alpha = a), radius = (1.2f + 2.4f * a) * density, center = androidx.compose.ui.geometry.Offset(sx, sy))
        }
    }
}
