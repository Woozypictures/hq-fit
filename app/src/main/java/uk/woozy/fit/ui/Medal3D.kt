package uk.woozy.fit.ui

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.round

/**
 * GymMane's medal, ported: the same metals, shapes and shader (assets/shaders/medal.frag in InlitX/GymMane, AGPL),
 * so the big medal is the real 3D object rather than a picture. Small medals stay GymMane's own renders.
 */
private class Metal(val base: Int, val lip: Int, val plateTop: Int, val plateLow: Int, val ink: Int)

private val BRONZE = Metal(0xa96a38, 0xe3a878, 0xf1b585, 0xab6635, 0x40251a)
private val SILVER = Metal(0xa3abb6, 0xe2e9f0, 0xf7fafd, 0xa9b4c1, 0x272e37)
private val GOLD = Metal(0xc6982c, 0xf6d97b, 0xf8e296, 0xbf8f1c, 0x43300c)
private val DIAMOND = Metal(0xb2c9dc, 0xeaf5fd, 0xffffff, 0xc1d6e6, 0x1f3646)

private class Look(val icon: ImageVector, val metal: Metal, val round: Boolean = false, val gem: Int? = null)

/** GymMane's medal_look.dart, with the nearest Material icon for each Phosphor one. */
private fun lookFor(art: String): Look = when (art) {
    "firstStep" -> Look(Icons.Rounded.Flag, BRONZE, round = true)
    "firstWorkout" -> Look(Icons.Rounded.FitnessCenter, BRONZE, round = true)
    "firstRoutine" -> Look(Icons.Rounded.EventAvailable, BRONZE)
    "firstRecord" -> Look(Icons.AutoMirrored.Rounded.TrendingUp, BRONZE, round = true)
    "streak3" -> Look(Icons.Rounded.LocalFireDepartment, BRONZE)
    "tonne1" -> Look(Icons.Rounded.Scale, BRONZE, round = true)
    "sets100" -> Look(Icons.Rounded.Repeat, BRONZE)
    "streak7" -> Look(Icons.Rounded.LocalFireDepartment, SILVER)
    "workouts10" -> Look(Icons.Rounded.FitnessCenter, SILVER, round = true)
    "hours10" -> Look(Icons.Rounded.HourglassBottom, SILVER)
    "workouts50" -> Look(Icons.AutoMirrored.Rounded.DirectionsRun, SILVER, round = true)
    "tonnes10" -> Look(Icons.Rounded.Scale, SILVER)
    "sets1000" -> Look(Icons.Rounded.Repeat, SILVER, round = true)
    "streak30" -> Look(Icons.Rounded.LocalFireDepartment, GOLD)
    "hours50" -> Look(Icons.Rounded.HourglassBottom, GOLD, round = true)
    "workouts100" -> Look(Icons.Rounded.MilitaryTech, GOLD)
    "hours100" -> Look(Icons.Rounded.Schedule, GOLD, round = true)
    "streak100" -> Look(Icons.Rounded.LocalFireDepartment, DIAMOND, gem = 0xc02347)
    "tonnes100" -> Look(Icons.Rounded.Layers, DIAMOND, gem = 0x2f63c4)
    "workouts365" -> Look(Icons.Rounded.EmojiEvents, DIAMOND, round = true, gem = 0x1f9f74)
    else -> Look(Icons.Rounded.MilitaryTech, BRONZE)
}

private const val REST_TILT = 0.13f
private const val ICON_PX = 384
private const val BACK_PX = 448

/**
 * Drag any way to turn and tip it, flick to spin (it slows and settles on the nearest face, front or back, with a
 * light tick), tap to flip. Same springs and limits as GymMane's MedalSpin. It stops drawing once it is still.
 */
@RequiresApi(33)
@Composable
internal fun Medal3D(m: Medal, size: Dp) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val dir = LocalLayoutDirection.current
    val view = LocalView.current
    val look = remember(m.art) { lookFor(m.art) }
    val painter = rememberVectorPainter(look.icon)
    val icon = remember(look) {
        val bmp = androidx.compose.ui.graphics.ImageBitmap(ICON_PX, ICON_PX)
        CanvasDrawScope().draw(density, dir, androidx.compose.ui.graphics.Canvas(bmp), Size(ICON_PX.toFloat(), ICON_PX.toFloat())) {
            val k = ICON_PX * 0.08f
            val side = ICON_PX - 2 * k
            translate(k, k) {
                with(painter) { draw(Size(side, side), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color.White)) }
            }
        }
        bmp.asAndroidBitmap()
    }
    val back = remember(m.name) { backImage(context, m.name) }
    // If the GPU refuses the shader, fall back to the flat medal rather than crash.
    val made = remember(icon, back) {
        runCatching {
            RuntimeShader(MEDAL_SRC).apply {
                setInputShader("uIcon", BitmapShader(icon, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
                setInputShader("uBack", BitmapShader(back, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
            }
        }.onFailure { android.util.Log.w("Medal3D", "shader", it) }.getOrNull()
    }
    if (made == null) { MedalBadge(m, size * 0.86f); return }
    val shader: RuntimeShader = made
    val brush = remember(shader) { ShaderBrush(shader) }

    val yaw = remember { mutableFloatStateOf(-2f * PI.toFloat()) }
    val tilt = remember { mutableFloatStateOf(REST_TILT) }
    val time = remember { mutableFloatStateOf(0f) }
    val wake = remember { mutableIntStateOf(0) }
    val st = remember { SpinState() }

    LaunchedEffect(m) {
        // Spins in once, like GymMane's spinIn.
        st.yawVel = 13f; st.landed = false
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceIn(0f, 0.04f)
            last = now
            if (dt == 0f) continue
            time.floatValue += dt
            if (!st.held) {
                var y = yaw.floatValue
                if (abs(st.yawVel) > 5.5f) {
                    y += st.yawVel * dt
                    st.yawVel *= exp(-dt / 1.9f)
                } else {
                    val rest = restOf(y)
                    st.yawVel = spring(y, rest, st.yawVel, 78f, 11.5f, dt)
                    y += st.yawVel * dt
                    if (!st.landed && abs(y - rest) < 0.045f && abs(st.yawVel) < 0.9f) { st.landed = true; uk.woozy.fit.designsystem.crispTick(view) }
                }
                st.tiltVel = spring(tilt.floatValue, REST_TILT, st.tiltVel, 96f, 13f, dt)
                tilt.floatValue += st.tiltVel * dt
                val face = round(y / PI.toFloat()).toInt()
                if (face != st.face) { st.face = face; if (abs(st.yawVel) in 1.6f..13f) uk.woozy.fit.designsystem.crispTick(view) }
                yaw.floatValue = y
                val rest = restOf(y)
                if (abs(st.yawVel) < 0.02f && abs(y - rest) < 0.002f && abs(st.tiltVel) < 0.02f && abs(tilt.floatValue - REST_TILT) < 0.002f) {
                    yaw.floatValue = rest; tilt.floatValue = REST_TILT; st.yawVel = 0f; st.tiltVel = 0f
                    val w = wake.intValue
                    snapshotFlow { wake.intValue }.first { it != w }
                    last = 0L
                }
            }
        }
    }

    Canvas(
        Modifier.size(size)
            .semantics { contentDescription = "${m.name} medal. Drag to turn it" }
            .pointerInput(m) {
                detectTapGestures {
                    // Tap: a flip, faster if it is already turning.
                    st.landed = false
                    st.yawVel = if (abs(st.yawVel) < 1.5f) 8.2f else st.yawVel + 4.5f
                    wake.intValue++
                }
            }
            .pointerInput(m) {
                val tracker = VelocityTracker()
                detectDragGestures(
                    onDragStart = { tracker.resetTracking(); st.held = true; st.yawVel = 0f; st.tiltVel = 0f; st.landed = false; wake.intValue++ },
                    onDragEnd = {
                        st.held = false
                        val v = tracker.calculateVelocity()
                        // Per second in pixels, as GymMane's logical pixels: scale by density first.
                        st.yawVel = (v.x / density.density * 0.016f).coerceIn(-22f, 22f)
                        st.tiltVel = (-v.y / density.density * 0.010f).coerceIn(-9f, 9f)
                        wake.intValue++
                    },
                    onDragCancel = { st.held = false; wake.intValue++ },
                ) { change, d ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    yaw.floatValue += d.x / density.density * 0.017f
                    tilt.floatValue = (tilt.floatValue - d.y / density.density * 0.011f).coerceIn(-0.55f, 0.62f)
                }
            },
    ) {
        shader.setFloatUniform("uSize", this.size.width, this.size.height)
        shader.setFloatUniform("uAngle", yaw.floatValue)
        shader.setFloatUniform("uTilt", tilt.floatValue)
        shader.setFloatUniform("uTime", time.floatValue)
        shader.setFloatUniform("uLocked", if (m.earned) 0f else 1f)
        shader.setFloatUniform("uShape", if (look.round) 1f else 0f)
        shader.setFloatUniform("uGem", if (look.gem == null) 0f else 1f)
        shader.setFloatUniform("uIconSpan", if (look.gem == null) 0.46f else 0.40f)
        fun rgb(name: String, hex: Int) = shader.setFloatUniform(
            name, lin(hex shr 16 and 255), lin(hex shr 8 and 255), lin(hex and 255),
        )
        rgb("uBase", look.metal.base); rgb("uLip", look.metal.lip); rgb("uPlateTop", look.metal.plateTop)
        rgb("uPlateLow", look.metal.plateLow); rgb("uInk", look.metal.ink); rgb("uGemColor", look.gem ?: 0x84c4e8)
        drawRect(brush)
    }
}

private class SpinState { var yawVel = 0f; var tiltVel = 0f; var held = false; var landed = true; var face = 0 }

private fun restOf(yaw: Float): Float { val turn = PI.toFloat(); return round(yaw / turn) * turn }
private fun spring(x: Float, target: Float, vel: Float, stiffness: Float, damping: Float, dt: Float) = vel + (-(x - target) * stiffness - vel * damping) * dt
private fun lin(c: Int) = (c / 255f).toDouble().pow(2.2).toFloat()

/** The back of the medal: its name in capitals and WOOZY FIT, in white on clear (the shader reads the alpha). */
private fun backImage(context: android.content.Context, title: String): android.graphics.Bitmap {
    val px = BACK_PX.toFloat()
    val bmp = android.graphics.Bitmap.createBitmap(BACK_PX, BACK_PX, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val bold = runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, uk.woozy.fit.designsystem.R.font.googlesans_bold) }.getOrNull()
    fun paint(sizeK: Float, spacing: Float) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE; textSize = px * sizeK; typeface = bold; letterSpacing = spacing; textAlign = android.graphics.Paint.Align.CENTER
    }
    val titleP = paint(0.072f, 0.12f)
    val words = title.uppercase(java.util.Locale.UK).split(' ')
    val lines = mutableListOf<String>()
    var cur = ""
    for (w in words) { val t = if (cur.isEmpty()) w else "$cur $w"; if (titleP.measureText(t) > px * 0.72f && cur.isNotEmpty()) { lines += cur; cur = w } else cur = t }
    if (cur.isNotEmpty()) lines += cur
    val markP = paint(0.046f, 0.35f)
    val lh = titleP.textSize * 1.15f
    val gap = px * 0.06f
    val total = lines.size * lh + gap + markP.textSize
    var y = (px - total) / 2 + titleP.textSize
    lines.forEach { c.drawText(it, px / 2, y, titleP); y += lh }
    c.drawText("WOOZY FIT", px / 2, y - lh + gap + markP.textSize + titleP.textSize * 0.15f, markP)
    return bmp
}

/** GymMane's medal.frag in AGSL. Textures are sampled by pixel (eval) instead of by uv. */
private const val MEDAL_SRC = """
uniform float2 uSize;
uniform float uAngle;
uniform float uTilt;
uniform float uTime;
uniform float uLocked;
uniform float uShape;
uniform float uGem;
uniform float uIconSpan;
uniform float3 uBase;
uniform float3 uLip;
uniform float3 uPlateTop;
uniform float3 uPlateLow;
uniform float3 uInk;
uniform float3 uGemColor;
uniform shader uIcon;
uniform shader uBack;

const float R_BODY = 1.0;
const float R_STEP = 0.875;
const float R_PLATE = 0.735;
const float Z_BACK = -0.145;
const float BACK_SPAN = 0.92;

float sdHex(float2 p, float r) {
    const float3 k = float3(-0.866025404, 0.5, 0.577350269);
    p = abs(p);
    p -= 2.0 * min(dot(k.xy, p), 0.0) * k.xy;
    p -= float2(clamp(p.x, -k.z * r, k.z * r), r);
    return length(p) * sign(p.y);
}

float outline2d(float2 p, float r) {
    float2 q = float2(p.x * 0.866025404 - p.y * 0.5, p.x * 0.5 + p.y * 0.866025404);
    float k = r * 0.19;
    return mix(sdHex(q, r * 0.94 - k) - k, length(p) - r, uShape);
}

float prism(float3 p, float r, float zFront, float rnd) {
    float d2 = outline2d(p.xy, r - rnd);
    float zc = (zFront + Z_BACK) * 0.5;
    float hz = (zFront - Z_BACK) * 0.5 - rnd;
    float2 w = float2(d2, abs(p.z - zc) - hz);
    return min(max(w.x, w.y), 0.0) + length(max(w, 0.0)) - rnd;
}

float mapMedal(float3 p) {
    float body = prism(p, R_BODY, 0.145, 0.070);
    float stp = prism(p, R_STEP, 0.180, 0.050);
    float plate = prism(p, R_PLATE, 0.212, 0.055);
    return min(body, min(stp, plate));
}

float3 normalAt(float3 p) {
    float2 e = float2(0.0016, 0.0);
    return normalize(float3(
        mapMedal(p + e.xyy) - mapMedal(p - e.xyy),
        mapMedal(p + e.yxy) - mapMedal(p - e.yxy),
        mapMedal(p + e.yyx) - mapMedal(p - e.yyx)));
}

float backAt(float2 xy) {
    float2 uv = float2(0.5 - xy.x / BACK_SPAN * 0.5, 0.5 - xy.y / BACK_SPAN * 0.5);
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) { return 0.0; }
    return uBack.eval(uv * 448.0).a;
}

float iconAt(float2 xy) {
    float2 uv = float2(0.5 + xy.x / uIconSpan * 0.5, 0.5 - xy.y / uIconSpan * 0.5);
    if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) { return 0.0; }
    return uIcon.eval(uv * 384.0).a;
}

float bank(float3 d, float3 dir, float3 up, float len, float wid, float soft) {
    float z = dot(d, dir);
    if (z < 0.08) { return 0.0; }
    float3 side = normalize(cross(up, dir));
    float x = dot(d, side) / z;
    float y = dot(d, up) / z;
    float dx = max(abs(x) - len, 0.0);
    float dy = max(abs(y) - wid, 0.0);
    return exp(-(dx * dx + dy * dy) * soft);
}

float3 env(float3 d, float t) {
    float up = smoothstep(-0.9, 1.0, d.y);
    float3 sky = mix(float3(0.14, 0.145, 0.16), float3(0.82, 0.85, 0.92), up * 0.55 + up * up * 0.45);
    float sway = sin(t * 0.45) * 0.35;
    float3 a = normalize(float3(-0.45 + sway, 0.72, 0.62));
    float3 b = normalize(float3(0.78, -0.28 + sway * 0.4, 0.56));
    float3 c = normalize(float3(0.10, 0.96, -0.25));
    float s1 = bank(d, a, normalize(float3(0.62, 0.55, 0.0)), 0.95, 0.055, 26.0);
    float s2 = bank(d, b, normalize(float3(-0.5, 0.7, 0.0)), 0.70, 0.05, 34.0);
    float s3 = bank(d, c, normalize(float3(1.0, 0.0, 0.0)), 0.6, 0.35, 6.0);
    return sky + float3(1.0, 0.97, 0.92) * s1 * 9.5 + float3(1.0, 0.86, 0.70) * s2 * 4.4 + float3(0.72, 0.80, 0.95) * s3 * 1.7;
}

float3 metalShade(float3 n, float3 rd, float3 tint, float rough, float t) {
    float3 r = reflect(rd, n);
    float3 sharp = env(r, t);
    float3 wide = env(normalize(r + float3(0.22, 0.30, 0.0)), t) + env(normalize(r - float3(0.24, 0.18, 0.0)), t);
    float3 refl = mix(sharp, wide * 0.5, clamp(rough * 1.6, 0.0, 1.0));
    float fres = pow(1.0 - max(dot(n, -rd), 0.0), 5.0);
    return tint * refl * 1.15 + float3(fres) * 0.22;
}

float3 dull(float3 c) {
    float g = dot(c, float3(0.30, 0.59, 0.11));
    return mix(c, float3(g), 0.45) * 0.40;
}

float3 matteShade(float3 n, float3 tint) {
    float3 l = normalize(float3(0.34, 0.78, 0.52));
    float d = max(dot(n, l), 0.0) * 0.74 + 0.30;
    float sheen = pow(max(dot(reflect(float3(0.0, 0.0, -1.0), n), l), 0.0), 16.0) * 0.18;
    float rim = pow(1.0 - abs(n.z), 3.0) * 0.13;
    return tint * d + float3(sheen + rim * 0.5);
}

half4 main(float2 fc) {
    float2 uv = (fc - 0.5 * uSize) / (0.5 * min(uSize.x, uSize.y));
    uv.y = -uv.y;
    float3 ro = float3(0.0, 0.0, 3.4);
    float3 rd = normalize(float3(uv * 0.405, -1.0));
    float ca = cos(-uAngle); float sa = sin(-uAngle);
    float ct = cos(-uTilt); float st = sin(-uTilt);
    float3x3 toObj = float3x3(ca, 0.0, -sa, 0.0, 1.0, 0.0, sa, 0.0, ca) * float3x3(1.0, 0.0, 0.0, 0.0, ct, st, 0.0, -st, ct);
    float3 o = toObj * ro;
    float3 d = toObj * rd;

    float tHit = 2.0;
    float tNear = 2.0;
    float nearD = 1.0;
    float hit = 0.0;
    for (int i = 0; i < 80; i++) {
        float3 p = o + d * tHit;
        float dist = mapMedal(p);
        if (dist < nearD) { nearD = dist; tNear = tHit; }
        if (dist < 0.0008) { hit = 1.0; break; }
        tHit += max(dist, 0.0015);
        if (tHit > 5.2) { break; }
    }
    float px = 2.0 / min(uSize.x, uSize.y) * 1.35;
    float cover = hit > 0.5 ? 1.0 : 1.0 - smoothstep(0.0, px, nearD);
    if (cover < 0.004) { return half4(0.0); }
    if (hit < 0.5) { tHit = tNear; }

    float3 p = o + d * tHit;
    float3 n = normalAt(p);
    float t = uTime;

    float dPlate = outline2d(p.xy, R_PLATE);
    float dStep = outline2d(p.xy, R_STEP);
    bool onPlate = dPlate < -0.02 && p.z > 0.16;
    bool onGem = uGem > 0.5 && dPlate > -0.05 && dStep < 0.0 && p.z > 0.12;

    float3 tint = uBase;
    float rough = 0.28;
    if (dStep > 0.0) { tint = uLip; rough = 0.20; }
    if (!onPlate && uGem < 0.5 && p.z > 0.15 && dStep < 0.0) { tint = uLip; rough = 0.18; }

    if (onPlate) {
        float ink = iconAt(p.xy);
        float shade = clamp(p.y / (R_PLATE * 1.35) * 0.5 + 0.5, 0.0, 1.0);
        tint = mix(uPlateLow, uPlateTop, shade) * 1.14;
        rough = 0.19;
        if (ink > 0.5) { tint = uInk; rough = 0.45; }
        float e = 0.006;
        float2 g = float2(iconAt(p.xy + float2(e, 0.0)) - iconAt(p.xy - float2(e, 0.0)),
                          iconAt(p.xy + float2(0.0, e)) - iconAt(p.xy - float2(0.0, e)));
        n = normalize(n + float3(-g * 0.55, 0.0));
    }

    if (onGem) {
        float ang = atan(p.y, p.x);
        float seg = 30.0;
        float k = floor(ang / (6.2831853 / seg));
        float odd = mod(k, 2.0) * 2.0 - 1.0;
        float2 dr = normalize(p.xy + float2(0.00001));
        float2 tang = float2(-dr.y, dr.x);
        n = normalize(n + float3(dr * 0.42 * odd + tang * 0.30 * odd, 0.0));
        tint = uGemColor;
        rough = 0.05;
    }

    float ao = 1.0;
    ao *= mix(0.62, 1.0, smoothstep(0.0, 0.055, abs(dPlate)));
    ao *= mix(0.70, 1.0, smoothstep(0.0, 0.05, abs(dStep)));

    if (p.z < Z_BACK + 0.02) {
        float dInner = outline2d(p.xy, R_STEP - 0.05);
        tint = dInner < 0.0 ? uBase : uLip;
        rough = dInner < 0.0 ? 0.30 : 0.20;
        ao *= mix(0.74, 1.0, smoothstep(0.0, 0.05, abs(dInner)));
        float mark = backAt(p.xy);
        if (mark > 0.5) { tint = mix(tint, uInk, 0.86); rough = 0.40; }
        float e = 0.0055;
        float2 g = float2(backAt(p.xy + float2(e, 0.0)) - backAt(p.xy - float2(e, 0.0)),
                          backAt(p.xy + float2(0.0, e)) - backAt(p.xy - float2(0.0, e)));
        n = normalize(n + float3(g * 0.5, 0.0));
    }

    float3 col = uLocked > 0.5
        ? matteShade(n, dull(onGem ? uGemColor : uBase)) * ao
        : metalShade(n, normalize(d), tint, rough, t) * ao * 1.16;

    col = col / (col + float3(0.82));
    col = pow(col, float3(1.0 / 2.2));
    col += (fract(sin(dot(fc, float2(12.9898, 78.233))) * 43758.5453) - 0.5) / 255.0;
    return half4(half3(col * cover), half(cover));
}
"""
