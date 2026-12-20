plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val keystorePropertiesFile = rootProject.file("../.keystore/keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
// Keystore debug du dépôt : garde la compatibilité avec l'APK debug déjà installé.
val debugKeystoreFile = rootProject.file("../.keystore/debug.keystore")

android {
    namespace = "com.brunothesatellite.idlesteprpg"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.brunothesatellite.idlesteprpg"
        minSdk = 34
        targetSdk = 36
        versionCode = 118
        versionName = "0.38.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher"
        manifestPlaceholders["appIconRound"] = "@mipmap/ic_launcher_round"
    }

    flavorDimensions += "distribution"

    productFlavors {
        // Distribution GitHub : APK signé avec la clé release, mise à jour
        // intégrée depuis les releases GitHub.
        create("github") {
            dimension = "distribution"
            buildConfigField("boolean", "PLAY_DISTRIBUTION", "false")
        }
        // Distribution Play : aucun installateur d'APK, aucune vérification de
        // mise à jour GitHub. Play gère les mises à jour.
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "PLAY_DISTRIBUTION", "true")
        }
    }

    assetPacks.add(":soundtrack_pack")

    sourceSets {
        // Les APK GitHub ne contiennent pas les asset packs : on réinjecte la
        // bande son du module pour qu'ils restent autonomes.
        getByName("github") {
            assets.srcDir(rootProject.file("soundtrack_pack/src/main/assets"))
        }
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = rootProject.file("../.keystore/" + keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
        // Utilise le keystore debug du dépôt s'il est présent. Sinon, Gradle
        // reprend la clé debug Android standard.
        if (debugKeystoreFile.exists()) {
            create("debugProject") {
                storeFile = debugKeystoreFile
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("debugProject")?.let { signingConfig = it }
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Copie de test installable à côté de la version de production.
            manifestPlaceholders["appIcon"] = "@mipmap/ic_launcher_test"
            manifestPlaceholders["appIconRound"] = "@mipmap/ic_launcher_test_round"
        }
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "wav"
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.browser:browser:1.8.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Play Asset Delivery : lecture du pack soundtrack_pack en fast-follow.
    // Dépendance strictement limitée au flavor play : l'APK GitHub ne doit
    // contenir aucune classe de com.google.android.play.core.
    "playImplementation"("com.google.android.play:asset-delivery:2.3.0")
    // asset-delivery 2.3.0 tire androidx.fragment:fragment 1.1.0 (obsolète pour
    // Google Play). La mise à niveau reste limitée au flavor play pour ne pas
    // embarquer Fragment dans l'APK GitHub.
    "playImplementation"("androidx.fragment:fragment:1.8.9")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.json:json:20231013")
}

// Compteurs du Codex et version de l'application injectés dans le manuel au
// build : le HTML publié et l'asset embarqué restent alignés sur le projet,
// sans script externe.
val manualTemplate = rootProject.file("../manuel/index.template.html")
val manualTemplateEn = rootProject.file("../manuel/index.en.template.html")
val manualRepo = rootProject.file("../manuel/index.html")
val manualRepoEn = rootProject.file("../manuel/en/index.html")
val manualAsset = file("src/main/assets/manuel/index.html")
val manualAssetEn = file("src/main/assets/manuel/en/index.html")
val manualImages = rootProject.file("../manuel/images")
val manualImagesEn = rootProject.file("../manuel/en/images")
val manualAssetImages = file("src/main/assets/manuel/images")
val manualAssetImagesEn = file("src/main/assets/manuel/en/images")
val guideTemplate = rootProject.file("../guide-complet/index.template.html")
val guideTemplateEn = rootProject.file("../guide-complet/index.en.template.html")
val guideRepo = rootProject.file("../guide-complet/index.html")
val guideRepoEn = rootProject.file("../guide-complet/en/index.html")
val modelSource = file(
    "src/main/java/com/brunothesatellite/idlesteprpg/engine/Model.kt"
)
val catalogSource = file(
    "src/main/java/com/brunothesatellite/idlesteprpg/ui/ContentCatalog.kt"
)
val stringsEn = file("src/main/res/values/strings.xml")
val stringsFr = file("src/main/res/values-fr/strings.xml")
val monSprites = file("src/main/assets/mon")
val guideSprites = rootProject.file("../guide-complet/mon")
val appVersionName = android.defaultConfig.versionName ?: "0.0.0"

val generateManual by tasks.registering {
    inputs.file(modelSource)
    inputs.file(manualTemplate)
    inputs.file(manualTemplateEn)
    inputs.dir(manualImages)
    inputs.dir(manualImagesEn)
    inputs.property("versionName", appVersionName)
    outputs.file(manualRepo)
    outputs.file(manualRepoEn)
    outputs.file(manualAsset)
    outputs.file(manualAssetEn)
    outputs.dir(manualAssetImages)
    outputs.dir(manualAssetImagesEn)

    doLast {
        val model = modelSource.readText()
        val mobCount = Regex("MobTemplate\\(\"([^\"]+)\"")
            .findAll(model)
            .map { it.groupValues[1] }
            .toSet()
            .size
        val bossCount = Regex("BossTemplate\\(\"([^\"]+)\"")
            .findAll(model)
            .map { it.groupValues[1] }
            .toSet()
            .size
        val setsBlock = Regex("val ITEM_SETS = listOf\\(([\\s\\S]*?)\\)")
            .find(model)
            ?.groupValues
            ?.get(1)
            .orEmpty()
        val setCount = Regex("\"([^\"]+)\"").findAll(setsBlock).count()
        fun render(template: File): String = template.readText()
            .replace("{{MOB_COUNT}}", mobCount.toString())
            .replace("{{BOSS_COUNT}}", bossCount.toString())
            .replace("{{SET_COUNT}}", setCount.toString())
            .replace("{{APP_VERSION}}", appVersionName)

        val html = render(manualTemplate)
        manualRepo.writeText(html)
        manualAsset.parentFile.mkdirs()
        manualAsset.writeText(html)

        val htmlEn = render(manualTemplateEn)
        manualRepoEn.parentFile.mkdirs()
        manualRepoEn.writeText(htmlEn)
        manualAssetEn.parentFile.mkdirs()
        manualAssetEn.writeText(htmlEn)

        manualAssetImagesEn.deleteRecursively()
        manualImagesEn.copyRecursively(manualAssetImagesEn, overwrite = true)
        manualAssetImages.deleteRecursively()
        manualImages.copyRecursively(manualAssetImages, overwrite = true)
    }
}

val generateFullGuide by tasks.registering {
    inputs.file(modelSource)
    inputs.file(catalogSource)
    inputs.file(stringsEn)
    inputs.file(stringsFr)
    inputs.dir(monSprites)
    inputs.file(guideTemplate)
    inputs.file(guideTemplateEn)
    inputs.property("versionName", appVersionName)
    outputs.file(guideRepo)
    outputs.file(guideRepoEn)
    outputs.dir(guideSprites)

    doLast {
        val model = modelSource.readText()
        val mobCount = Regex("MobTemplate\\(\"([^\"]+)\"")
            .findAll(model)
            .map { it.groupValues[1] }
            .toSet()
            .size
        val bossCount = Regex("BossTemplate\\(\"([^\"]+)\"")
            .findAll(model)
            .map { it.groupValues[1] }
            .toSet()
            .size
        val setsBlock = Regex("val ITEM_SETS = listOf\\(([\\s\\S]*?)\\)")
            .find(model)
            ?.groupValues
            ?.get(1)
            .orEmpty()
        val setCount = Regex("\"([^\"]+)\"").findAll(setsBlock).count()

        // --- Annexe : ensembles, mêmes sources que le jeu ---
        val setKeys = Regex("\"([^\"]+)\"").findAll(setsBlock)
            .map { it.groupValues[1] }
            .toList()
        val baseSetKeys = setKeys.take(11)
        val biomeSetsBlock = Regex("val BIOME_SETS = mapOf\\(([\\s\\S]*?)\\n\\)")
            .find(model)?.groupValues?.get(1).orEmpty()
        val biomeSets = Regex("\"([^\"]+)\" to listOf\\(([^)]*)\\)")
            .findAll(biomeSetsBlock)
            .associate { match ->
                val sets = Regex("\"([^\"]+)\"").findAll(match.groupValues[2])
                    .map { it.groupValues[1] }
                    .toList()
                match.groupValues[1] to sets
            }
        val bonusBlock = Regex(
            "fun setBonusDescription\\(name: String, pieces: Int\\): String \\{([\\s\\S]*?)\\n\\}"
        ).find(model)?.groupValues?.get(1).orEmpty()
        val bonusMap = Regex(
            "\"([^\"]+)\" -> if \\(pieces >= 6\\) \"([^\"]*)\" else if \\(pieces >= 4\\) \"([^\"]*)\" else \"([^\"]*)\""
        ).findAll(bonusBlock).associate {
            it.groupValues[1] to Triple(
                it.groupValues[2],
                it.groupValues[3],
                it.groupValues[4]
            )
        }

        // --- Annexe : codex complet, extrait des mêmes sources que le jeu ---
        fun xmlStrings(source: File): Map<String, String> =
            Regex("<string name=\"([^\"]+)\"[^>]*>(.*?)</string>", setOf(RegexOption.DOT_MATCHES_ALL))
                .findAll(source.readText())
                .associate { match ->
                    val value = match.groupValues[2]
                        .replace("\\'", "'")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                    match.groupValues[1] to value
                }

        val labelsFr = xmlStrings(stringsFr)
        val labelsEn = xmlStrings(stringsEn)
        val nameToRes = Regex(
            "\"([^\"]+)\"\\s*->\\s*res\\.getString\\(R\\.string\\.(content_creature_\\w+)\\)"
        ).findAll(catalogSource.readText()).associate { it.groupValues[1] to it.groupValues[2] }

        fun displayName(raw: String, labels: Map<String, String>): String {
            val key = nameToRes[raw] ?: return raw
            return labels[key] ?: raw
        }

        val biomeFloors = Regex("BiomeDefinition\\(\"([^\"]+)\",\\s*\"[^\"]+\",\\s*(\\d+)")
            .findAll(model)
            .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        val biomeNames = Regex("BiomeDefinition\\(\"([^\"]+)\",\\s*\"([^\"]+)\"")
            .findAll(model)
            .associate { it.groupValues[1] to it.groupValues[2] }
        val biomeOrder = biomeFloors.entries.sortedBy { it.value }.map { it.key }
        val poolKeyByPrefix = mapOf(
            "CRYPT" to "crypts",
            "CATACOMB" to "catacombs",
            "ASH" to "ash",
            "FORGE" to "forge",
            "PEAK" to "peaks",
            "WOOD" to "woods",
            "ABYSS" to "abyss",
            "THRONE" to "throne"
        )
        val mobRegex = Regex("MobTemplate\\(\\s*\"([^\"]+)\",\\s*\"([^\"]+)\"[^)]*\\)")
        val bossRegex = Regex("BossTemplate\\(\\s*\"([^\"]+)\",\\s*\"([^\"]+)\"[^)]*\\)")
        val poolRegex = Regex(
            "val ([A-Z]+)_POOL = MobPool\\(\\s*" +
                "easy = listOf\\((.*?)\\n    \\),\\s*" +
                "mid = listOf\\((.*?)\\n    \\),\\s*" +
                "hard = listOf\\((.*?)\\n    \\),\\s*" +
                "bosses = listOf\\((.*?)\\n    \\)\\s*\\)",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )

        val pools = mutableMapOf<String, Pair<List<Pair<String, String>>, List<Pair<String, String>>>>()
        poolRegex.findAll(model).forEach { match ->
            val key = poolKeyByPrefix[match.groupValues[1]] ?: return@forEach
            val mobs = (2..4).flatMap { index ->
                mobRegex.findAll(match.groupValues[index]).map {
                    it.groupValues[1] to it.groupValues[2]
                }.toList()
            }.distinctBy { it.first }
            val bosses = bossRegex.findAll(match.groupValues[5]).map {
                it.groupValues[1] to it.groupValues[2]
            }.toList().distinctBy { it.first }
            pools[key] = mobs to bosses
        }

        val extPoolRegex = Regex(
            "\"([^\"]+)\" to MobPool\\(\\s*" +
                "easy = listOf\\((.*?)\\n        \\),\\s*" +
                "mid = listOf\\((.*?)\\n        \\),\\s*" +
                "hard = listOf\\((.*?)\\n        \\),\\s*" +
                "bosses = listOf\\((.*?)\\n        \\)\\s*\\)",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        extPoolRegex.findAll(model).forEach { match ->
            val key = match.groupValues[1]
            val mobs = (2..4).flatMap { index ->
                mobRegex.findAll(match.groupValues[index]).map {
                    it.groupValues[1] to it.groupValues[2]
                }.toList()
            }.distinctBy { it.first }
            val bosses = bossRegex.findAll(match.groupValues[5]).map {
                it.groupValues[1] to it.groupValues[2]
            }.toList().distinctBy { it.first }
            if (mobs.isNotEmpty()) pools[key] = mobs to bosses
        }

        val specialBlock = Regex(
            "val SPECIAL_BOSSES = listOf\\((.*?)\\n\\)",
            setOf(RegexOption.DOT_MATCHES_ALL)
        ).find(model)?.groupValues?.get(1).orEmpty()
        val specialBosses = bossRegex.findAll(specialBlock)
            .map { it.groupValues[1] to it.groupValues[2] }
            .toList()
            .distinctBy { it.first }
        val milestoneFloors = Regex(
            "fun specialBossFloor\\(name: String\\): Int\\? = when \\(name\\) \\{(.*?)else",
            setOf(RegexOption.DOT_MATCHES_ALL)
        ).find(model)?.groupValues?.get(1).orEmpty().let { block ->
            Regex("\"([^\"]+)\"\\s*->\\s*(\\d+)").findAll(block)
                .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        }
        val milestoneSteps = Regex(
            "fun specialBossStep\\(name: String\\): Int\\? = when \\(name\\) \\{(.*?)else",
            setOf(RegexOption.DOT_MATCHES_ALL)
        ).find(model)?.groupValues?.get(1).orEmpty().let { block ->
            Regex("\"([^\"]+)\"\\s*->\\s*(\\d+)").findAll(block)
                .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        }
        val poolBossNames = pools.values.flatMap { it.second }.map { it.first }.toSet()
        val milestoneBosses = specialBosses
            .filter { it.first !in poolBossNames }
            .sortedBy { milestoneFloors[it.first] ?: Int.MAX_VALUE }

        val totalMobs = pools.values.flatMap { it.first }.distinctBy { it.first }.size
        val totalBosses = (pools.values.flatMap { it.second } + specialBosses)
            .distinctBy { it.first }.size

        fun renderCodex(lang: String, spritePrefix: String): String {
            val labels = if (lang == "fr") labelsFr else labelsEn
            val creatures = if (lang == "fr") "créatures" else "creatures"
            val guardians = if (lang == "fr") "gardiens" else "guardians"
            val biomes = if (lang == "fr") "biomes" else "biomes"
            val floorWord = if (lang == "fr") "palier" else "floor"
            val milestoneTitle = if (lang == "fr") "GARDIENS DE JALON" else "MILESTONE GUARDIANS"
            val milestoneNote = if (lang == "fr") {
                "Ces gardiens apparaissent à des paliers fixes, en dehors de la rotation des biomes. La Mère des Abysses revient aux paliers 25, 75, 125…"
            } else {
                "These guardians appear at fixed floors, outside the biome rotation. The Mother of the Abyss returns at floors 25, 75, 125…"
            }
            val sb = StringBuilder()
            sb.append("<div class=\"kpi\">\n")
            sb.append("  <div><b>").append(totalMobs).append("</b><span>").append(creatures)
                .append("</span></div>\n")
            sb.append("  <div><b>").append(totalBosses).append("</b><span>").append(guardians)
                .append("</span></div>\n")
            sb.append("  <div><b>").append(pools.size).append("</b><span>").append(biomes)
                .append("</span></div>\n")
            sb.append("</div>\n")

            biomeOrder.forEach { key ->
                val pool = pools[key] ?: return@forEach
                val mobs = pool.first
                val bosses = pool.second
                val biomeName = labels["dashboard_biome_$key"] ?: biomeNames[key] ?: key.uppercase()
                val floor = biomeFloors[key] ?: 1
                sb.append("<div class=\"codex-biome\">\n")
                sb.append("  <div class=\"codex-head\"><h3>").append(biomeName)
                    .append("</h3><span class=\"meta\">").append(floorWord).append(" ")
                    .append(floor).append(" · ").append(mobs.size).append(" ").append(creatures)
                    .append(" · ").append(bosses.size).append(" ").append(guardians)
                    .append("</span></div>\n")
                sb.append("  <div class=\"codex-mobs\">\n")
                mobs.forEach { (raw, icon) ->
                    sb.append("    <div class=\"codex-mob\"><img src=\"").append(spritePrefix)
                        .append(icon).append("\" alt=\"").append(displayName(raw, labels))
                        .append("\" loading=\"lazy\"><span>").append(displayName(raw, labels))
                        .append("</span></div>\n")
                }
                sb.append("  </div>\n")
                if (bosses.isNotEmpty()) {
                    sb.append("  <div class=\"codex-guardians\">\n")
                    sb.append("    <h4>").append(if (lang == "fr") "GARDIENS" else "GUARDIANS")
                        .append("</h4>\n")
                    sb.append("    <div class=\"codex-mobs\">\n")
                    bosses.forEach { (raw, icon) ->
                        sb.append("      <div class=\"codex-mob boss\"><img src=\"").append(spritePrefix)
                            .append(icon).append("\" alt=\"").append(displayName(raw, labels))
                            .append("\" loading=\"lazy\"><span>").append(displayName(raw, labels))
                            .append("</span></div>\n")
                    }
                    sb.append("    </div>\n")
                    sb.append("  </div>\n")
                }
                sb.append("</div>\n")
            }

            if (milestoneBosses.isNotEmpty()) {
                sb.append("<div class=\"codex-biome codex-milestone\">\n")
                sb.append("  <div class=\"codex-head\"><h3>").append(milestoneTitle)
                    .append("</h3></div>\n")
                sb.append("  <p class=\"meta\">").append(milestoneNote).append("</p>\n")
                sb.append("  <div class=\"codex-mobs\">\n")
                milestoneBosses.forEach { (raw, icon) ->
                    val floor = milestoneFloors[raw]
                    val step = milestoneSteps[raw]
                    sb.append("    <div class=\"codex-mob boss\"><img src=\"").append(spritePrefix)
                        .append(icon).append("\" alt=\"").append(displayName(raw, labels))
                        .append("\" loading=\"lazy\"><span>").append(displayName(raw, labels))
                    val floorLabel = if (floor != null && step != null) {
                        if (lang == "fr") {
                            "paliers $floor, ${floor + step}, ${floor + 2 * step}…"
                        } else {
                            "floors $floor, ${floor + step}, ${floor + 2 * step}…"
                        }
                    } else if (floor != null) {
                        "$floorWord $floor"
                    } else {
                        null
                    }
                    if (floorLabel != null) {
                        sb.append("<small>").append(floorLabel).append("</small>")
                    }
                    sb.append("</span></div>\n")
                }
                sb.append("  </div>\n")
                sb.append("</div>\n")
            }
            return sb.toString()
        }

        fun escapeHtml(value: String): String = value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")

        fun englishBonus(value: String): String = value
            .replace("PV/s", "HP/s")
            .replace("ATQ", "ATK")
            .replace("PV", "HP")
            .replace("VIT", "SPD")
            .replace("dégâts gardiens", "guardian damage")
            .replace("dégâts critiques", "critical damage")
            .replace("dégâts crit.", "critical damage")
            .replace("dégâts", "damage")
            .replace("vol de vie", "lifesteal")
            .replace("crit.", "crit")
            .replace("réduction", "reduction")
            .replace("gardiens", "guardian damage")
            .replace("−", "-")
            .replace(Regex("(\\d),(\\d)")) { match ->
                match.groupValues[1] + "." + match.groupValues[2]
            }
            .replace(" %", "%")

        val allFloors = biomeOrder.mapNotNull { biomeFloors[it] }.distinct().sorted()

        fun floorRangesFor(setName: String): List<IntRange> {
            val starts = biomeSets.filterValues { setName in it }.keys
                .mapNotNull { biomeFloors[it] }
                .distinct()
                .sorted()
            val ranges = mutableListOf<IntRange>()
            for (start in starts) {
                val next = allFloors.firstOrNull { it > start }
                val end = if (next == null) 9999 else next - 1
                val last = ranges.lastOrNull()
                if (last != null && start <= last.last + 1) {
                    ranges[ranges.size - 1] = last.first..maxOf(last.last, end)
                } else {
                    ranges += start..end
                }
            }
            return ranges
        }

        fun renderSets(lang: String): String {
            val isFr = lang == "fr"
            val labels = if (isFr) labelsFr else labelsEn
            val setHeader = if (isFr) "Ensemble" else "Set"
            val sourceHeader = if (isFr) "Série / Paliers" else "Series / Floors"
            val bonusHeader = if (isFr) "Bonus (2 / 4 / 6 pièces)" else "Bonus (2 / 4 / 6 pieces)"
            val sb = StringBuilder()
            sb.append("<table class=\"stack\">\n")
            sb.append("  <tr><th>").append(setHeader).append("</th><th>").append(sourceHeader)
                .append("</th><th>").append(bonusHeader).append("</th></tr>\n")
            setKeys.forEachIndexed { index, key ->
                val name = labels["dashboard_set_$key"] ?: key.uppercase()
                val kind = if (index < baseSetKeys.size) "Base" else "Extension"
                val ranges = floorRangesFor(key)
                val floors = if (ranges.isEmpty()) {
                    "—"
                } else {
                    ranges.joinToString(" · ") { range ->
                        if (range.last >= 9999) "${range.first}+" else "${range.first}–${range.last}"
                    }
                }
                val bonus = bonusMap[key] ?: Triple("", "", "")
                fun bonusText(value: String): String {
                    val translated = if (isFr) value else englishBonus(value)
                    return if (translated.isBlank()) "—" else escapeHtml(translated)
                }
                val bonusCell = "<strong>2</strong> : " + bonusText(bonus.third) +
                    "<br><strong>4</strong> : " + bonusText(bonus.second) +
                    "<br><strong>6</strong> : " + bonusText(bonus.first)
                sb.append("  <tr><td><strong>").append(escapeHtml(name))
                    .append("</strong></td><td data-label=\"").append(sourceHeader).append("\">")
                    .append(escapeHtml(kind)).append(" · ").append(escapeHtml(floors))
                    .append("</td><td data-label=\"").append(bonusHeader).append("\">")
                    .append(bonusCell).append("</td></tr>\n")
            }
            sb.append("</table>\n")
            return sb.toString()
        }

        fun render(template: File): String = template.readText()
            .replace("{{MOB_COUNT}}", mobCount.toString())
            .replace("{{BOSS_COUNT}}", bossCount.toString())
            .replace("{{SET_COUNT}}", setCount.toString())
            .replace("{{APP_VERSION}}", appVersionName)

        guideRepo.writeText(
            render(guideTemplate)
                .replace("{{CODEX}}", renderCodex("fr", ""))
                .replace("{{SETS}}", renderSets("fr"))
        )
        guideRepoEn.parentFile.mkdirs()
        guideRepoEn.writeText(
            render(guideTemplateEn)
                .replace("{{CODEX}}", renderCodex("en", "../"))
                .replace("{{SETS}}", renderSets("en"))
        )
        guideSprites.deleteRecursively()
        monSprites.copyRecursively(guideSprites, overwrite = true)
    }
}

tasks.named("preBuild") {
    dependsOn(generateManual, generateFullGuide)
}
