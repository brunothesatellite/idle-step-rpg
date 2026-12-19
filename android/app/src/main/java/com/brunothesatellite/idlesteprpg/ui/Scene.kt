package com.brunothesatellite.idlesteprpg.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.brunothesatellite.idlesteprpg.BuildConfig
import com.brunothesatellite.idlesteprpg.R
import com.brunothesatellite.idlesteprpg.audio.SoundFx
import com.brunothesatellite.idlesteprpg.engine.BIOMES
import com.brunothesatellite.idlesteprpg.engine.Buff
import com.brunothesatellite.idlesteprpg.engine.GATE_METERS
import com.brunothesatellite.idlesteprpg.engine.FightData
import com.brunothesatellite.idlesteprpg.engine.GameEngine
import com.brunothesatellite.idlesteprpg.engine.GameState
import com.brunothesatellite.idlesteprpg.engine.HitEvent
import com.brunothesatellite.idlesteprpg.engine.Item
import com.brunothesatellite.idlesteprpg.engine.STEPS_PER_METER
import com.brunothesatellite.idlesteprpg.engine.biomeFor
import com.brunothesatellite.idlesteprpg.engine.biomeKeyFor
import com.brunothesatellite.idlesteprpg.engine.bossFor
import com.brunothesatellite.idlesteprpg.engine.chestRemainingMs
import com.brunothesatellite.idlesteprpg.engine.equipped
import com.brunothesatellite.idlesteprpg.engine.formatRemaining
import com.brunothesatellite.idlesteprpg.engine.milestoneBonus
import com.brunothesatellite.idlesteprpg.engine.mobPoolFor
import com.brunothesatellite.idlesteprpg.engine.statsOf
import com.brunothesatellite.idlesteprpg.engine.tierIndex
import com.brunothesatellite.idlesteprpg.engine.tierName
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import com.brunothesatellite.idlesteprpg.engine.Balance
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class BiomePalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val wallTint: Color,
    val torch: Color,
    val torchLight: Color,
    val torchDeep: Color,
    val floorTop: Color,
    val floorBottom: Color,
    val groundEdge: Color,
    val groundEdgeDeep: Color,
    val groundLine: Color,
    val ambient: Color,
    val ambientCount: Int
)

internal data class BiomeVisuals(
    val walls: List<String>,
    val floors: List<String>,
    val statues: List<String>,
    val props: List<String>,
    val weather: String,
    val gate: String,
    val fireClouds: Boolean = false
)

private val EXTENSION_VISUAL_BASE: Map<String, String> = run {
    val bases = listOf("crypts", "catacombs", "ash", "forge", "peaks", "woods", "abyss", "throne")
    BIOMES.drop(8).associate { it.key to bases[(it.key.hashCode() and Int.MAX_VALUE) % bases.size] }
}

private val EXTENSION_PALETTES: Map<String, BiomePalette> = mapOf(
    "marais_putride" to BiomePalette(
        top = Color(0xFF050805), mid = Color(0xFF0c130c), bottom = Color(0xFF040604),
        wallTint = Color(0xFF3a583b),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0f0901), floorBottom = Color(0xFF060300),
        groundEdge = Color(0xFF1f3020), groundEdgeDeep = Color(0xFF111a11), groundLine = Color(0xFF2b422c),
        ambient = Color(0xFF4e764f), ambientCount = 14
    ),
    "hauts_fonds" to BiomePalette(
        top = Color(0xFF100d0a), mid = Color(0xFF241e17), bottom = Color(0xFF0b0907),
        wallTint = Color(0xFFa58a6c),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF2b2214), floorBottom = Color(0xFF110d08),
        groundEdge = Color(0xFF5a4b3b), groundEdgeDeep = Color(0xFF312920), groundLine = Color(0xFF7b6751),
        ambient = Color(0xFFdeba91), ambientCount = 14
    ),
    "nid_de_serpents" to BiomePalette(
        top = Color(0xFF060702), mid = Color(0xFF0e1004), bottom = Color(0xFF040501),
        wallTint = Color(0xFF404c14),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF060d05), floorBottom = Color(0xFF020502),
        groundEdge = Color(0xFF23290b), groundEdgeDeep = Color(0xFF131606), groundLine = Color(0xFF30390f),
        ambient = Color(0xFF56661b), ambientCount = 14
    ),
    "nid_d_araignees" to BiomePalette(
        top = Color(0xFF090600), mid = Color(0xFF140d00), bottom = Color(0xFF060400),
        wallTint = Color(0xFF5b3f00),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF231807), floorBottom = Color(0xFF0e0903),
        groundEdge = Color(0xFF322200), groundEdgeDeep = Color(0xFF1b1200), groundLine = Color(0xFF442f00),
        ambient = Color(0xFF7a5500), ambientCount = 14
    ),
    "fosses_de_vase" to BiomePalette(
        top = Color(0xFF080e08), mid = Color(0xFF122012), bottom = Color(0xFF050a05),
        wallTint = Color(0xFF529554),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000d02), floorBottom = Color(0xFF000500),
        groundEdge = Color(0xFF2d512e), groundEdgeDeep = Color(0xFF182c19), groundLine = Color(0xFF3d6f3f),
        ambient = Color(0xFF6ec971), ambientCount = 14
    ),
    "cavernes_fongiques" to BiomePalette(
        top = Color(0xFF0a0a05), mid = Color(0xFF17170b), bottom = Color(0xFF070703),
        wallTint = Color(0xFF6c6c36),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000700), floorBottom = Color(0xFF000300),
        groundEdge = Color(0xFF3b3b1d), groundEdgeDeep = Color(0xFF202010), groundLine = Color(0xFF515128),
        ambient = Color(0xFF919148), ambientCount = 14
    ),
    "ruche" to BiomePalette(
        top = Color(0xFF0e0c04), mid = Color(0xFF201a09), bottom = Color(0xFF0a0802),
        wallTint = Color(0xFF947929),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF140900), floorBottom = Color(0xFF080300),
        groundEdge = Color(0xFF514216), groundEdgeDeep = Color(0xFF2c240c), groundLine = Color(0xFF6f5a1e),
        ambient = Color(0xFFc7a337), ambientCount = 14
    ),
    "jungle_de_lianes" to BiomePalette(
        top = Color(0xFF0a0a0a), mid = Color(0xFF161616), bottom = Color(0xFF070707),
        wallTint = Color(0xFF646464),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF060606), floorBottom = Color(0xFF020202),
        groundEdge = Color(0xFF373737), groundEdgeDeep = Color(0xFF1e1e1e), groundLine = Color(0xFF4b4b4b),
        ambient = Color(0xFF878787), ambientCount = 14
    ),
    "ossuaire" to BiomePalette(
        top = Color(0xFF0a0a0a), mid = Color(0xFF171717), bottom = Color(0xFF070707),
        wallTint = Color(0xFF6a6a6a),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000a0a), floorBottom = Color(0xFF000404),
        groundEdge = Color(0xFF3a3a3a), groundEdgeDeep = Color(0xFF1f1f1f), groundLine = Color(0xFF4f4f4f),
        ambient = Color(0xFF8f8f8f), ambientCount = 14
    ),
    "cathedrale_des_marees" to BiomePalette(
        top = Color(0xFF100f0b), mid = Color(0xFF232119), bottom = Color(0xFF0b0a08),
        wallTint = Color(0xFFa19a76),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF020701), floorBottom = Color(0xFF000300),
        groundEdge = Color(0xFF585440), groundEdgeDeep = Color(0xFF302e23), groundLine = Color(0xFF787358),
        ambient = Color(0xFFd9cf9f), ambientCount = 14
    ),
    "glaciers" to BiomePalette(
        top = Color(0xFF02070d), mid = Color(0xFF050f1d), bottom = Color(0xFF010509),
        wallTint = Color(0xFF194885),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF081117), floorBottom = Color(0xFF030609),
        groundEdge = Color(0xFF0d2749), groundEdgeDeep = Color(0xFF071527), groundLine = Color(0xFF123663),
        ambient = Color(0xFF2161b3), ambientCount = 14
    ),
    "volcan" to BiomePalette(
        top = Color(0xFF0c0000), mid = Color(0xFF1b0000), bottom = Color(0xFF080000),
        wallTint = Color(0xFF7b0000),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF220100), floorBottom = Color(0xFF0d0000),
        groundEdge = Color(0xFF430000), groundEdgeDeep = Color(0xFF240000), groundLine = Color(0xFF5c0000),
        ambient = Color(0xFFa60000), ambientCount = 14
    ),
    "cavernes_de_cristal" to BiomePalette(
        top = Color(0xFF000f0f), mid = Color(0xFF012121), bottom = Color(0xFF000a0a),
        wallTint = Color(0xFF069898),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000707), floorBottom = Color(0xFF000202),
        groundEdge = Color(0xFF035353), groundEdgeDeep = Color(0xFF012d2d), groundLine = Color(0xFF047272),
        ambient = Color(0xFF08cdcd), ambientCount = 14
    ),
    "mechanopolis" to BiomePalette(
        top = Color(0xFF050404), mid = Color(0xFF0c0909), bottom = Color(0xFF030302),
        wallTint = Color(0xFF372b2a),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF040505), floorBottom = Color(0xFF010202),
        groundEdge = Color(0xFF1e1717), groundEdgeDeep = Color(0xFF100c0c), groundLine = Color(0xFF29201f),
        ambient = Color(0xFF4a3a38), ambientCount = 14
    ),
    "laboratoire_interdit" to BiomePalette(
        top = Color(0xFF0d0603), mid = Color(0xFF1d0f06), bottom = Color(0xFF090402),
        wallTint = Color(0xFF84451f),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF060606), floorBottom = Color(0xFF020202),
        groundEdge = Color(0xFF482511), groundEdgeDeep = Color(0xFF271409), groundLine = Color(0xFF633317),
        ambient = Color(0xFFb25d29), ambientCount = 14
    ),
    "coffres_forts" to BiomePalette(
        top = Color(0xFF0e0700), mid = Color(0xFF1e0f00), bottom = Color(0xFF090400),
        wallTint = Color(0xFF8c4700),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF05060e), floorBottom = Color(0xFF020205),
        groundEdge = Color(0xFF4d2700), groundEdgeDeep = Color(0xFF2a1500), groundLine = Color(0xFF693500),
        ambient = Color(0xFFbd5f00), ambientCount = 14
    ),
    "tombes_royales" to BiomePalette(
        top = Color(0xFF0c0900), mid = Color(0xFF1b1400), bottom = Color(0xFF080600),
        wallTint = Color(0xFF7e5f00),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF060606), floorBottom = Color(0xFF020202),
        groundEdge = Color(0xFF453400), groundEdgeDeep = Color(0xFF251c00), groundLine = Color(0xFF5e4700),
        ambient = Color(0xFFaa8000), ambientCount = 14
    ),
    "desert_de_verre" to BiomePalette(
        top = Color(0xFF120f06), mid = Color(0xFF28220d), bottom = Color(0xFF0d0a04),
        wallTint = Color(0xFFba9c3e),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF2b2214), floorBottom = Color(0xFF110d08),
        groundEdge = Color(0xFF665522), groundEdgeDeep = Color(0xFF372e12), groundLine = Color(0xFF8b752e),
        ambient = Color(0xFFfbd253), ambientCount = 14
    ),
    "cite_celeste" to BiomePalette(
        top = Color(0xFF0a0e0e), mid = Color(0xFF172020), bottom = Color(0xFF070a0a),
        wallTint = Color(0xFF6d9394),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF3a3331), floorBottom = Color(0xFF171413),
        groundEdge = Color(0xFF3b5051), groundEdgeDeep = Color(0xFF202c2c), groundLine = Color(0xFF516e6f),
        ambient = Color(0xFF93c6c7), ambientCount = 14
    ),
    "ziggurat" to BiomePalette(
        top = Color(0xFF060606), mid = Color(0xFF0f0f0f), bottom = Color(0xFF040404),
        wallTint = Color(0xFF454545),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF020701), floorBottom = Color(0xFF000300),
        groundEdge = Color(0xFF252525), groundEdgeDeep = Color(0xFF141414), groundLine = Color(0xFF333333),
        ambient = Color(0xFF5d5d5d), ambientCount = 14
    ),
    "dis_cite_de_fer" to BiomePalette(
        top = Color(0xFF0f0b07), mid = Color(0xFF221910), bottom = Color(0xFF0b0805),
        wallTint = Color(0xFF9f7449),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF070000), floorBottom = Color(0xFF030000),
        groundEdge = Color(0xFF573f28), groundEdgeDeep = Color(0xFF2f2215), groundLine = Color(0xFF775736),
        ambient = Color(0xFFd69c62), ambientCount = 14
    ),
    "gehenna" to BiomePalette(
        top = Color(0xFF0c0000), mid = Color(0xFF1b0000), bottom = Color(0xFF080000),
        wallTint = Color(0xFF7b0000),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF220100), floorBottom = Color(0xFF0d0000),
        groundEdge = Color(0xFF430000), groundEdgeDeep = Color(0xFF240000), groundLine = Color(0xFF5c0000),
        ambient = Color(0xFFa60000), ambientCount = 14
    ),
    "cocytus" to BiomePalette(
        top = Color(0xFF020d0d), mid = Color(0xFF061e1e), bottom = Color(0xFF020909),
        wallTint = Color(0xFF1d8989),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF080b1b), floorBottom = Color(0xFF03040a),
        groundEdge = Color(0xFF0f4b4b), groundEdgeDeep = Color(0xFF082929), groundLine = Color(0xFF156666),
        ambient = Color(0xFF27b8b8), ambientCount = 14
    ),
    "tartarus" to BiomePalette(
        top = Color(0xFF040403), mid = Color(0xFF090907), bottom = Color(0xFF030302),
        wallTint = Color(0xFF2c2c21),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF090000), floorBottom = Color(0xFF030000),
        groundEdge = Color(0xFF181812), groundEdgeDeep = Color(0xFF0d0d09), groundLine = Color(0xFF212118),
        ambient = Color(0xFF3b3b2c), ambientCount = 14
    ),
    "pandemonium" to BiomePalette(
        top = Color(0xFF080000), mid = Color(0xFF110000), bottom = Color(0xFF050000),
        wallTint = Color(0xFF500000),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0f0505), floorBottom = Color(0xFF060202),
        groundEdge = Color(0xFF2c0000), groundEdgeDeep = Color(0xFF180000), groundLine = Color(0xFF3c0000),
        ambient = Color(0xFF6c0000), ambientCount = 14
    ),
    "chair_et_nerfs" to BiomePalette(
        top = Color(0xFF17110d), mid = Color(0xFF33251d), bottom = Color(0xFF100c09),
        wallTint = Color(0xFFeaac85),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF090100), floorBottom = Color(0xFF030000),
        groundEdge = Color(0xFF805e49), groundEdgeDeep = Color(0xFF463327), groundLine = Color(0xFFaf8163),
        ambient = Color(0xFFffe8b3), ambientCount = 14
    ),
    "braise_eternelle" to BiomePalette(
        top = Color(0xFF060402), mid = Color(0xFF0e0a05), bottom = Color(0xFF040301),
        wallTint = Color(0xFF442f18),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF220100), floorBottom = Color(0xFF0d0000),
        groundEdge = Color(0xFF25190d), groundEdgeDeep = Color(0xFF140e07), groundLine = Color(0xFF332312),
        ambient = Color(0xFF5b3f20), ambientCount = 14
    ),
    "trone_brise" to BiomePalette(
        top = Color(0xFF01010b), mid = Color(0xFF020219), bottom = Color(0xFF000008),
        wallTint = Color(0xFF0c0c74),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0c0706), floorBottom = Color(0xFF040302),
        groundEdge = Color(0xFF06063f), groundEdgeDeep = Color(0xFF030322), groundLine = Color(0xFF090957),
        ambient = Color(0xFF10109c), ambientCount = 14
    ),
    "palais_des_miroirs" to BiomePalette(
        top = Color(0xFF141414), mid = Color(0xFF2c2c2c), bottom = Color(0xFF0e0e0e),
        wallTint = Color(0xFFc8c8c8),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0b0606), floorBottom = Color(0xFF040202),
        groundEdge = Color(0xFF6e6e6e), groundEdgeDeep = Color(0xFF3c3c3c), groundLine = Color(0xFF969696),
        ambient = Color(0xFFffffff), ambientCount = 14
    ),
    "reve_fievreux" to BiomePalette(
        top = Color(0xFF010a0a), mid = Color(0xFF041616), bottom = Color(0xFF010707),
        wallTint = Color(0xFF136868),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0b0606), floorBottom = Color(0xFF040202),
        groundEdge = Color(0xFF0a3939), groundEdgeDeep = Color(0xFF051f1f), groundLine = Color(0xFF0e4e4e),
        ambient = Color(0xFF198c8c), ambientCount = 14
    ),
    "horloge_de_sable" to BiomePalette(
        top = Color(0xFF0e0f10), mid = Color(0xFF202224), bottom = Color(0xFF0a0a0b),
        wallTint = Color(0xFF939ca4),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF2b2214), floorBottom = Color(0xFF110d08),
        groundEdge = Color(0xFF50555a), groundEdgeDeep = Color(0xFF2c2e31), groundLine = Color(0xFF6e757b),
        ambient = Color(0xFFc6d2dd), ambientCount = 14
    ),
    "cite_de_cuivre" to BiomePalette(
        top = Color(0xFF000606), mid = Color(0xFF000d0d), bottom = Color(0xFF000404),
        wallTint = Color(0xFF003d3d),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF020701), floorBottom = Color(0xFF000300),
        groundEdge = Color(0xFF002121), groundEdgeDeep = Color(0xFF001212), groundLine = Color(0xFF002d2d),
        ambient = Color(0xFF005252), ambientCount = 14
    ),
    "vide" to BiomePalette(
        top = Color(0xFF080808), mid = Color(0xFF131313), bottom = Color(0xFF060606),
        wallTint = Color(0xFF595959),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF020707), floorBottom = Color(0xFF000202),
        groundEdge = Color(0xFF303030), groundEdgeDeep = Color(0xFF1a1a1a), groundLine = Color(0xFF424242),
        ambient = Color(0xFF787878), ambientCount = 14
    ),
    "foret_petrifiee" to BiomePalette(
        top = Color(0xFF090600), mid = Color(0xFF140d00), bottom = Color(0xFF060400),
        wallTint = Color(0xFF5b3f00),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000700), floorBottom = Color(0xFF000300),
        groundEdge = Color(0xFF322200), groundEdgeDeep = Color(0xFF1b1200), groundLine = Color(0xFF442f00),
        ambient = Color(0xFF7a5500), ambientCount = 14
    ),
    "jardin_d_os" to BiomePalette(
        top = Color(0xFF070502), mid = Color(0xFF100b05), bottom = Color(0xFF050301),
        wallTint = Color(0xFF4d3419),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF000a0a), floorBottom = Color(0xFF000404),
        groundEdge = Color(0xFF2a1c0d), groundEdgeDeep = Color(0xFF170f07), groundLine = Color(0xFF392712),
        ambient = Color(0xFF674621), ambientCount = 14
    ),
    "necropole_de_sel" to BiomePalette(
        top = Color(0xFF120f06), mid = Color(0xFF28220d), bottom = Color(0xFF0d0a04),
        wallTint = Color(0xFFba9c3e),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF2b2214), floorBottom = Color(0xFF110d08),
        groundEdge = Color(0xFF665522), groundEdgeDeep = Color(0xFF372e12), groundLine = Color(0xFF8b752e),
        ambient = Color(0xFFfbd253), ambientCount = 14
    ),
    "bibliotheque_noyee" to BiomePalette(
        top = Color(0xFF100f0b), mid = Color(0xFF232119), bottom = Color(0xFF0b0a08),
        wallTint = Color(0xFFa19a76),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0c0706), floorBottom = Color(0xFF040302),
        groundEdge = Color(0xFF585440), groundEdgeDeep = Color(0xFF302e23), groundLine = Color(0xFF787358),
        ambient = Color(0xFFd9cf9f), ambientCount = 14
    ),
    "noyau_abyssal" to BiomePalette(
        top = Color(0xFF020606), mid = Color(0xFF060d0d), bottom = Color(0xFF010404),
        wallTint = Color(0xFF1c3c3c),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF020505), floorBottom = Color(0xFF000202),
        groundEdge = Color(0xFF0f2121), groundEdgeDeep = Color(0xFF081212), groundLine = Color(0xFF152d2d),
        ambient = Color(0xFF255151), ambientCount = 14
    ),
    "cathedrale_de_cendre" to BiomePalette(
        top = Color(0xFF100f0b), mid = Color(0xFF232119), bottom = Color(0xFF0b0a08),
        wallTint = Color(0xFFa19a76),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF0b0a0a), floorBottom = Color(0xFF040404),
        groundEdge = Color(0xFF585440), groundEdgeDeep = Color(0xFF302e23), groundLine = Color(0xFF787358),
        ambient = Color(0xFFd9cf9f), ambientCount = 14
    ),
    "trone_de_l_ultra" to BiomePalette(
        top = Color(0xFF0d0d0d), mid = Color(0xFF1d1d1d), bottom = Color(0xFF090909),
        wallTint = Color(0xFF878787),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF352e2d), floorBottom = Color(0xFF151212),
        groundEdge = Color(0xFF4a4a4a), groundEdgeDeep = Color(0xFF282828), groundLine = Color(0xFF656565),
        ambient = Color(0xFFb6b6b6), ambientCount = 14
    ),
    "throne_marches" to BiomePalette(
        top = Color(0xFF120508), mid = Color(0xFF2c0c0d), bottom = Color(0xFF090304),
        wallTint = Color(0xFF8a3a24),
        torch = Color(0xFFFF7A3D), torchLight = Color(0xFFFFC27A), torchDeep = Color(0xFF6B2410),
        floorTop = Color(0xFF2a1210), floorBottom = Color(0xFF0b0405),
        groundEdge = Color(0xFF7a3a26), groundEdgeDeep = Color(0xFF3e1a12), groundLine = Color(0xFFB45E3A),
        ambient = Color(0xFFFFA36A), ambientCount = 46
    ),
    "throne_echoes" to BiomePalette(
        top = Color(0xFF08060b), mid = Color(0xFF180a18), bottom = Color(0xFF050308),
        wallTint = Color(0xFF6a2a52),
        torch = Color(0xFFC34D7A), torchLight = Color(0xFFFFB8D4), torchDeep = Color(0xFF51142f),
        floorTop = Color(0xFF1c0d1a), floorBottom = Color(0xFF070309),
        groundEdge = Color(0xFF62304c), groundEdgeDeep = Color(0xFF301526), groundLine = Color(0xFF9E527a),
        ambient = Color(0xFFE19AC0), ambientCount = 40
    ),
    "throne_seuil" to BiomePalette(
        top = Color(0xFF0b090b), mid = Color(0xFF1d1716), bottom = Color(0xFF070507),
        wallTint = Color(0xFFBBA57A),
        torch = Color(0xFFFFE0A8), torchLight = Color(0xFFFFF3D2), torchDeep = Color(0xFF8A6A2E),
        floorTop = Color(0xFF241d18), floorBottom = Color(0xFF0a0706),
        groundEdge = Color(0xFF8a7550), groundEdgeDeep = Color(0xFF463a28), groundLine = Color(0xFFCBB27E),
        ambient = Color(0xFFFFF0C8), ambientCount = 34
    )
)

internal fun biomePalette(key: String): BiomePalette =
    EXTENSION_PALETTES[key] ?: biomePaletteBase(EXTENSION_VISUAL_BASE[key] ?: key)

/** Clé de décor : distingue les trois actes du Trône sans changer la clé de biome. */
internal fun sceneKeyFor(floor: Int, biomeKey: String): String = when {
    biomeKey == "throne" && floor in 71..80 -> "throne_marches"
    biomeKey == "throne" && floor in 81..90 -> "throne_echoes"
    biomeKey == "throne" && floor in 91..100 -> "throne_seuil"
    else -> biomeKey
}

private fun biomePaletteBase(key: String): BiomePalette = when (key) {
    "crypts" -> BiomePalette(
        top = Color(0xFF07050C), mid = Color(0xFF151022), bottom = Color(0xFF09060F),
        wallTint = Color(0xFF3A2C4C),
        torch = Color(0xFFFF9448), torchLight = Color(0xFFFFD479), torchDeep = Color(0xFF8F2D19),
        floorTop = Color(0xFF17101D), floorBottom = Color(0xFF08050C),
        groundEdge = Color(0xFF4A3C56), groundEdgeDeep = Color(0xFF2A2035), groundLine = Color(0xFF6A5678),
        ambient = Color(0xFFB09AC8), ambientCount = 14
    )
    "catacombs" -> BiomePalette(
        top = Color(0xFF03090A), mid = Color(0xFF0B1A18), bottom = Color(0xFF050D0C),
        wallTint = Color(0xFF23524A),
        torch = Color(0xFF5FD8B0), torchLight = Color(0xFFB8F5D9), torchDeep = Color(0xFF1B6B52),
        floorTop = Color(0xFF10201D), floorBottom = Color(0xFF050C0A),
        groundEdge = Color(0xFF2F5A50), groundEdgeDeep = Color(0xFF17332D), groundLine = Color(0xFF4E8A7A),
        ambient = Color(0xFF8EE8C6), ambientCount = 22
    )
    "ash" -> BiomePalette(
        top = Color(0xFF0C0705), mid = Color(0xFF221410), bottom = Color(0xFF0A0605),
        wallTint = Color(0xFF6B3A22),
        torch = Color(0xFFFF7A3D), torchLight = Color(0xFFFFC27A), torchDeep = Color(0xFF6B2410),
        floorTop = Color(0xFF241713), floorBottom = Color(0xFF0B0706),
        groundEdge = Color(0xFF6A3F2C), groundEdgeDeep = Color(0xFF3A2118), groundLine = Color(0xFF9A5B3C),
        ambient = Color(0xFFFFB07A), ambientCount = 34
    )
    "forge" -> BiomePalette(
        top = Color(0xFF05080F), mid = Color(0xFF111C2E), bottom = Color(0xFF04060A),
        wallTint = Color(0xFF2E4A6B),
        torch = Color(0xFF6FA8FF), torchLight = Color(0xFFB8D8FF), torchDeep = Color(0xFF25406B),
        floorTop = Color(0xFF131C2A), floorBottom = Color(0xFF05070C),
        groundEdge = Color(0xFF3A5470), groundEdgeDeep = Color(0xFF1C2C40), groundLine = Color(0xFF5C82A8),
        ambient = Color(0xFF8FC4FF), ambientCount = 26
    )
    "peaks" -> BiomePalette(
        top = Color(0xFF060B14), mid = Color(0xFF12253A), bottom = Color(0xFF050910),
        wallTint = Color(0xFF5C7A99),
        torch = Color(0xFFB9E6FF), torchLight = Color(0xFFF0FBFF), torchDeep = Color(0xFF48708A),
        floorTop = Color(0xFF162534), floorBottom = Color(0xFF060A10),
        groundEdge = Color(0xFF6B8299), groundEdgeDeep = Color(0xFF354556), groundLine = Color(0xFFB9D9F0),
        ambient = Color(0xFFE4F3FF), ambientCount = 60
    )
    "woods" -> BiomePalette(
        top = Color(0xFF08100A), mid = Color(0xFF1A2A16), bottom = Color(0xFF070C06),
        wallTint = Color(0xFF4A6B2E),
        torch = Color(0xFFFFC65C), torchLight = Color(0xFFFFE6A0), torchDeep = Color(0xFF8A5A1A),
        floorTop = Color(0xFF1B2712), floorBottom = Color(0xFF080D06),
        groundEdge = Color(0xFF4E6A32), groundEdgeDeep = Color(0xFF283A18), groundLine = Color(0xFF8AA85A),
        ambient = Color(0xFFC8E890), ambientCount = 34
    )
    "abyss" -> BiomePalette(
        top = Color(0xFF060A08), mid = Color(0xFF142418), bottom = Color(0xFF050806),
        wallTint = Color(0xFF3E6B4A),
        torch = Color(0xFF8CFFB0), torchLight = Color(0xFFD8FFE0), torchDeep = Color(0xFF2A6B44),
        floorTop = Color(0xFF122018), floorBottom = Color(0xFF050A07),
        groundEdge = Color(0xFF3E6B4A), groundEdgeDeep = Color(0xFF1E3A28), groundLine = Color(0xFF7ABF8A),
        ambient = Color(0xFF9CFFBE), ambientCount = 46
    )
    else -> BiomePalette(
        top = Color(0xFF120408), mid = Color(0xFF2A0A12), bottom = Color(0xFF0A0205),
        wallTint = Color(0xFF6B2230),
        torch = Color(0xFFFF5C5C), torchLight = Color(0xFFFFC0B0), torchDeep = Color(0xFF8A1A22),
        floorTop = Color(0xFF241016), floorBottom = Color(0xFF0A0306),
        groundEdge = Color(0xFF6B2230), groundEdgeDeep = Color(0xFF3A121A), groundLine = Color(0xFFB05060),
        ambient = Color(0xFFFF9C8A), ambientCount = 52
    )
}

private val EXTENSION_VISUALS: Map<String, BiomeVisuals> = mapOf(
    "marais_putride" to BiomeVisuals(
        walls = listOf("env/ext_marais_putride_w0.png", "env/ext_marais_putride_w1.png"),
        floors = listOf("env/ext_marais_putride_f0.png", "env/ext_marais_putride_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_marais_putride_p0.png", "env/ext_marais_putride_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "hauts_fonds" to BiomeVisuals(
        walls = listOf("env/ext_hauts_fonds_w0.png", "env/ext_hauts_fonds_w1.png"),
        floors = listOf("env/ext_hauts_fonds_f0.png", "env/ext_hauts_fonds_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_hauts_fonds_p0.png", "env/ext_hauts_fonds_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "nid_de_serpents" to BiomeVisuals(
        walls = listOf("env/ext_nid_de_serpents_w0.png", "env/ext_nid_de_serpents_w1.png"),
        floors = listOf("env/ext_nid_de_serpents_f0.png", "env/ext_nid_de_serpents_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_nid_de_serpents_p0.png", "env/ext_nid_de_serpents_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "nid_d_araignees" to BiomeVisuals(
        walls = listOf("env/ext_nid_d_araignees_w0.png", "env/ext_nid_d_araignees_w1.png"),
        floors = listOf("env/ext_nid_d_araignees_f0.png", "env/ext_nid_d_araignees_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_nid_d_araignees_p0.png", "env/ext_nid_d_araignees_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "fosses_de_vase" to BiomeVisuals(
        walls = listOf("env/ext_fosses_de_vase_w0.png", "env/ext_fosses_de_vase_w1.png"),
        floors = listOf("env/ext_fosses_de_vase_f0.png", "env/ext_fosses_de_vase_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_fosses_de_vase_p0.png", "env/ext_fosses_de_vase_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "cavernes_fongiques" to BiomeVisuals(
        walls = listOf("env/ext_cavernes_fongiques_w0.png", "env/ext_cavernes_fongiques_w1.png"),
        floors = listOf("env/ext_cavernes_fongiques_f0.png", "env/ext_cavernes_fongiques_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_cavernes_fongiques_p0.png", "env/ext_cavernes_fongiques_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "ruche" to BiomeVisuals(
        walls = listOf("env/ext_ruche_w0.png", "env/ext_ruche_w1.png"),
        floors = listOf("env/ext_ruche_f0.png", "env/ext_ruche_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_ruche_p0.png", "env/ext_ruche_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "jungle_de_lianes" to BiomeVisuals(
        walls = listOf("env/ext_jungle_de_lianes_w0.png", "env/ext_jungle_de_lianes_w1.png"),
        floors = listOf("env/ext_jungle_de_lianes_f0.png", "env/ext_jungle_de_lianes_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_jungle_de_lianes_p0.png", "env/ext_jungle_de_lianes_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "ossuaire" to BiomeVisuals(
        walls = listOf("env/ext_ossuaire_w0.png", "env/ext_ossuaire_w1.png"),
        floors = listOf("env/ext_ossuaire_f0.png", "env/ext_ossuaire_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_ossuaire_p0.png", "env/ext_ossuaire_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "cathedrale_des_marees" to BiomeVisuals(
        walls = listOf("env/ext_cathedrale_des_marees_w0.png", "env/ext_cathedrale_des_marees_w1.png"),
        floors = listOf("env/ext_cathedrale_des_marees_f0.png", "env/ext_cathedrale_des_marees_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_cathedrale_des_marees_p0.png", "env/ext_cathedrale_des_marees_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "glaciers" to BiomeVisuals(
        walls = listOf("env/ext_glaciers_w0.png", "env/ext_glaciers_w1.png"),
        floors = listOf("env/ext_glaciers_f0.png", "env/ext_glaciers_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_glaciers_p0.png", "env/ext_glaciers_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "volcan" to BiomeVisuals(
        walls = listOf("env/ext_volcan_w0.png", "env/ext_volcan_w1.png"),
        floors = listOf("env/ext_volcan_f0.png", "env/ext_volcan_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_volcan_p0.png", "env/ext_volcan_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "cavernes_de_cristal" to BiomeVisuals(
        walls = listOf("env/ext_cavernes_de_cristal_w0.png", "env/ext_cavernes_de_cristal_w1.png"),
        floors = listOf("env/ext_cavernes_de_cristal_f0.png", "env/ext_cavernes_de_cristal_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_cavernes_de_cristal_p0.png", "env/ext_cavernes_de_cristal_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "mechanopolis" to BiomeVisuals(
        walls = listOf("env/ext_mechanopolis_w0.png", "env/ext_mechanopolis_w1.png"),
        floors = listOf("env/ext_mechanopolis_f0.png", "env/ext_mechanopolis_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_mechanopolis_p0.png", "env/ext_mechanopolis_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "laboratoire_interdit" to BiomeVisuals(
        walls = listOf("env/ext_laboratoire_interdit_w0.png", "env/ext_laboratoire_interdit_w1.png"),
        floors = listOf("env/ext_laboratoire_interdit_f0.png", "env/ext_laboratoire_interdit_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_laboratoire_interdit_p0.png", "env/ext_laboratoire_interdit_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "coffres_forts" to BiomeVisuals(
        walls = listOf("env/ext_coffres_forts_w0.png", "env/ext_coffres_forts_w1.png"),
        floors = listOf("env/ext_coffres_forts_f0.png", "env/ext_coffres_forts_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_coffres_forts_p0.png", "env/ext_coffres_forts_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "tombes_royales" to BiomeVisuals(
        walls = listOf("env/ext_tombes_royales_w0.png", "env/ext_tombes_royales_w1.png"),
        floors = listOf("env/ext_tombes_royales_f0.png", "env/ext_tombes_royales_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_tombes_royales_p0.png", "env/ext_tombes_royales_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "desert_de_verre" to BiomeVisuals(
        walls = listOf("env/ext_desert_de_verre_w0.png", "env/ext_desert_de_verre_w1.png"),
        floors = listOf("env/ext_desert_de_verre_f0.png", "env/ext_desert_de_verre_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_desert_de_verre_p0.png", "env/ext_desert_de_verre_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "cite_celeste" to BiomeVisuals(
        walls = listOf("env/ext_cite_celeste_w0.png", "env/ext_cite_celeste_w1.png"),
        floors = listOf("env/ext_cite_celeste_f0.png", "env/ext_cite_celeste_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_cite_celeste_p0.png", "env/ext_cite_celeste_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "ziggurat" to BiomeVisuals(
        walls = listOf("env/ext_ziggurat_w0.png", "env/ext_ziggurat_w1.png"),
        floors = listOf("env/ext_ziggurat_f0.png", "env/ext_ziggurat_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_ziggurat_p0.png", "env/ext_ziggurat_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "dis_cite_de_fer" to BiomeVisuals(
        walls = listOf("env/ext_dis_cite_de_fer_w0.png", "env/ext_dis_cite_de_fer_w1.png"),
        floors = listOf("env/ext_dis_cite_de_fer_f0.png", "env/ext_dis_cite_de_fer_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_dis_cite_de_fer_p0.png", "env/ext_dis_cite_de_fer_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "gehenna" to BiomeVisuals(
        walls = listOf("env/ext_gehenna_w0.png", "env/ext_gehenna_w1.png"),
        floors = listOf("env/ext_gehenna_f0.png", "env/ext_gehenna_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_gehenna_p0.png", "env/ext_gehenna_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "cocytus" to BiomeVisuals(
        walls = listOf("env/ext_cocytus_w0.png", "env/ext_cocytus_w1.png"),
        floors = listOf("env/ext_cocytus_f0.png", "env/ext_cocytus_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_cocytus_p0.png", "env/ext_cocytus_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "tartarus" to BiomeVisuals(
        walls = listOf("env/ext_tartarus_w0.png", "env/ext_tartarus_w1.png"),
        floors = listOf("env/ext_tartarus_f0.png", "env/ext_tartarus_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_tartarus_p0.png", "env/ext_tartarus_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "pandemonium" to BiomeVisuals(
        walls = listOf("env/ext_pandemonium_w0.png", "env/ext_pandemonium_w1.png"),
        floors = listOf("env/ext_pandemonium_f0.png", "env/ext_pandemonium_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_pandemonium_p0.png", "env/ext_pandemonium_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "chair_et_nerfs" to BiomeVisuals(
        walls = listOf("env/ext_chair_et_nerfs_w0.png", "env/ext_chair_et_nerfs_w1.png"),
        floors = listOf("env/ext_chair_et_nerfs_f0.png", "env/ext_chair_et_nerfs_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_chair_et_nerfs_p0.png", "env/ext_chair_et_nerfs_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "braise_eternelle" to BiomeVisuals(
        walls = listOf("env/ext_braise_eternelle_w0.png", "env/ext_braise_eternelle_w1.png"),
        floors = listOf("env/ext_braise_eternelle_f0.png", "env/ext_braise_eternelle_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_braise_eternelle_p0.png", "env/ext_braise_eternelle_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "trone_brise" to BiomeVisuals(
        walls = listOf("env/ext_trone_brise_w0.png", "env/ext_trone_brise_w1.png"),
        floors = listOf("env/ext_trone_brise_f0.png", "env/ext_trone_brise_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_trone_brise_p0.png", "env/ext_trone_brise_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "palais_des_miroirs" to BiomeVisuals(
        walls = listOf("env/ext_palais_des_miroirs_w0.png", "env/ext_palais_des_miroirs_w1.png"),
        floors = listOf("env/ext_palais_des_miroirs_f0.png", "env/ext_palais_des_miroirs_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_palais_des_miroirs_p0.png", "env/ext_palais_des_miroirs_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "reve_fievreux" to BiomeVisuals(
        walls = listOf("env/ext_reve_fievreux_w0.png", "env/ext_reve_fievreux_w1.png"),
        floors = listOf("env/ext_reve_fievreux_f0.png", "env/ext_reve_fievreux_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_reve_fievreux_p0.png", "env/ext_reve_fievreux_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "horloge_de_sable" to BiomeVisuals(
        walls = listOf("env/ext_horloge_de_sable_w0.png", "env/ext_horloge_de_sable_w1.png"),
        floors = listOf("env/ext_horloge_de_sable_f0.png", "env/ext_horloge_de_sable_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_horloge_de_sable_p0.png", "env/ext_horloge_de_sable_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "cite_de_cuivre" to BiomeVisuals(
        walls = listOf("env/ext_cite_de_cuivre_w0.png", "env/ext_cite_de_cuivre_w1.png"),
        floors = listOf("env/ext_cite_de_cuivre_f0.png", "env/ext_cite_de_cuivre_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_cite_de_cuivre_p0.png", "env/ext_cite_de_cuivre_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "vide" to BiomeVisuals(
        walls = listOf("env/ext_vide_w0.png", "env/ext_vide_w1.png"),
        floors = listOf("env/ext_vide_f0.png", "env/ext_vide_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_vide_p0.png", "env/ext_vide_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "foret_petrifiee" to BiomeVisuals(
        walls = listOf("env/ext_foret_petrifiee_w0.png", "env/ext_foret_petrifiee_w1.png"),
        floors = listOf("env/ext_foret_petrifiee_f0.png", "env/ext_foret_petrifiee_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_foret_petrifiee_p0.png", "env/ext_foret_petrifiee_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "jardin_d_os" to BiomeVisuals(
        walls = listOf("env/ext_jardin_d_os_w0.png", "env/ext_jardin_d_os_w1.png"),
        floors = listOf("env/ext_jardin_d_os_f0.png", "env/ext_jardin_d_os_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_jardin_d_os_p0.png", "env/ext_jardin_d_os_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "necropole_de_sel" to BiomeVisuals(
        walls = listOf("env/ext_necropole_de_sel_w0.png", "env/ext_necropole_de_sel_w1.png"),
        floors = listOf("env/ext_necropole_de_sel_f0.png", "env/ext_necropole_de_sel_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_necropole_de_sel_p0.png", "env/ext_necropole_de_sel_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "bibliotheque_noyee" to BiomeVisuals(
        walls = listOf("env/ext_bibliotheque_noyee_w0.png", "env/ext_bibliotheque_noyee_w1.png"),
        floors = listOf("env/ext_bibliotheque_noyee_f0.png", "env/ext_bibliotheque_noyee_f1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_iron.png", "env/statue_wraith.png"),
        props = listOf("env/ext_bibliotheque_noyee_p0.png", "env/ext_bibliotheque_noyee_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "noyau_abyssal" to BiomeVisuals(
        walls = listOf("env/ext_noyau_abyssal_w0.png", "env/ext_noyau_abyssal_w1.png"),
        floors = listOf("env/ext_noyau_abyssal_f0.png", "env/ext_noyau_abyssal_f1.png"),
        statues = listOf("env/statue_naga.png", "env/statue_angel.png", "env/statue_demonic_bust.png"),
        props = listOf("env/ext_noyau_abyssal_p0.png", "env/ext_noyau_abyssal_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "cathedrale_de_cendre" to BiomeVisuals(
        walls = listOf("env/ext_cathedrale_de_cendre_w0.png", "env/ext_cathedrale_de_cendre_w1.png"),
        floors = listOf("env/ext_cathedrale_de_cendre_f0.png", "env/ext_cathedrale_de_cendre_f1.png"),
        statues = listOf("env/statue_sword.png", "env/statue_orb_guardian.png", "env/statue_centaur.png"),
        props = listOf("env/ext_cathedrale_de_cendre_p0.png", "env/ext_cathedrale_de_cendre_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "runed"
    ),
    "trone_de_l_ultra" to BiomeVisuals(
        walls = listOf("env/ext_trone_de_l_ultra_w0.png", "env/ext_trone_de_l_ultra_w1.png"),
        floors = listOf("env/ext_trone_de_l_ultra_f0.png", "env/ext_trone_de_l_ultra_f1.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_archer.png", "env/statue_cat.png"),
        props = listOf("env/ext_trone_de_l_ultra_p0.png", "env/ext_trone_de_l_ultra_p1.png", "env/crumbled_column_1.png"),
        weather = "dust",
        gate = "closed"
    ),
    "throne_marches" to BiomeVisuals(
        walls = listOf("env/hell01.png", "env/hell02.png", "env/hell03.png"),
        floors = listOf("env/demonic_red2.png", "env/demonic_red3.png", "env/black_cobalt04.png"),
        statues = listOf("env/statue_cerebov.png", "env/statue_demonic_bust.png", "env/statue_iron.png"),
        props = listOf("env/blood_fountain.png", "env/crumbled_column_4.png", "env/dry_fountain.png"),
        weather = "embers",
        gate = "sealed",
        fireClouds = true
    ),
    "throne_echoes" to BiomeVisuals(
        walls = listOf("env/hell01.png", "env/hell02.png", "env/hell03.png"),
        floors = listOf("env/demonic_red2.png", "env/demonic_red3.png", "env/black_cobalt04.png"),
        statues = listOf("env/statue_cerebov.png", "env/statue_demonic_bust.png", "env/statue_iron.png"),
        props = listOf("env/blood_fountain.png", "env/crumbled_column_4.png", "env/dry_fountain.png"),
        weather = "sparks",
        gate = "sealed",
        fireClouds = true
    ),
    "throne_seuil" to BiomeVisuals(
        walls = listOf("env/hell01.png", "env/hell02.png", "env/hell03.png"),
        floors = listOf("env/demonic_red2.png", "env/demonic_red3.png", "env/black_cobalt04.png"),
        statues = listOf("env/statue_cerebov.png", "env/statue_demonic_bust.png", "env/statue_iron.png"),
        props = listOf("env/blood_fountain.png", "env/crumbled_column_4.png", "env/dry_fountain.png"),
        weather = "dust",
        gate = "sealed",
        fireClouds = false
    )
)

internal fun biomeVisuals(key: String): BiomeVisuals =
    EXTENSION_VISUALS[key] ?: biomeVisualsBase(EXTENSION_VISUAL_BASE[key] ?: key)

private fun biomeVisualsBase(key: String): BiomeVisuals = when (key) {
    "crypts" -> BiomeVisuals(
        walls = listOf("env/brick_gray1.png", "env/brick_gray0.png", "env/brick_gray2.png"),
        floors = listOf("env/cobble_blood1.png", "env/cobble_blood2.png", "env/cobble_blood3.png"),
        statues = listOf("env/statue_ancient_hero.png", "env/statue_angel.png", "env/statue_wraith.png"),
        props = listOf("env/crumbled_column_1.png", "env/generic.png", "env/plant_crypt.png"),
        weather = "dust",
        gate = "closed"
    )
    "catacombs" -> BiomeVisuals(
        walls = listOf("env/catacombs0.png", "env/catacombs3.png", "env/catacombs5.png"),
        floors = listOf("env/crypt10.png", "env/crypt11.png", "env/cobble_blood2.png"),
        statues = listOf("env/statue_cat.png", "env/statue_naga.png", "env/statue_hydra.png"),
        props = listOf("env/crumbled_column_2.png", "env/crumbled_column_3.png", "env/plant_crypt.png"),
        weather = "spores",
        gate = "runed"
    )
    "ash" -> BiomeVisuals(
        walls = listOf("env/volcanic_wall0.png", "env/volcanic_wall1.png", "env/volcanic_wall2.png"),
        floors = listOf("env/dirt0.png", "env/dirt1.png", "env/demonic_red1.png"),
        statues = listOf("env/statue_dragon.png", "env/statue_demonic_bust.png", "env/statue_iron.png"),
        props = listOf("env/blood_fountain.png", "env/dry_fountain.png", "env/crumbled_column_4.png"),
        weather = "embers",
        gate = "closed",
        fireClouds = true
    )
    "forge" -> BiomeVisuals(
        walls = listOf("env/lab-metal0.png", "env/lab-metal1.png", "env/metal_wall.png"),
        floors = listOf("env/black_cobalt01.png", "env/black_cobalt02.png", "env/black_cobalt03.png"),
        statues = listOf("env/statue_iron.png", "env/statue_orb_guardian.png", "env/statue_sword.png"),
        props = listOf("env/blue_fountain.png", "env/sparkling_fountain.png", "env/crumbled_column_3.png"),
        weather = "sparks",
        gate = "runed",
        fireClouds = true
    )
    "peaks" -> BiomeVisuals(
        walls = listOf("env/zot_blue0.png", "env/crystal_wall_white.png", "env/crystal_wall_lightblue.png"),
        floors = listOf("env/ice0.png", "env/ice1.png", "env/ice2.png"),
        statues = listOf("env/statue_angel.png", "env/statue_archer.png", "env/statue_dragon.png"),
        props = listOf("env/tree1_lightred.png", "env/tree2_lightred.png", "env/sparkling_fountain.png"),
        weather = "snow",
        gate = "runed"
    )
    "woods" -> BiomeVisuals(
        walls = listOf("env/lair0.png", "env/lair1.png", "env/lair2.png"),
        floors = listOf("env/grass0.png", "env/grass1.png", "env/grass_flowers_blue1.png"),
        statues = listOf("env/statue_cat.png", "env/statue_ancient_hero.png", "env/statue_archer.png"),
        props = listOf("env/tree1_yellow.png", "env/tree2_yellow.png", "env/mangrove1.png"),
        weather = "leaves",
        gate = "runed"
    )
    "abyss" -> BiomeVisuals(
        walls = listOf("env/slime3.png", "env/slime4.png", "env/slime5.png"),
        floors = listOf("env/acidic_floor0.png", "env/acidic_floor1.png", "env/liquefaction1.png"),
        statues = listOf("env/statue_hydra.png", "env/statue_naga.png", "env/statue_demonic_bust.png"),
        props = listOf("env/plant_crypt.png", "env/bush2.png", "env/bush3.png"),
        weather = "spores",
        gate = "sealed"
    )
    else -> BiomeVisuals(
        walls = listOf("env/hell01.png", "env/hell02.png", "env/hell03.png"),
        floors = listOf("env/demonic_red2.png", "env/demonic_red3.png", "env/black_cobalt04.png"),
        statues = listOf("env/statue_cerebov.png", "env/statue_demonic_bust.png", "env/statue_iron.png"),
        props = listOf("env/blood_fountain.png", "env/crumbled_column_4.png", "env/dry_fountain.png"),
        weather = "embers",
        gate = "sealed",
        fireClouds = true
    )
}


@Composable
fun Scene(
    state: GameState,
    onCamp: () -> Unit,
    onChest: () -> Unit,
    onConsumables: () -> Unit,
    onCastSpell: (String) -> Unit = {},
    onSync: () -> Unit = {},
    onTogglePause: () -> Unit = {},
    connected: Boolean = false,
    syncing: Boolean = false,
    lastSync: Long = 0L,
    lastError: String = "",
    reducedMotion: Boolean = false,
    vibrations: Boolean = true,
    paused: Boolean = false,
    modifier: Modifier = Modifier
) {
    val walking = GameEngine.isWalking(state) && !paused
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var previousLevel by remember { mutableStateOf(state.level) }
    var levelBanner by remember { mutableStateOf(0) }

    LaunchedEffect(state.level) {
        val previous = previousLevel
        previousLevel = state.level
        if (state.level > previous) {
            levelBanner = state.level
            SoundFx.play(context, "level", 0.95f)
            if (vibrations) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(2200)
            levelBanner = 0
        }
    }

    val bossName = state.fight?.takeIf { it.isBoss }?.enemyName
    LaunchedEffect(bossName) {
        if (bossName != null) SoundFx.play(context, "boss", 0.9f)
    }

    // Garde le dernier ennemi à l'écran quelques instants après sa mort :
    // sinon le float de dégâts, qui vit dans EnemyUnit, disparaît avec lui et
    // le joueur ne voit jamais le coup qui a tué le monstre (surtout en farm,
    // où le héros one-shot). On distingue une victoire d'une défaite par le
    // compteur de retraites : une défaite incrémente `retreats`.
    var lastFight by remember { mutableStateOf<FightData?>(state.fight) }
    var lastRetreats by remember { mutableIntStateOf(state.retreats) }
    LaunchedEffect(state.fight, state.retreats, state.lastFightWon) {
        val current = state.fight
        if (current != null) {
            lastFight = current
            lastRetreats = state.retreats
        } else {
            val dying = lastFight
            val victory = state.lastFightWon ?: (state.retreats == lastRetreats)
            if (dying != null && victory) {
                delay(900)
                if (state.fight == null) lastFight = null
            } else {
                lastFight = null
            }
        }
    }
    val lingers = state.fight == null && lastFight != null &&
        (state.lastFightWon ?: (state.retreats == lastRetreats))
    val displayedFight = state.fight ?: lastFight?.takeIf { lingers }?.let { dying ->
        // Le dernier état vu peut encore avoir ses PV pleins : la barre doit
        // être vide pendant l'affichage du cadavre.
        if (dying.enemyHp > 0.5) dying.copy(enemyHp = 0.0) else dying
    }

    // Rien ne peut bouger (réserve vide, pas de combat) : au bout de 10 s on gèle
    // le décor animé pour ne plus redessiner 60 fois par seconde.
    val sceneIdle = paused || (!walking && state.fight == null && state.special == null &&
        state.stepBank <= 0.0)
    var decorationsFrozen by remember { mutableStateOf(false) }
    LaunchedEffect(sceneIdle) {
        if (!sceneIdle) {
            decorationsFrozen = false
        } else {
            delay(10_000)
            decorationsFrozen = true
        }
    }
    val animateDecor = !reducedMotion && !decorationsFrozen && !paused
    val smiteRemaining = state.fight?.takeIf { it.spellEffect == "smite" }?.spellEffectMs ?: 0.0
    val smiteShake = if (!reducedMotion && smiteRemaining > 0.0) {
        (smiteRemaining / 1_200.0).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
    val shakeX = if (smiteShake > 0f) (sin(smiteRemaining * 0.075) * 7.0 * smiteShake).toFloat() else 0f
    val shakeY = if (smiteShake > 0f) (cos(smiteRemaining * 0.11) * 5.0 * smiteShake).toFloat() else 0f

    BoxWithConstraints(
        modifier.fillMaxSize().background(Ink).graphicsLayer {
            translationX = shakeX
            translationY = shakeY
        }
    ) {
        val sceneWidth = maxWidth
        val sceneHeight = maxHeight

        val corridorScroll = if (reducedMotion) 0f else {
            ((state.floor - 1).coerceAtLeast(0) * GATE_METERS + state.distance).toFloat()
        }
        SceneBackground(state, density.density, animateDecor, corridorScroll)

        val bossFight = state.fight?.isBoss == true
        // Au-delà de 1,95 (donc au palier maximal), on masque les libellés
        // secondaires du HUD pour laisser respirer les informations essentielles.
        val compactHud = density.fontScale > 1.95f
        // En paysage, la hauteur de scène est trop courte pour le bandeau plein :
        // il est remplacé par une ligne compacte dans la rangée haute.
        val wideScene = sceneWidth > sceneHeight * 1.2f
        // Les plaques d'unité s'élargissent avec le texte, dans la limite de la
        // place disponible : le nom de l'ennemi reste lisible au maximum.
        val plateScale = (density.fontScale / 1.6f).coerceAtLeast(1f)
        val heroPlateWidth = (124.dp * plateScale).coerceAtMost(sceneWidth * 0.40f)
        val bossPlateWidth = (154.dp * plateScale).coerceAtMost(sceneWidth * 0.46f)
        val mobPlateWidth = (126.dp * plateScale).coerceAtMost(sceneWidth * 0.42f)

        // La scène est maintenant un empilement : le HUD haut, puis une zone de
        // jeu pondérée, puis le HUD bas. La plaque de l'ennemi ne peut plus
        // remonter dans le bandeau ou les chips, quelle que soit la taille.
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth()) {
                TopHud(state, onCamp, compact = compactHud)
                Spacer(Modifier.height(7.dp))
                ProgressHeader(state)
                // Bandeau haut à trois slots : les boutons, le statut et les
                // chips ne se partagent plus la même surface. Le slot central
                // reçoit exactement la largeur libre et ses tags y sont
                // contraints : plus de texte sous les chips, en portrait comme
                // en paysage, quelle que soit la langue ou la taille.
                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SyncButton(
                                connected = connected,
                                syncing = syncing,
                                lastSync = lastSync,
                                lastError = lastError,
                                onClick = onSync
                            )
                            PauseButton(paused = paused, onClick = onTogglePause)
                        }
                        if (paused) {
                            Spacer(Modifier.height(4.dp))
                            SceneTag(stringResource(R.string.scene_pause), Ember)
                        }
                    }

                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .align(Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (state.fight?.isBoss == true) {
                            if (wideScene) {
                                // Paysage : bandeau compact à une ligne, dans la
                                // rangée haute. Il remplace la respiration de
                                // 16 dp, donc la zone de jeu ne rétrécit pas.
                                CompactBossBanner(state)
                            } else {
                                // Conserve la respiration d'origine sous le bandeau.
                                Spacer(Modifier.height(16.dp))
                            }
                            val fight = state.fight
                            if (fight?.burstPending == true) {
                                // Onde de choc télégraphiée : prioritaire sur le tag
                                // de pression, sans ajouter de ligne au HUD.
                                SceneTag(stringResource(R.string.scene_burst), Blood)
                            } else if (fight != null && fight.pressureTriggered) {
                                // La pression remplace le tag de phase : une seule
                                // ligne dans le HUD, même en paysage.
                                SceneTag(
                                    stringResource(
                                        R.string.scene_pressure,
                                        (fight.healCut * 100).roundToInt()
                                    ),
                                    Blood
                                )
                            } else if (fight != null &&
                                (fight.enemyHp < fight.enemyMaxHp * 0.5 || fight.finalPhase > 0)
                            ) {
                                SceneTag(
                                    stringResource(
                                        if (fight.finalPhase > 0) R.string.scene_final_phase else R.string.scene_phase2
                                    ),
                                    if (fight.finalPhase > 0) Blood else Ember
                                )
                            }
                            if (state.bossPity > 0) {
                                SceneTag(
                                    stringResource(R.string.scene_pity, (state.bossPity * 100).roundToInt()),
                                    Green
                                )
                            }
                        }
                        if (state.mode == "farmWait" || state.fight?.farm == true) {
                            val step = (state.farmKills + 1).coerceIn(1, 3)
                            SceneTag(
                                stringResource(R.string.scene_farm_zone, step),
                                Blood
                            )
                            SceneTag(
                                stringResource(
                                    R.string.scene_farm_recovery,
                                    (Balance.Target.FARM_HEAL_RATIO * 100).roundToInt()
                                ),
                                Green
                            )
                        }
                        if (state.mode == "chest") {
                            SceneTag(stringResource(R.string.scene_chest_force), Gold)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConsumablesChip(state, onConsumables, compact = compactHud)
                        if (state.chest != null) {
                            ChestChip(state, onChest, compact = compactHud)
                        }
                    }
                }
                if (bossFight && !wideScene) {
                    BossBanner(state)
                }
                if (levelBanner > 0 && !wideScene) {
                    LevelUpBanner(
                        level = levelBanner,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (state.distance >= 85 && (state.fight == null || bossFight)) {
                    GateView(
                        state = state,
                        animateDecor = animateDecor,
                        showGuardian = !bossFight,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 0.dp, bottom = 5.dp)
                            .width(160.dp)
                            .height(170.dp)
                    )
                }

                HeroUnit(
                    state,
                    walking,
                    reducedMotion,
                    animateDecor,
                    plateWidth = heroPlateWidth,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 18.dp, bottom = 5.dp)
                )

                displayedFight?.let { fight ->
                    key(fight.enemyName, fight.enemyLevel, fight.isBoss, fight.farm) {
                        EnemyUnit(
                            fight = fight,
                            reducedMotion = reducedMotion,
                            hits = state.recentHits,
                            plateWidth = if (fight.isBoss) bossPlateWidth else mobPlateWidth,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 5.dp)
                        )
                    }
                }

                val waitingForSteps = state.stepBank <= 0.0 && displayedFight == null
                if (waitingForSteps && state.distance < 85) {
                    WaitingMob(
                        state,
                        animateDecor,
                        Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 5.dp)
                    )
                }

                if (bossFight && state.fight?.hunt != true && state.fight?.farm != true) {
                    SpellDock(
                        state = state,
                        onCast = onCastSpell,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 27.dp)
                            .offset(x = (-20).dp)
                    )
                }

                state.fight?.takeIf { it.spellEffect == "smite" && it.spellEffectMs > 0.0 }?.let { fight ->
                    SmiteSpellFx(fight, Modifier.fillMaxSize())
                }
                state.fight?.takeIf { it.spellEffect == "fire" && it.spellEffectMs > 0.0 }?.let { fight ->
                    FireSpellFx(fight, Modifier.fillMaxSize())
                }
            }

            BottomHud(state, compact = compactHud)
        }
    }
}

@Composable
internal fun rememberAssets(paths: List<String>): List<ImageBitmap?> {
    val result = ArrayList<ImageBitmap?>(paths.size)
    for (path in paths) result.add(rememberAsset(path))
    return result
}

internal fun DrawScope.drawWeather(
    palette: BiomePalette,
    weather: String,
    drift: Float,
    floor: Int
) {
    val w = size.width
    val h = size.height
    val random = java.util.Random((floor / 10).toLong() + 41L)
    val count = when (weather) {
        "snow" -> 70
        "sparks" -> 54
        "embers" -> 46
        "leaves" -> 38
        "spores" -> 52
        else -> palette.ambientCount
    }
    repeat(count) {
        val seed = random.nextFloat()
        val baseX = random.nextFloat() * w
        val baseY = random.nextFloat() * h * 0.85f
        val phase = (drift + seed) % 1f
        var x = baseX
        var y = baseY
        var radius = 1.6.dp.toPx()
        var color = palette.ambient
        when (weather) {
            "snow" -> {
                y = (baseY + phase * h * 0.9f) % (h * 0.85f)
                x = (baseX + phase * w * 0.03f) % w
                radius = 2.2.dp.toPx()
                color = Color.White
            }
            "embers" -> {
                y = (baseY - phase * h * 0.65f + h) % h
                x = (baseX + phase * w * 0.05f) % w
                radius = 1.8.dp.toPx()
                color = palette.torch
            }
            "sparks" -> {
                y = (baseY - phase * h * 0.8f + h) % h
                x = (baseX + phase * w * 0.02f) % w
                radius = 1.4.dp.toPx()
                color = palette.torchLight
            }
            "leaves" -> {
                y = (baseY + phase * h * 0.65f) % (h * 0.85f)
                x = (baseX + phase * w * 0.18f) % w
                radius = 2.4.dp.toPx()
                color = if (seed > 0.5f) palette.torch else palette.ambient
            }
            "spores" -> {
                y = (baseY - phase * h * 0.25f + h) % h
                x = (baseX + phase * w * 0.08f) % w
                radius = 2.0.dp.toPx()
                color = palette.ambient
            }
            else -> {
                y = (baseY + phase * h * 0.25f) % (h * 0.85f)
                x = (baseX + phase * w * 0.04f) % w
                radius = if (seed > 0.5f) 1.dp.toPx() else 1.8.dp.toPx()
            }
        }
        drawCircle(
            color = color.copy(alpha = 0.20f + seed * 0.35f),
            radius = radius,
            center = Offset(x, y)
        )
    }
}

/**
 * Dessine le couloir d'un biome : fond, mur estompé, arches (les « fenêtres »),
 * statues, props au sol, bannières, torches, sol et ligne d'arête.
 *
 * Partagé par la scène et par le bandeau du Codex, pour qu'ils montrent
 * exactement la même chose. Toutes les tailles sont proportionnelles au canevas
 * (fractions calibrées sur le rendu de la scène, ~327 dp de haut).
 */
internal fun DrawScope.drawCorridor(
    palette: BiomePalette,
    walls: List<ImageBitmap?>,
    floors: List<ImageBitmap?>,
    statues: List<ImageBitmap?>,
    props: List<ImageBitmap?>,
    fireCloud: ImageBitmap?,
    withFireClouds: Boolean,
    scrollMeters: Float = 0f
) {
    val w = size.width
    val h = size.height
    val tile = h * 0.208f
    val groundTop = h * 0.80f
    val archTop = h * 0.30f
    val archHeight = h * 0.46f
    val archWidth = w * 0.24f
    // Le rayon suit la hauteur de l'arche (et non la largeur seule), sinon la
    // forme devient une pilule quand le canevas est très aplati (bandeau).
    val archRadiusValue = minOf(w * 0.12f, archHeight * 0.29f)
    val archRadius = androidx.compose.ui.geometry.CornerRadius(archRadiusValue, archRadiusValue)
    val archInset = h * 0.012f
    val archStroke = (h * 0.009f).coerceAtLeast(1f)

    // Parallaxe : la distance parcourue est convertie en pixels, puis chaque
    // couche avance à sa propre vitesse. Le sol sert de référence (1,0×).
    val scrollPx = scrollMeters * 8.dp.toPx()
    fun wrap(value: Float, period: Float): Float {
        if (period <= 0f) return 0f
        val mod = value % period
        return if (mod < 0f) mod + period else mod
    }

    // Fond atmosphérique
    drawRect(
        Brush.verticalGradient(
            listOf(palette.top, palette.mid, palette.bottom)
        )
    )

    // Mur : simple toile de fond très estompée
    if (walls.isNotEmpty()) {
        val wallTravel = scrollPx * 0.12f
        val wallShift = wrap(wallTravel, tile)
        val wallCell = (wallTravel / tile).toInt()
        var row = 0
        var y = 0f
        while (y < groundTop) {
            var col = 0
            var x = -wallShift
            while (x < w) {
                val wall = walls[(row + wallCell + col) % walls.size]
                if (wall != null) {
                    drawImage(
                        image = wall,
                        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                        dstSize = IntSize(tile.roundToInt(), tile.roundToInt()),
                        alpha = 0.22f,
                        filterQuality = FilterQuality.None
                    )
                }
                x += tile
                col++
            }
            y += tile
            row++
        }
        drawRect(palette.wallTint.copy(alpha = 0.16f))
    }

    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xE607050C), Color(0x33150F22), Color(0xCC09060F)),
            startY = 0f,
            endY = h
        )
    )

    // Arches et statues (couche intermédiaire)
    val archShift = wrap(scrollPx * 0.35f, w)
    val archBases = listOf(0.20f, 0.50f, 0.80f)
    val statueSize = h * 0.177f
    archBases.forEachIndexed { index, fraction ->
        val baseX = w * fraction - archShift
        for (copy in -1..1) {
            val cx = baseX + copy * w
            if (cx < -archWidth || cx > w + archWidth) continue
            val left = cx - archWidth / 2f
            drawRoundRect(
                color = Color(0xFF0D0917),
                topLeft = Offset(left, archTop),
                size = Size(archWidth, archHeight),
                cornerRadius = archRadius
            )
            drawRoundRect(
                color = Color(0xFF2D223B),
                topLeft = Offset(left, archTop),
                size = Size(archWidth, archHeight),
                cornerRadius = archRadius,
                style = Stroke(width = archStroke)
            )
            drawRoundRect(
                color = Color(0x332D223B),
                topLeft = Offset(left + archInset, archTop + archInset),
                size = Size(archWidth - archInset * 2f, archHeight - archInset * 2f),
                cornerRadius = archRadius
            )
            val statue = if (statues.isNotEmpty()) statues[index % statues.size] else null
            if (statue != null) {
                drawImage(
                    image = statue,
                    dstOffset = IntOffset(
                        (cx - statueSize / 2f).roundToInt(),
                        (groundTop - statueSize / 2f).roundToInt()
                    ),
                    dstSize = IntSize(statueSize.roundToInt(), statueSize.roundToInt()),
                    alpha = 0.80f,
                    filterQuality = FilterQuality.None
                )
            }
        }
    }

    // Props posés sur la ligne de sol (couche rapide)
    if (props.isNotEmpty()) {
        val positions = listOf(0.08f, 0.92f, 0.66f)
        val propSize = h * 0.159f
        val propShift = wrap(scrollPx, w)
        props.forEachIndexed { index, prop ->
            if (prop != null && index < positions.size) {
                val baseX = w * positions[index] - propShift
                for (copy in -1..1) {
                    val cx = baseX + copy * w
                    if (cx < -propSize || cx > w + propSize) continue
                    // Ombre de contact : le prop repose sur la ligne de sol,
                    // sans etre recouvert par le plancher.
                    drawOval(
                        color = Color(0x66000000),
                        topLeft = Offset(
                            cx - propSize * 0.44f,
                            groundTop - propSize * 0.07f
                        ),
                        size = Size(propSize * 0.88f, propSize * 0.14f)
                    )
                    drawImage(
                        image = prop,
                        dstOffset = IntOffset(
                            (cx - propSize / 2f).roundToInt(),
                            (groundTop - propSize).roundToInt()
                        ),
                        dstSize = IntSize(propSize.roundToInt(), propSize.roundToInt()),
                        alpha = 0.95f,
                        filterQuality = FilterQuality.None
                    )
                }
            }
        }
    }

    // Nuages de feu (cavernes de cendre)
    if (withFireClouds && fireCloud != null) {
        val cloudSize = h * 0.171f
        val cloudShift = wrap(scrollPx * 0.5f, w)
        listOf(0.24f, 0.76f).forEach { fraction ->
            val baseX = w * fraction - cloudShift
            for (copy in -1..1) {
                val cx = baseX + copy * w
                if (cx < -cloudSize || cx > w + cloudSize) continue
                drawImage(
                    image = fireCloud,
                    dstOffset = IntOffset(
                        (cx - cloudSize / 2f).roundToInt(),
                        (groundTop - cloudSize * 0.75f).roundToInt()
                    ),
                    dstSize = IntSize(cloudSize.roundToInt(), cloudSize.roundToInt()),
                    alpha = 0.24f,
                    filterQuality = FilterQuality.None
                )
            }
        }
    }

    // Bannières suspendues (couche intermédiaire)
    val bannerWidth = w * 0.067f
    val bannerHeight = h * 0.25f
    val bannerShift = wrap(scrollPx * 0.35f, w)
    listOf(0.31f, 0.62f).forEach { fraction ->
        val baseX = w * fraction - bannerShift
        for (copy in -1..1) {
            val cx = baseX + copy * w
            if (cx < -bannerWidth || cx > w + bannerWidth) continue
            drawRoundRect(
                color = Color(0xFF4A1D26),
                topLeft = Offset(cx - bannerWidth / 2f, 0f),
                size = Size(bannerWidth, bannerHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
            drawRect(
                color = Color(0x88C4984E),
                topLeft = Offset(cx - bannerWidth / 2f, bannerHeight * 0.38f),
                size = Size(bannerWidth, (h * 0.0046f).coerceAtLeast(1f))
            )
        }
    }

    // Torches (attachées aux arches)
    val glow = h * 0.220f
    val flame = h * 0.030f
    val torchShift = wrap(scrollPx * 0.35f, w)
    listOf(0.20f, 0.50f, 0.80f).forEach { fraction ->
        val baseX = w * fraction - torchShift
        for (copy in -1..1) {
            val cx = baseX + copy * w
            if (cx < -glow || cx > w + glow) continue
            val cy = h * 0.32f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        palette.torch.copy(alpha = 0.33f),
                        palette.torch.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = glow
                ),
                radius = glow,
                center = Offset(cx, cy)
            )
            val flamePath = Path().apply {
                moveTo(cx, cy - flame)
                quadraticBezierTo(cx + flame * 0.78f, cy - flame * 0.11f, cx + flame * 0.22f, cy + flame * 0.89f)
                quadraticBezierTo(cx, cy + flame * 1.11f, cx - flame * 0.44f, cy + flame * 0.67f)
                quadraticBezierTo(cx - flame * 0.78f, cy - flame * 0.11f, cx, cy - flame)
                close()
            }
            drawPath(flamePath, Brush.verticalGradient(listOf(palette.torchLight, palette.torch, palette.torchDeep)))
            drawRoundRect(
                color = Color(0xFF3A2414),
                topLeft = Offset(cx - w * 0.008f, cy + flame),
                size = Size(w * 0.017f, h * 0.049f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx())
            )
        }
    }

    // Sol
    drawRect(
        Brush.verticalGradient(listOf(palette.floorTop, palette.floorBottom)),
        topLeft = Offset(0f, groundTop),
        size = Size(w, h - groundTop)
    )
    if (floors.isNotEmpty()) {
        val floorTile = h * 0.165f
        val floorShift = wrap(scrollPx, floorTile)
        val floorCell = (scrollPx / floorTile).toInt()
        var row = 0
        var y = groundTop
        while (y < h) {
            var col = 0
            var x = -floorShift
            while (x < w) {
                val floor = floors[(row + floorCell + col) % floors.size]
                if (floor != null) {
                    drawImage(
                        image = floor,
                        dstOffset = IntOffset(x.roundToInt(), y.roundToInt()),
                        dstSize = IntSize(floorTile.roundToInt(), floorTile.roundToInt()),
                        alpha = 0.33f,
                        filterQuality = FilterQuality.None
                    )
                }
                x += floorTile
                col++
            }
            y += floorTile
            row++
        }
    }
    val edgeHeight = h * 0.012f
    drawRect(
        Brush.verticalGradient(listOf(palette.groundEdge, palette.groundEdgeDeep)),
        topLeft = Offset(0f, groundTop - edgeHeight / 2f),
        size = Size(w, edgeHeight)
    )
    drawLine(
        color = palette.groundLine,
        start = Offset(0f, groundTop - edgeHeight / 2f),
        end = Offset(w, groundTop - edgeHeight / 2f),
        strokeWidth = (h * 0.003f).coerceAtLeast(1f)
    )
}

@Composable
private fun SceneBackground(
    state: GameState,
    density: Float,
    animate: Boolean,
    scrollMeters: Float
) {
    val biomeKey = biomeKeyFor(state.floor)
    val sceneKey = sceneKeyFor(state.floor, biomeKey)
    val palette = biomePalette(sceneKey)
    val visuals = biomeVisuals(sceneKey)
    val walls = rememberAssets(visuals.walls)
    val floors = rememberAssets(visuals.floors)
    val statues = rememberAssets(visuals.statues)
    val props = rememberAssets(visuals.props)
    val fireCloud = rememberAsset("fx/cloud_fire0.png")
    val weather = rememberInfiniteTransition(label = "weather")
    val drift by weather.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    // Valeur figée quand le décor est gelé : plus aucune lecture de l'animation
    // dans le dessin, donc plus aucune invalidation par frame.
    var frozenDrift by remember { mutableStateOf(0f) }
    LaunchedEffect(animate) {
        if (!animate) frozenDrift = drift
    }

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawCorridor(
            palette, walls, floors, statues, props, fireCloud, visuals.fireClouds,
            scrollMeters = scrollMeters
        )

        drawWeather(palette, visuals.weather, if (animate) drift else frozenDrift, state.floor)

        // rochers de premier plan
        drawCircle(Color(0xFF0A0710), radius = 38.dp.toPx(), center = Offset(w * 0.04f, h + 8.dp.toPx()))
        drawCircle(Color(0xFF0A0710), radius = 46.dp.toPx(), center = Offset(w * 0.96f, h + 12.dp.toPx()))
        drawCircle(Color(0xFF0A0710), radius = 18.dp.toPx(), center = Offset(w * 0.53f, h + 2.dp.toPx()))

        drawRect(
            Brush.radialGradient(
                listOf(Color.Transparent, Color(0xCC040208)),
                center = Offset(w / 2f, h * 0.52f),
                radius = w * 0.72f
            )
        )
    }
}

@Composable
private fun SyncButton(
    connected: Boolean,
    syncing: Boolean,
    lastSync: Long,
    lastError: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        !connected -> Muted2
        lastError.isNotBlank() -> Blood
        lastSync == 0L -> Ember
        System.currentTimeMillis() - lastSync < 30L * 60L * 1000L -> Green
        else -> Ember
    }
    val label = when {
        syncing -> stringResource(R.string.scene_sync_syncing)
        connected -> stringResource(R.string.scene_sync_sync)
        else -> stringResource(R.string.scene_sync_connect)
    }
    Box(
        modifier
            .size(40.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Ink.copy(alpha = 0.88f))
            .border(
                1.dp,
                if (connected) Gold.copy(alpha = 0.55f) else Line2,
                RoundedCornerShape(5.dp)
            )
            .clickable(enabled = !syncing, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        if (syncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = GoldLight,
                strokeWidth = 2.dp
            )
        } else {
            SyncGlyph(
                color = if (connected) GoldLight else Muted,
                modifier = Modifier.size(20.dp)
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun SyncGlyph(color: Color, modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(com.brunothesatellite.idlesteprpg.R.drawable.ic_sync),
        contentDescription = null,
        tint = color,
        modifier = modifier
    )
}

@Composable
private fun PauseButton(
    paused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pauseDescription = if (paused) {
        stringResource(R.string.scene_resume_walk)
    } else {
        stringResource(R.string.scene_pause_walk)
    }
    Box(
        modifier
            .size(40.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Ink.copy(alpha = 0.88f))
            .border(
                1.dp,
                if (paused) Ember.copy(alpha = 0.75f) else Line2,
                RoundedCornerShape(5.dp)
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = pauseDescription
            },
        contentAlignment = Alignment.Center
    ) {
        PauseGlyph(
            paused = paused,
            color = if (paused) GoldLight else Muted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PauseGlyph(paused: Boolean, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        if (paused) {
            val path = Path().apply {
                moveTo(size.width * 0.28f, 0f)
                lineTo(size.width, size.height * 0.5f)
                lineTo(size.width * 0.28f, size.height)
                close()
            }
            drawPath(path, color)
        } else {
            val bar = size.width * 0.24f
            val gap = size.width * 0.20f
            val left = (size.width - bar * 2f - gap) / 2f
            drawRect(color, topLeft = Offset(left, 0f), size = Size(bar, size.height))
            drawRect(
                color,
                topLeft = Offset(left + bar + gap, 0f),
                size = Size(bar, size.height)
            )
        }
    }
}

@Composable
private fun TopHud(
    state: GameState,
    onCamp: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val devBuildDescription = stringResource(R.string.scene_dev_build)
    val campBlocked = state.fight?.isBoss == true
    val campDescription = stringResource(
        if (campBlocked) R.string.scene_camp_blocked else R.string.scene_camp
    )
    Row(
        modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Ink.copy(alpha = 0.80f))
                .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(4.dp).background(Ember))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.scene_floor_prefix) + " ", fontSize = 7.sp, letterSpacing = 0.5.sp, color = Muted)
            Text(
                state.floor.toString().padStart(2, '0'),
                fontFamily = Press,
                fontSize = 7.sp,
                color = GoldLight
            )
        }
        if (BuildConfig.DEBUG) {
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Ink.copy(alpha = 0.80f))
                    .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                    .semantics { contentDescription = devBuildDescription },
                contentAlignment = Alignment.Center
            ) {
                AssetIcon("mon/worm.png", 16.dp)
            }
        }
        Spacer(Modifier.width(6.dp))
        if (compact) {
            // À très grande police, le nom du biome est secondaire : on libère
            // la place pour le palier, l'or et le bouton de camp.
            Spacer(Modifier.weight(1f))
        } else {
            Text(
                localizedBiomeName(biomeFor(state.floor)) + throneActSuffixRes(state.floor),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontSize = 6.5.sp,
                letterSpacing = 1.sp,
                color = Muted.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (state.holdFloor) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Ember.copy(alpha = 0.20f))
                    .border(1.dp, Ember.copy(alpha = 0.60f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("FARM", fontFamily = Press, fontSize = 6.sp, color = Ember)
            }
        }
        Spacer(Modifier.width(6.dp))
        CurrencyChip("item/01.png", formatCompact(state.gold))
        Spacer(Modifier.width(5.dp))
        Box(
            Modifier
                .size(29.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(Panel2, Ink2)))
                .border(
                    1.dp,
                    if (campBlocked) Line else Gold.copy(alpha = 0.34f),
                    RoundedCornerShape(3.dp)
                )
                .alpha(if (campBlocked) 0.45f else 1f)
                .clickable(onClick = onCamp)
                .semantics { contentDescription = campDescription },
            contentAlignment = Alignment.Center
        ) {
            AssetIcon("fx/campfire.png", 16.dp)
        }
    }
}

@Composable
private fun ProgressHeader(state: GameState, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Panel)
                .border(1.dp, Line, RoundedCornerShape(2.dp))
        ) {
            Box(
                Modifier
                    .fillMaxWidth((state.distance / GATE_METERS).toFloat().coerceIn(0f, 1f))
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(GoldDeep, Gold, GoldLight)))
            )
            Row(Modifier.fillMaxSize()) {
                repeat(10) {
                    Box(Modifier.weight(1f).fillMaxSize().border(0.3.dp, Color(0x22FFFFFF)))
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            "${state.distance.roundToInt()} / ${GATE_METERS.toInt()} m",
            fontSize = 6.5.sp,
            color = Parchment.copy(alpha = 0.75f),
            minLines = 1
        )
    }
}

@Composable
private fun UnitPlate(
    name: String,
    level: Int,
    hp: Double,
    maxHp: Int,
    enemy: Boolean = false,
    width: Dp = 124.dp,
    subtitle: String? = null
) {
    Column(
        Modifier
            .width(width)
            .clip(RoundedCornerShape(3.dp))
            .background(Ink.copy(alpha = 0.82f))
            .border(1.dp, if (enemy) Blood.copy(alpha = 0.42f) else Gold.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 3.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                name.uppercase(),
                fontSize = 6.5.sp,
                letterSpacing = 0.4.sp,
                fontWeight = FontWeight.Bold,
                color = if (enemy) Color(0xFFFFD5C8) else Parchment,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                formatLevelShort(level),
                fontSize = 6.sp,
                color = Muted,
                maxLines = 1,
                softWrap = false
            )
        }
        if (subtitle != null) {
            Text(
                subtitle,
                fontSize = 6.sp,
                color = if (enemy) Gold else Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(1.dp))
        }
        Spacer(Modifier.height(2.dp))
        MiniBar(
            fraction = (hp / maxHp.toDouble()).toFloat(),
            color = if (enemy) Blood else Green,
            height = 3.dp
        )
    }
}

@Composable
private fun HeroUnit(
    state: GameState,
    walking: Boolean,
    reducedMotion: Boolean,
    animateDecor: Boolean,
    plateWidth: Dp = 124.dp,
    modifier: Modifier = Modifier
) {
    val stats = statsOf(state)
    val layers = if (USE_LEGACY_PAPER_DOLL) {
        heroLookLayers(state)
    } else {
        heroLookLayersNew(state)
    }
    val context = LocalContext.current
    val floats = remember { mutableStateListOf<FloatFx>() }
    var previousHp by remember { mutableStateOf(state.hp) }
    var pendingHeal by remember { mutableFloatStateOf(0f) }
    var nextId by remember { mutableLongStateOf(0L) }
    var lastRetreats by remember { mutableIntStateOf(state.retreats) }
    var lastHitSeq by remember { mutableLongStateOf(state.recentHits.maxOfOrNull { it.seq } ?: 0L) }

    LaunchedEffect(state.hp, state.retreats) {
        val diff = state.hp - previousHp
        previousHp = state.hp
        val retreated = state.retreats > lastRetreats
        lastRetreats = state.retreats
        if (reducedMotion) return@LaunchedEffect
        // La remontée à 60 % après une défaite n'est pas un soin : on ne
        // l'affiche pas comme un float vert.
        if (diff > 3.0 && !retreated) {
            // Les soins sont cumulés : au plus 4 floats par seconde, plutôt
            // qu'un float par tick (10/s) qui finissait par masquer le héros.
            pendingHeal += diff.toFloat()
        }
    }
    LaunchedEffect(state.recentHits) {
        val newHits = state.recentHits.filter { it.seq > lastHitSeq && !it.onEnemy }
        if (newHits.isEmpty()) return@LaunchedEffect
        lastHitSeq = state.recentHits.maxOfOrNull { it.seq } ?: lastHitSeq
        if (reducedMotion) return@LaunchedEffect
        val now = System.currentTimeMillis()
        newHits.forEach { hit ->
            if (now - hit.at <= 1_500L) {
                SoundFx.play(context, "hurt", 0.8f)
                addFloat(
                    floats,
                    FloatFx(nextId++, hit.damage, "-", Color(0xFFFFB0A6), driftOf(nextId))
                )
            }
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(250)
            if (pendingHeal >= 3f) {
                val amount = pendingHeal.roundToInt()
                pendingHeal = 0f
                addFloat(
                    floats,
                    FloatFx(nextId++, amount, "+", Green, driftOf(nextId), durationMs = 360)
                )
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "hero")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animateDecor) -3f else 0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "bob"
    )
    // Léger balancement latéral, synchronisé avec le haut du pas.
    val sway = if (walking && animateDecor) (-bob / 3f) * 4f - 2f else 0f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        UnitPlate("Kaelen", state.level, state.hp, stats.maxHp, width = plateWidth)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.size(100.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (!reducedMotion && state.ferveur > 0) {
                FerveurAura(
                    ferveur = state.ferveur,
                    animate = animateDecor,
                    modifier = Modifier
                        .size(104.dp)
                        .align(Alignment.BottomCenter)
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .width(68.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.5f))
            )
            Box(
                Modifier
                    .size(96.dp)
                    .align(Alignment.BottomCenter)
                    .offset(
                        x = sway.dp,
                        y = if (walking && animateDecor) bob.dp else 0.dp
                    )
            ) {
                if (state.floor >= Balance.Target.ENDGAME_FINAL_FLOOR) {
                    GoldenAura(
                        Modifier.align(Alignment.Center).size(176.dp),
                        animate = !reducedMotion
                    )
                }
                layers.forEach { AssetImage(it, Modifier.fillMaxSize(), fallback = false) }
            }
            floats.forEach { fx ->
                key(fx.id) {
                    Box(Modifier.align(Alignment.Center)) {
                        FloatingNumber(fx, maxWidth = 70.dp) { floats.remove(fx) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnemyUnit(
    fight: FightData,
    reducedMotion: Boolean,
    hits: List<HitEvent>,
    plateWidth: Dp = 126.dp,
    modifier: Modifier = Modifier
) {
    val height = if (fight.isBoss) 148.dp else 108.dp
    val spriteSize = if (fight.isBoss) 136.dp else 102.dp
    val context = LocalContext.current
    val floats = remember { mutableStateListOf<FloatFx>() }
    val flash = remember { Animatable(0f) }
    val slash = remember { Animatable(0f) }
    var previousHp by remember { mutableStateOf(fight.enemyHp) }
    var nextId by remember { mutableLongStateOf(0L) }
    var lastHitSeq by remember { mutableLongStateOf(hits.maxOfOrNull { it.seq } ?: 0L) }

    LaunchedEffect(hits) {
        val newHits = hits.filter { it.seq > lastHitSeq && it.onEnemy }
        if (newHits.isEmpty()) return@LaunchedEffect
        lastHitSeq = hits.maxOfOrNull { it.seq } ?: lastHitSeq
        if (reducedMotion) return@LaunchedEffect
        val now = System.currentTimeMillis()
        newHits.forEach { hit ->
            if (now - hit.at <= 1_500L) {
                SoundFx.play(
                    context,
                    if (hit.crit) "crit" else "hit",
                    if (hit.crit) 1f else 0.55f
                )
                addFloat(
                    floats,
                    FloatFx(
                        nextId++,
                        hit.damage,
                        "-",
                        if (hit.crit) GoldLight else Color(0xFFFFC6B8),
                        driftOf(nextId)
                    )
                )
            }
        }
    }

    val abilityFlashing = fight.abilityFlashMs > 0.0 && fight.abilityLabel.isNotBlank()
    LaunchedEffect(abilityFlashing, fight.ability) {
        if (abilityFlashing) {
            SoundFx.play(context, abilitySound(fight.ability), 0.7f)
        }
    }

    LaunchedEffect(fight.enemyHp) {
        val damage = previousHp - fight.enemyHp
        previousHp = fight.enemyHp
        if (damage > 0.5) {
            coroutineScope {
                launch {
                    flash.snapTo(0.55f)
                    flash.animateTo(0f, tween(220))
                }
                if (!reducedMotion) {
                    launch {
                        slash.snapTo(0f)
                        slash.animateTo(1f, tween(260, easing = LinearEasing))
                    }
                }
            }
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        UnitPlate(
            localizedCreature(fight.enemyName),
            fight.enemyLevel,
            fight.enemyHp,
            fight.enemyMaxHp.roundToInt(),
            enemy = true,
            width = plateWidth,
            subtitle = when {
                fight.freezeMs > 0.0 -> stringResource(
                    R.string.spell_frozen,
                    ((fight.freezeMs / 1000.0) * 10).roundToInt() / 10.0
                )
                fight.isBoss && fight.abilityLabel.isNotBlank() ->
                    stringResource(R.string.codex_ability_line, abilityLabelRes(fight.ability))
                else -> null
            }
        )
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.height(height).width(if (fight.isBoss) 140.dp else 112.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (fight.isBoss && (fight.enemyHp < fight.enemyMaxHp * 0.5 || fight.finalPhase > 0) && !reducedMotion) {
                BossAura(Modifier.size(spriteSize).align(Alignment.BottomCenter))
            }
            if (fight.abilityFlashMs > 0.0 && fight.abilityLabel.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(abilityFlashColor(fight.ability).copy(alpha = 0.88f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(
                        fight.abilityLabel,
                        fontFamily = Press,
                        fontSize = 6.sp,
                        color = GoldLight,
                        maxLines = 1
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .width(if (fight.isBoss) 86.dp else 54.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.5f))
            )
            AssetImage(fight.enemyIcon, Modifier.size(spriteSize))
            if (fight.freezeMs > 0.0) {
                Box(
                    Modifier
                        .size(spriteSize)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x336FB7D9))
                        .border(2.dp, Color(0xFF6FB7D9), RoundedCornerShape(8.dp))
                )
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Ink.copy(alpha = 0.92f))
                        .border(1.dp, Color(0xFF6FB7D9).copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssetImage("mon/orb_of_ice.png", Modifier.size(14.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "${((fight.freezeMs / 1000.0) * 10).roundToInt() / 10.0} s",
                        fontFamily = Press,
                        fontSize = 6.sp,
                        color = Color(0xFFBFEFFF)
                    )
                }
            }
            if (fight.spellEffect == "fire" && fight.spellEffectMs > 0.0) {
                val alpha = (fight.spellEffectMs / 900.0).toFloat().coerceIn(0f, 0.65f)
                Box(
                    Modifier
                        .size(spriteSize)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFFFFB15C).copy(alpha = alpha),
                                    Color(0x66E06A3A).copy(alpha = alpha * 0.6f),
                                    Color.Transparent
                                )
                            ),
                            CircleShape
                        )
                )
            }
            Box(
                Modifier
                    .size(spriteSize)
                    .align(Alignment.BottomCenter)
                    .alpha(flash.value * 0.7f)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFFFFF1D0), Color(0x33FFF1D0), Color.Transparent)
                        ),
                        CircleShape
                    )
            )
            Canvas(Modifier.size(spriteSize).align(Alignment.BottomCenter)) {
                val p = slash.value
                if (p > 0f && p < 1f) {
                    val startX = size.width * 0.12f
                    val startY = size.height * 0.12f
                    val endX = size.width * 0.88f
                    val endY = size.height * 0.88f
                    drawLine(
                        color = Color.White.copy(alpha = (1f - p) * 0.9f),
                        start = Offset(startX, startY),
                        end = Offset(startX + (endX - startX) * p, startY + (endY - startY) * p),
                        strokeWidth = 4.dp.toPx()
                    )
                    drawLine(
                        color = GoldLight.copy(alpha = (1f - p) * 0.5f),
                        start = Offset(startX, startY),
                        end = Offset(startX + (endX - startX) * p, startY + (endY - startY) * p),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }
            floats.forEach { fx ->
                key(fx.id) {
                    Box(Modifier.align(Alignment.Center)) {
                        FloatingNumber(
                            fx,
                            maxWidth = if (fight.isBoss) 100.dp else 78.dp
                        ) { floats.remove(fx) }
                    }
                }
            }
            if (fight.elite) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF2A1A0D))
                        .border(1.dp, Gold, RoundedCornerShape(2.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(stringResource(R.string.scene_elite), fontFamily = Press, fontSize = 6.sp, color = GoldLight)
                }
            }
        }
    }
}

private data class FloatFx(
    val id: Long,
    val amount: Int,
    val sign: String,
    val color: Color,
    val drift: Float,
    val durationMs: Int = 820
)

/** Plafond visuel : jamais plus de 4 nombres vivants par unité. */
private fun addFloat(list: MutableList<FloatFx>, fx: FloatFx) {
    while (list.size >= 4) list.removeAt(0)
    list += fx
}

private fun driftOf(id: Long): Float = ((id % 5) - 2) * 1.5f

@Composable
private fun FloatingNumber(fx: FloatFx, maxWidth: Dp, onDone: () -> Unit) {
    val anim = remember { Animatable(0f) }
    val fontScale = LocalDensity.current.fontScale
    val text = fx.sign + formatFloatNumber(fx.amount)
    // Press Start 2P est monospace : 1 caractère = 1 em. On réduit la taille
    // juste assez pour que le nombre reste dans la boîte du sprite, même à
    // l'échelle de texte maximale.
    val fontSize = (maxWidth.value / (text.length.coerceAtLeast(1) * fontScale))
        .coerceIn(6.5f, 10f)
    LaunchedEffect(Unit) {
        anim.animateTo(1f, tween(fx.durationMs, easing = LinearEasing))
        onDone()
    }
    Text(
        text,
        modifier = Modifier
            .offset(x = fx.drift.dp, y = (12f - 40f * anim.value).dp)
            .alpha((1f - anim.value * 0.85f).coerceIn(0f, 1f)),
        fontFamily = Press,
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Bold,
        color = fx.color,
        style = TextStyle(
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(2f, 2f),
                blurRadius = 4f
            )
        ),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun BossAura(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bossAura")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720), RepeatMode.Reverse),
        label = "pulse"
    )
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xAAFF6B3A).copy(alpha = 0.5f * pulse), Color(0x33FF9448), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

@Composable
private fun FerveurAura(ferveur: Int, animate: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ferveur")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "ferveurPulse"
    )
    val strength = (ferveur / 100f).coerceIn(0.15f, 1f)
    Canvas(modifier) {
        // Sans animation, la lueur reste fixe : aucune lecture de `pulse` dans le
        // dessin, donc plus d'invalidation par frame.
        val pulseValue = if (animate) pulse else 0.78f
        val center = Offset(size.width / 2f, size.height * 0.62f)
        val radius = size.minDimension * 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Ember.copy(alpha = 0.34f * strength * pulseValue),
                    Color(0x22FF6B3A),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
}

@Composable
private fun LevelUpBanner(level: Int, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.horizontalGradient(listOf(GoldLight, Gold, Color(0xFFC8954A))))
            .border(1.dp, GoldLight, RoundedCornerShape(5.dp))
            .padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.scene_level, level), fontFamily = Press, fontSize = 11.sp, color = Ink)
            Text(stringResource(R.string.scene_level_note), fontSize = 6.sp, color = Ink.copy(alpha = 0.7f))
        }
    }
}

/** Silhouette d'un rôdeur : teinte unie, lisible sur le sol sombre du couloir. */
private val Silhouette = Color(0xFF4A3A63)

@Composable
private fun rememberIdleBob(animate: Boolean, label: String): Float {
    val transition = rememberInfiniteTransition(label = label)
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animate) 1f else 0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "${label}Bob"
    )
    return bob
}

/**
 * Le prochain combat n'est tiré qu'au démarrage (`Random.Default`) : on ne peut
 * donc pas annoncer son identité. On montre une silhouette du biome qui sautille,
 * avec la distance restante avant la rencontre, plutôt qu'un couloir vide.
 */
@Composable
private fun WaitingMob(state: GameState, animateDecor: Boolean, modifier: Modifier = Modifier) {
    val pool = remember(state.floor) {
        val biomePool = mobPoolFor(state.floor)
        (biomePool.mid + biomePool.hard + biomePool.easy).ifEmpty { biomePool.easy }
    }
    val template = remember(pool, state.floor, state.nextFight) {
        if (pool.isEmpty()) {
            null
        } else {
            pool[Math.floorMod(state.floor * 7 + state.nextFight / 10, pool.size)]
        }
    }
    val art = template?.let { rememberAsset(it.icon) }
    val bob = rememberIdleBob(animateDecor, "waitingMob")
    val remaining = (state.nextFight - state.distance).roundToInt().coerceAtLeast(1)

    Column(
        modifier = modifier.graphicsLayer {
            translationY = if (animateDecor) -bob * 3.dp.toPx() else 0f
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = null,
                modifier = Modifier.size(102.dp),
                filterQuality = FilterQuality.None,
                colorFilter = ColorFilter.tint(Silhouette, BlendMode.SrcIn)
            )
            Spacer(Modifier.height(3.dp))
        }
        SceneTag(stringResource(R.string.scene_waiting_steps), Ember)
        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.scene_next_fight, remaining), fontSize = 6.sp, color = Muted)
    }
}

@Composable
private fun GateView(
    state: GameState,
    animateDecor: Boolean = false,
    showGuardian: Boolean = true,
    modifier: Modifier = Modifier
) {
    val active = state.distance >= 90 || state.fight?.isBoss == true
    val gateStyle = biomeVisuals(sceneKeyFor(state.floor, biomeKeyFor(state.floor))).gate
    val gatePrefix = when (gateStyle) {
        "runed" -> "env/gate_runed"
        "sealed" -> "env/gate_sealed"
        else -> "env/gate_closed"
    }
    val left = rememberAsset("${gatePrefix}_left.png")
    val middle = rememberAsset("${gatePrefix}_middle.png")
    val right = rememberAsset("${gatePrefix}_right.png")
    val guardian = remember(state.floor) { bossFor(state.floor) }
    val guardianArt = rememberAsset(guardian.icon)
    val guardianBob = rememberIdleBob(animateDecor, "guardian")
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            if (active) {
                // Halo discret derrière le gardien : plus de cadre en pilule.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x33FF6B4A), Color(0x11FF6B4A), Color.Transparent),
                        center = Offset(size.width / 2, size.height * 0.78f),
                        radius = size.width * 0.60f
                    ),
                    radius = size.width * 0.60f,
                    center = Offset(size.width / 2, size.height * 0.78f)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showGuardian) {
                Text(
                    stringResource(R.string.codex_guardian_badge),
                    fontFamily = Press,
                    fontSize = 6.sp,
                    color = if (active) GoldLight else Muted2,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 1.dp)
                )
                Text(
                    creatureNameRes(guardian.name),
                    fontSize = 6.sp,
                    color = if (active) Blood else Muted2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(contentAlignment = Alignment.BottomCenter) {
                val doorWidth = if (showGuardian) 44.dp else 62.dp
                val doorHeight = if (showGuardian) 116.dp else 150.dp
                Row(Modifier.alpha(if (active) 1f else 0.55f)) {
                    listOf(left, middle, right).forEach { bmp ->
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier.width(doorWidth).height(doorHeight),
                                contentScale = ContentScale.FillBounds,
                                filterQuality = FilterQuality.None
                            )
                        }
                    }
                }
                if (showGuardian && guardianArt != null) {
                    Image(
                        bitmap = guardianArt,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .size(96.dp)
                            .graphicsLayer {
                                translationY = if (animateDecor) -guardianBob * 2.dp.toPx() else 0f
                            },
                        filterQuality = FilterQuality.None
                    )
                }
            }
            if (showGuardian && state.mode == "walk" && state.distance < GATE_METERS) {
                val remaining = (GATE_METERS - state.distance).roundToInt().coerceAtLeast(0)
                val waiting = state.stepBank <= 0.0 && state.fight == null
                Text(
                    if (waiting) stringResource(R.string.scene_waiting_steps) else stringResource(R.string.scene_away, remaining),
                    fontSize = 6.sp,
                    color = if (waiting) Ember else Muted,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ConsumablesChip(
    state: GameState,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val count = state.consumables.values.sum()
    val healCooldown = ((state.fight?.healCooldownUntil ?: 0L) -
        GameEngine.gameNow(state)).coerceAtLeast(0L).toDouble()
    val bagDescription = stringResource(R.string.scene_bag_desc)
    Row(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Ink)
            .border(1.dp, if (count > 0) Gold.copy(alpha = 0.5f) else Line, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = bagDescription }
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
            AssetIcon("item/cons_potion_red.png", 15.dp)
            if (healCooldown > 0.0) {
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(
                        color = Blood.copy(alpha = 0.9f),
                        startAngle = -90f,
                        sweepAngle = 360f *
                            (healCooldown / Balance.Target.HEAL_COOLDOWN_MS)
                                .toFloat().coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }
        Spacer(Modifier.width(5.dp))
        Column {
            if (!compact) {
                Text(
                    stringResource(R.string.scene_bag),
                    fontFamily = Press,
                    fontSize = 6.sp,
                    color = GoldLight,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                if (count > 0) "×$count" else stringResource(R.string.scene_empty),
                fontSize = 6.sp,
                color = if (count > 0) Ember else Muted2,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun BuffStrip(state: GameState, modifier: Modifier = Modifier) {
    val clockSource = remember { GameClockSource(state) }
    clockSource.state = state
    var now by remember { mutableLongStateOf(clockSource.now()) }
    val hasBuffs = state.buffs.any { it.expiresAt > now }
    LaunchedEffect(hasBuffs) {
        if (!hasBuffs) return@LaunchedEffect
        while (true) {
            delay(500)
            now = clockSource.now()
        }
    }
    if (!hasBuffs) return
    val active = state.buffs
        .filter { it.expiresAt > now }
        .sortedBy { it.expiresAt }
        .take(6)
    val descriptionParts = mutableListOf<String>()
    for (buff in active) {
        descriptionParts += "${buffLabelRes(buff.label)} ${buffTime(buff.expiresAt - now)}"
    }
    val description = descriptionParts.joinToString(", ")
    val effectsDescription = stringResource(R.string.scene_active_effects, description)
    Row(
        modifier.semantics { contentDescription = effectsDescription },
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        active.forEach { buff ->
            val color = buffColor(buff)
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Ink.copy(alpha = 0.86f))
                    .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${buffLabelRes(buff.label)} ${buffTime(buff.expiresAt - now)}",
                    fontSize = 6.sp,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Largeur plafonnée à 1/3 : on complète la ligne avec des slots vides
        // quand il y a moins de trois effets.
        repeat((3 - active.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
    }
}

private fun buffTime(remainingMs: Long): String {
    val total = (remainingMs / 1000L).coerceAtLeast(0L)
    return if (total < 60L) "${total}s" else "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

private fun buffColor(buff: Buff): Color = when {
    buff.type == "vulnerable" || buff.magnitude < 0.0 -> Blood
    buff.type == "def" -> Color(0xFF86B8D9)
    buff.type == "vit" -> Color(0xFF8FD39B)
    buff.type == "crit" -> GoldLight
    buff.type == "lifesteal" -> Color(0xFFC79BE0)
    buff.type == "regen" -> Color(0xFF9BE0B0)
    else -> Ember
}

@Composable
private fun ChestChip(
    state: GameState,
    onChest: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val chest = state.chest ?: return
    val pending = 1 + state.chestQueue.size
    val chestPendingDescription = stringResource(R.string.scene_chest_pending_desc)
    Row(
        modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Ink)
            .border(1.dp, Gold.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .clickable(onClick = onChest)
            .semantics { contentDescription = chestPendingDescription }
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Gold.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text("C", fontFamily = Press, fontSize = 6.sp, color = GoldLight)
        }
        Spacer(Modifier.width(5.dp))
        Column {
            if (!compact || pending > 1) {
                Text(
                    if (compact) "×$pending"
                    else stringResource(R.string.scene_chest) + (if (pending > 1) " ×$pending" else ""),
                    fontFamily = Press,
                    fontSize = 6.sp,
                    color = GoldLight,
                    maxLines = 1,
                    softWrap = false
                )
            }
            val stalled = state.mode == "chest" && state.stepBank <= 0.0
            Text(
                if (stalled) stringResource(R.string.scene_pending) else formatRemaining(chestRemainingMs(chest)),
                fontSize = 6.sp,
                color = if (stalled) Ember else Muted2,
                maxLines = 1,
                softWrap = false
            )
            if (chest.progress > 0.0) {
                Spacer(Modifier.height(2.dp))
                MiniBar(
                    fraction = (chest.progress / chest.quota).toFloat(),
                    color = Gold,
                    modifier = Modifier.width(if (compact) 40.dp else 58.dp),
                    height = 3.dp
                )
            }
        }
    }
}

@Composable
private fun ChestButton(state: GameState, onChest: () -> Unit, modifier: Modifier = Modifier) {
    val chest = state.chest ?: return
    val chestDescription = stringResource(R.string.scene_chest_desc)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(58.dp)
                .clickable(onClick = onChest)
                .semantics { contentDescription = chestDescription }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRoundRect(
                    color = Color(0x665A3418),
                    topLeft = Offset(w * 0.08f, h * 0.20f),
                    size = Size(w * 0.84f, h * 0.72f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
                drawRect(Color(0xFF6B3F1D), Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.22f))
                drawRect(Color(0xFF4A2A13), Offset(w * 0.12f, h * 0.50f), Size(w * 0.76f, h * 0.36f))
                drawRect(Color(0xFFE8C27A), Offset(w * 0f, h * 0.48f), Size(w, h * 0.10f))
                drawRect(Color(0xFFFFD479), Offset(w * 0.08f, h * 0.16f), Size(w * 0.12f, h * 0.26f))
                drawRect(Color(0xFFFFD479), Offset(w * 0.80f, h * 0.16f), Size(w * 0.12f, h * 0.26f))
                drawRect(Color(0xFF2A1A0E), Offset(w * 0.41f, h * 0.54f), Size(w * 0.18f, h * 0.18f))
                drawRect(Color(0xFFE8C27A), Offset(w * 0.44f, h * 0.57f), Size(w * 0.12f, h * 0.10f))
                drawRect(Color(0xFF2A1A0E), Offset(w * 0.48f, h * 0.60f), Size(w * 0.04f, h * 0.07f))
            }
            if (state.chestQueue.isNotEmpty()) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Gold)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        "×${1 + state.chestQueue.size}",
                        fontFamily = Press,
                        fontSize = 6.sp,
                        color = Ink
                    )
                }
            }
        }
        if (chest.progress > 0) {
            MiniBar(
                fraction = (chest.progress / chest.quota).toFloat(),
                color = Gold,
                modifier = Modifier.width(52.dp),
                height = 3.dp
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            formatRemaining(chestRemainingMs(chest)),
            fontSize = 6.sp,
            color = Ember
        )
    }
}

@Composable
private fun BottomHud(
    state: GameState,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        BuffStrip(state, Modifier.fillMaxWidth().padding(horizontal = 10.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
        Row(
            Modifier
                .weight(1.15f)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.84f))
                .border(1.dp, Gold.copy(alpha = 0.18f), RoundedCornerShape(4.dp))
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlameIcon(Modifier.size(11.dp))
            Spacer(Modifier.width(5.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.scene_fervour), fontSize = 6.5.sp, color = Muted)
                    Text("${state.ferveur}", fontFamily = Press, fontSize = 6.5.sp, color = Ember)
                }
                MiniBar(state.ferveur / 100f, Ember, Modifier.fillMaxWidth(), height = 3.dp)
                Spacer(Modifier.height(3.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.scene_reserve), fontSize = 6.5.sp, color = Muted)
                    Text(
                        formatCompact(state.stepBank.toInt()),
                        fontFamily = Press,
                        fontSize = 6.5.sp,
                        color = GoldLight,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MiniBar(
                    (state.stepBank / 4000.0).toFloat().coerceIn(0f, 1f),
                    Gold,
                    Modifier.fillMaxWidth(),
                    height = 3.dp
                )
            }
            if (!compact) {
                Spacer(Modifier.width(4.dp))
                Text(tierLabelRes(state.ferveur), fontSize = 6.sp, color = Ember)
            }
        }
        Row(
            Modifier
                .weight(0.85f)
                .clip(RoundedCornerShape(4.dp))
                .background(Ink.copy(alpha = 0.84f))
                .border(1.dp, Gold.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssetIcon("item/boots4_green.png", 12.dp)
            Spacer(Modifier.width(5.dp))
            Column {
                Text(
                    formatCompact(state.stepsToday),
                    fontFamily = Press,
                    fontSize = 7.sp,
                    color = Parchment,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(stringResource(R.string.scene_steps_today), fontSize = 6.sp, color = Muted)
            }
        }
        }
    }
}

@Composable
private fun SpellDock(
    state: GameState,
    onCast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var confirmSmite by remember { mutableStateOf(false) }
    val fight = state.fight ?: return
    BackHandler(enabled = expanded || confirmSmite) {
        if (confirmSmite) confirmSmite = false else expanded = false
    }
    val ready = listOf("ice", "fire", "smite").count { GameEngine.spellAvailable(state, it) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (expanded) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(Ink.copy(alpha = 0.94f))
                    .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(7.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpellButton(state, fight, "ice", R.string.spell_ice, Color(0xFF6FB7D9)) {
                    expanded = false
                    onCast("ice")
                }
                SpellButton(state, fight, "fire", R.string.spell_fire, Color(0xFFE06A3A)) {
                    expanded = false
                    onCast("fire")
                }
                SpellButton(state, fight, "smite", R.string.spell_smite, Color(0xFFE8C766)) {
                    confirmSmite = true
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Ink.copy(alpha = 0.90f))
                .border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.spell_title),
                fontFamily = Press,
                fontSize = 6.sp,
                color = Gold,
                letterSpacing = 0.5.sp
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "$ready/3",
                fontFamily = Press,
                fontSize = 6.sp,
                color = if (ready > 0) GoldLight else Muted2
            )
        }
    }

    if (confirmSmite) {
        AppDialog(onDismissRequest = { confirmSmite = false }) {
            Box(
                Modifier.fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF251A31), Color(0xFF130E1C))
                            )
                        )
                        .border(1.dp, Gold.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.spell_smite_title),
                        fontFamily = Press,
                        fontSize = 12.sp,
                        color = GoldLight
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(
                            R.string.spell_smite_text,
                            formatCompact(GameEngine.spellCost("smite", state.floor)),
                            localizedCreature(fight.enemyName)
                        ),
                        fontSize = 7.sp,
                        color = Parchment,
                        textAlign = TextAlign.Center,
                        lineHeight = 10.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    GoldButton(
                        stringResource(R.string.spell_smite_confirm),
                        Modifier.fillMaxWidth()
                    ) {
                        confirmSmite = false
                        expanded = false
                        onCast("smite")
                    }
                    Spacer(Modifier.height(6.dp))
                    OverlayAction(
                        stringResource(R.string.spell_cancel),
                        Modifier.fillMaxWidth(),
                        onClick = { confirmSmite = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun SpellButton(
    state: GameState,
    fight: FightData,
    kind: String,
    nameRes: Int,
    accent: Color,
    onClick: () -> Unit
) {
    val cost = GameEngine.spellCost(kind, state.floor)
    val used = GameEngine.spellUsed(fight, kind)
    val forbidden = !GameEngine.spellAllowedHere(state, kind)
    val enough = state.stepBank >= cost
    val enabled = GameEngine.spellAvailable(state, kind)
    val unavailable = used || forbidden || !enough
    val status = when {
        used -> stringResource(R.string.spell_used)
        forbidden -> stringResource(R.string.spell_forbidden)
        !enough -> stringResource(R.string.spell_insufficient)
        else -> ""
    }
    val icon = when (kind) {
        "ice" -> "mon/orb_of_ice.png"
        "fire" -> "mon/orb_of_fire.png"
        else -> "mon/spell_smite.png"
    }
    val label = stringResource(nameRes)
    Column(
        Modifier
            .widthIn(min = 46.dp)
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (unavailable) Panel.copy(alpha = 0.5f) else Panel2)
            .border(
                1.dp,
                if (unavailable) Line2 else accent.copy(alpha = 0.75f),
                RoundedCornerShape(5.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Panel3),
            contentAlignment = Alignment.Center
        ) {
            AssetImage(
                icon,
                Modifier.size(21.dp).alpha(if (unavailable) 0.3f else 1f)
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            formatCompact(cost),
            fontFamily = Press,
            fontSize = 6.sp,
            color = if (used) Muted2 else if (!enough) Blood else accent,
            maxLines = 1
        )
        Text(
            status,
            fontFamily = Press,
            fontSize = 6.sp,
            color = if (used) Muted2 else Blood,
            maxLines = 1
        )
    }
}

@Composable
private fun FireSpellFx(fight: FightData, modifier: Modifier = Modifier) {
    val alpha = (fight.spellEffectMs / 900.0).toFloat().coerceIn(0f, 1f)
    Canvas(modifier) {
        val center = Offset(size.width * 0.78f, size.height * 0.48f)
        drawRect(Color(0xFFFF7A2E).copy(alpha = 0.10f * alpha))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD08A).copy(alpha = 0.70f * alpha),
                    Color(0xFFFF6A24).copy(alpha = 0.35f * alpha),
                    Color.Transparent
                ),
                center = center,
                radius = size.minDimension * 0.30f
            ),
            radius = size.minDimension * 0.30f,
            center = center
        )
        repeat(12) { index ->
            val angle = index * 0.73f
            val radius = size.minDimension * (0.10f + 0.012f * index)
            val x = center.x + cos(angle) * radius
            val y = center.y - (1f - alpha) * size.minDimension * 0.16f - sin(angle) * radius * 0.45f
            drawCircle(
                Color(0xFFFFB35C).copy(alpha = alpha * (0.35f + 0.04f * index)),
                radius = (2.5f + (index % 3).toFloat()).dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun SmiteSpellFx(fight: FightData, modifier: Modifier = Modifier) {
    val alpha = (fight.spellEffectMs / 1_200.0).toFloat().coerceIn(0f, 1f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color.Black.copy(alpha = 0.28f * alpha))
            val top = size.width * 0.54f
            val targetX = size.width * 0.78f
            val targetY = size.height * 0.60f
            var previousX = top
            var previousY = 0f
            val segments = 7
            repeat(segments) { index ->
                val ratio = (index + 1f) / segments
                val jitter = if (index == segments - 1) 0f else {
                    if (index % 2 == 0) -1f else 1f
                } * size.width * 0.035f
                val x = top + (targetX - top) * ratio + jitter
                val y = targetY * ratio
                drawLine(
                    Color(0xFFFFF3B0).copy(alpha = alpha),
                    Offset(previousX, previousY),
                    Offset(x, y),
                    strokeWidth = 5.dp.toPx()
                )
                drawLine(
                    Color.White.copy(alpha = alpha * 0.9f),
                    Offset(previousX, previousY),
                    Offset(x, y),
                    strokeWidth = 2.dp.toPx()
                )
                previousX = x
                previousY = y
            }
            drawCircle(
                Color(0xFFFFE38A).copy(alpha = 0.35f * alpha),
                radius = 44.dp.toPx(),
                center = Offset(targetX, targetY)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AssetImage(
                "mon/curse_skull.png",
                Modifier.size(72.dp).alpha(alpha)
            )
            Text(
                stringResource(R.string.spell_smite_stamp),
                fontFamily = Press,
                fontSize = 20.sp,
                color = Color(0xFFFFE38A).copy(alpha = alpha),
                letterSpacing = 3.sp
            )
        }
    }
}

@Composable
private fun BossBanner(state: GameState, modifier: Modifier = Modifier) {
    val fight = state.fight ?: return
    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Ink.copy(alpha = 0.95f))
            .border(1.dp, Blood, RoundedCornerShape(4.dp))
            .padding(vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                stringResource(
                    R.string.scene_boss_banner,
                    // enemyName porte déjà le modificateur (« · RÉGÉNÉRANT »).
                    localizedCreature(fight.enemyName),
                    "",
                    fight.enemyLevel
                ),
                fontSize = 6.sp,
                lineHeight = 7.sp,
                color = Blood,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bandeau de gardien compact, utilisé en paysage : une seule ligne, hauteur
 * réduite, inséré dans la rangée haute pour ne pas rogner la zone de jeu.
 */
@Composable
private fun CompactBossBanner(state: GameState, modifier: Modifier = Modifier) {
    val fight = state.fight ?: return
    Box(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(Ink.copy(alpha = 0.95f))
            .border(1.dp, Blood, RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(
                R.string.scene_boss_banner,
                // Version compacte : nom de base seulement ; la plaque affiche
                // déjà le modificateur, qui ne tiendrait pas sur une ligne.
                localizedCreature(fight.enemyName.substringBefore(" · ")),
                "",
                fight.enemyLevel
            ),
            fontSize = 6.sp,
            lineHeight = 7.sp,
            color = Blood,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SceneTag(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(2.dp))
            .background(Ink.copy(alpha = 0.88f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text,
            fontSize = 6.sp,
            lineHeight = 7.sp,
            letterSpacing = 0.5.sp,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FlameIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, 0f)
            quadraticBezierTo(w * 0.74f, h * 0.24f, w * 0.70f, h * 0.44f)
            quadraticBezierTo(w * 0.88f, h * 0.40f, w * 0.92f, h * 0.64f)
            quadraticBezierTo(w * 0.96f, h * 0.92f, w * 0.50f, h)
            quadraticBezierTo(w * 0.04f, h * 0.92f, w * 0.08f, h * 0.64f)
            quadraticBezierTo(w * 0.12f, h * 0.40f, w * 0.30f, h * 0.44f)
            quadraticBezierTo(w * 0.26f, h * 0.24f, w * 0.50f, 0f)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(GoldLight, Ember, Color(0xFF8F2D19))))
    }
}


private fun abilityFlashColor(id: String): Color = when (id) {
    "edit" -> Gold
    "serment" -> Color(0xFFC34D7A)
    "jugement", "verdict" -> Ember
    "shield" -> GoldDeep
    "drain", "rupture" -> Blood
    "acid" -> Green
    "breath" -> Blue
    else -> Blood
}

private fun abilitySound(id: String): String = when (id) {
    "edit" -> "spell_bell"
    "serment" -> "spell_ice"
    "jugement", "verdict", "rupture" -> "crit"
    "shield" -> "spell_bell"
    else -> "boss"
}
