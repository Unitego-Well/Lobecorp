@file:Suppress("AvoidDuplicateDependencies")

import com.zhongbai233.bench.gradle.VerifyBenchReportTask
import com.zhongbai233.bench.gradle.CollectBenchArtifactsTask
import com.zhongbai233.bench.gradle.PrepareBenchServerWorldTask
import com.zhongbai233.bench.gradle.PrepareBenchClientOptionsTask
import org.gradle.api.plugins.ExtensionAware
import org.jetbrains.gradle.ext.Application
import org.jetbrains.gradle.ext.Gradle
import org.jetbrains.gradle.ext.IdeaExtPlugin
import org.jetbrains.gradle.ext.ProjectSettings
import org.jetbrains.gradle.ext.RunConfigurationContainer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Properties

plugins {
    `java-library`
    `maven-publish`
    idea
    alias(libs.plugins.moddev)
    alias(libs.plugins.mixinmcpdecompile)
    alias(libs.plugins.minecraftbench)
}

tasks.wrapper {
    distributionType = Wrapper.DistributionType.BIN
}

// 开发运行类路径与MCP
val photonBenchEnabled = providers.gradleProperty("photonBench").map(String::toBoolean).orElse(false)
val photonPreviewFx = providers.gradleProperty("photonPreviewFx")
val photonVisualScenario = "lobecorp.photon-10-quiet-laser3-visual"
val riftBenchScenario = "lobecorp.photon-rift-sampling"
val riftBenchCase = providers.gradleProperty("riftBenchCase").orNull
val riftBenchSampling = providers.gradleProperty("riftBenchSampling").getOrElse("off")
val riftBenchPack = providers.gradleProperty("riftBenchPack").getOrElse("")
val riftBenchBootstrap = riftBenchCase?.let {
    sourceSets.create("riftBenchBootstrap") {
        resources.setSrcDirs(listOf("src/bench/rift-bootstrap"))
    }
}
if (riftBenchBootstrap != null) {
    sourceSets["bench"].runtimeClasspath += riftBenchBootstrap.output
}
val minecraftMcpJar = files("lib/minecraft-mcp-0.3.0.jar")
val minecraftMcpBridge = layout.projectDirectory.dir("lib/minecraft-mcp/bridge")
val minecraftMcpGamePort = providers.environmentVariable("MC_MCP_PORT")
    .orElse(providers.gradleProperty("MC_MCP_PORT")).orElse(
    providers.fileContents(layout.projectDirectory.file(".codex/config.toml")).asText.map { config ->
        Regex("""(?m)^MC_MCP_PORT\s*=\s*"(\d+)"""").find(config)?.groupValues?.get(1)
            ?: error("Configure an explicit workspace MC_MCP_PORT")
    }
)

val minecraftMcpClient = sourceSets.create("mcpClient") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + minecraftMcpJar
}

val photonBenchClient = sourceSets.create("photonBenchClient") {
    runtimeClasspath += sourceSets["bench"].runtimeClasspath + minecraftMcpJar
}

// 普通 JVM 验证不经过游戏的嵌套 JAR 加载器，复用当前编译类路径的同版 MixinExtras。
val mixinExtrasCheckRuntime = sourceSets.main.get().compileClasspath.filter {
    it.name.startsWith("mixinextras-")
}
sourceSets.test {
    runtimeClasspath += mixinExtrasCheckRuntime
}
sourceSets.named("bench") {
    runtimeClasspath += mixinExtrasCheckRuntime
}
// 游戏仍由原启动器提供此类库，检查专用补充不进入 FULL 游戏类路径。
photonBenchClient.runtimeClasspath = photonBenchClient.runtimeClasspath - mixinExtrasCheckRuntime

// 模组标识与本地制品版本
val minecraftVersion = libs.versions.minecraft.get()
val neoforgeVersion = libs.versions.neoforge.get()
val modId = property("mod_id").toString()
val modVersion = property("mod_version").toString()
val buildDate: String = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
val buildCounterFile = layout.projectDirectory.file(".gradle/lobecorp-build-counter.properties").asFile
val previousBuildCounter = Properties().apply {
    if (buildCounterFile.isFile) {
        buildCounterFile.inputStream().use(::load)
    }
}
val buildCount = if (previousBuildCounter.getProperty("date") == buildDate) {
    previousBuildCounter.getProperty("count")?.toIntOrNull()?.plus(1) ?: 1
} else {
    1
}
val buildVersion = "$modVersion-$buildDate-$buildCount"
val reserveBuildIdentity = tasks.register("reserveBuildIdentity") {
    description = "Reserves the next local daily artifact build number"
    notCompatibleWithConfigurationCache("The daily build number is reserved in local persistent state")
    outputs.upToDateWhen { false }
    val reservedFile = buildCounterFile
    val reservedDate = buildDate
    val reservedCount = buildCount.toString()
    doLast {
        reservedFile.parentFile.mkdirs()
        val currentBuildCounter = Properties().apply {
            setProperty("date", reservedDate)
            setProperty("count", reservedCount)
        }
        reservedFile.outputStream().use { currentBuildCounter.store(it, null) }
    }
}
val internalTestMods = configurations.create("internalTestMods") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
version = modVersion
group = "org.unitego.lobecorp"
sourceSets.main {
    resources {
        srcDir("src/generated/resources")
        exclude("src/generated/**/.cache")
        exclude("**/*.fxproj", "**/*.mfxproj", "**/*.zip", "**/*.bbmodel")
    }
}

// 仓库与依赖
repositories {
    mavenLocal()
    mavenCentral()
    exclusiveContent {
        forRepository { mavenCentral() }
        filter {
            includeGroup("org.junit")
            includeGroup("org.junit.jupiter")
            includeGroup("org.junit.platform")
            includeGroup("org.opentest4j")
            includeGroup("org.apiguardian")
            includeGroup("org.jspecify")
            includeModule("dev.vfyjxf", "taffy")
        }
    }
    exclusiveContent {
        forRepository { maven { url = uri("https://maven.bawnorton.com/releases") } }
        filter { includeGroup("com.github.bawnorton.mixinsquared") }
    }
    exclusiveContent {
        forRepository { maven { url = uri("https://dl.cloudsmith.io/public/geckolib3/geckolib/maven/") } }
        filter { includeGroup("com.geckolib") }
    }
    exclusiveContent {
        forRepository { maven { url = uri("https://maven.theillusivec4.top/") } }
        filter { includeGroup("top.theillusivec4.curios") }
    }
    // JEI
    maven { url = uri("https://modmaven.dev") }
    // Jade等Modrinth依赖
    maven { url = uri("https://api.modrinth.com/maven") }
    // photon 依赖 (LDLib2 / KilaGraph)
    exclusiveContent {
        forRepository { maven { url = uri("https://maven.firstdark.dev/snapshots") } }
        filter {
            includeGroup("com.lowdragmc.photon")
            includeGroup("com.lowdragmc.ldlib2")
            includeGroup("com.lowdragmc.kilagraph")
        }
    }
    maven { url = uri("https://maven.confluence.ink/releases") }
    exclusiveContent {
        forRepository { maven("https://jitpack.io") }
        filter { includeGroup("com.github.zhongbai2333.BenchMod") }
    }
}

dependencies {
    compileOnly(minecraftMcpJar)
    if (photonBenchEnabled.get()) {
        add("benchRuntimeMod", minecraftMcpJar)
    }

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.subclass)
    testRuntimeOnly(libs.junit.platform.launcher)

    implementation(libs.anvilcraftlib)
    jarJar(libs.mixinsquared)?.let { implementation(it) }
    implementation(libs.geckolib)
    interfaceInjectionData(libs.geckolib)
    implementation(libs.curios)
    implementation(libs.jeiapi)
    implementation(libs.jei)
    implementation(libs.jade)
    // photon 依赖
    implementation(libs.ldlib2)
    implementation(libs.kilagraph)
    implementation(libs.photon) {
        isTransitive = false
    }
    implementation(libs.particlestorm)
    // MCP由单独的编译与运行配置管理，其余本地JAR作为开发依赖。
    implementation(fileTree("lib") { include("*.jar"); exclude("minecraft-mcp-*.jar") })

    internalTestMods(libs.anvilcraftlib)
    internalTestMods(libs.geckolib)
    internalTestMods(libs.curios)
    internalTestMods(libs.jei)
    internalTestMods(libs.jade)
    internalTestMods(libs.ldlib2)
    internalTestMods(libs.kilagraph)
    internalTestMods(libs.photon)
    internalTestMods(libs.particlestorm)
    internalTestMods(fileTree("lib") { include("*.jar"); exclude("minecraft-mcp-*.jar") })
}

// Java与制品配置
base {
    archivesName = "$modId-$minecraftVersion"
}

tasks.named<Jar>("jar") {
    dependsOn(reserveBuildIdentity)
    archiveFileName = "$modId-$minecraftVersion-$buildVersion.jar"
    exclude("fxpacks/**")
    exclude("org/unitego/lobecorp/mixin/bench/**", "org/unitego/lobecorp/bench/**",
        "META-INF/lobecorp.bench.mixins.json", "META-INF/services/com.zhongbai233.bench.api.BenchProvider")
    notCompatibleWithConfigurationCache("The archive name contains a local daily build number")
}

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

tasks.test {
    useJUnitPlatform()
}

// 游戏开发运行配置
neoForge {
    version = neoforgeVersion
    addModdingDependenciesTo(sourceSets.test.get())
    interfaceInjectionData.from("src/main/resources/META-INF/interfaces.json")
    setAccessTransformers("src/main/resources/META-INF/accesstransformer.cfg")
    runs {
        register("client") {
            client()
            gameDirectory = file("run/client")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("server") {
            server()
            gameDirectory = file("run/server")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("data") {
            clientData()
            gameDirectory = file("run/data")
            programArguments.addAll(
                "--mod", modId,
                "--all",
                "--output", file("src/generated/resources").absolutePath,
                "--existing", file("src/main/resources/").absolutePath
            )
        }
        configureEach {
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
            if (name.startsWith("bench") && !name.contains("Server")) {
                systemProperty("lobecorp.developmentWindowTestPolicy", "true")
                if (name != "benchClient" || riftBenchCase == null) {
                    programArguments.addAll("--mixin", "META-INF/lobecorp.bench.mixins.json")
                }
            }
            if (name == "benchClient" && photonBenchEnabled.get()) {
                systemProperty("mcp.port", minecraftMcpGamePort.get())
                photonPreviewFx.orNull?.let { systemProperty("lobecorp.photon.previewFx", it) }
            }
            if (!name.startsWith("bench")) {
                jvmArguments.addAll(
                    "-Dterminal.ansi=true",
                    "-DMC_DEBUG_ENABLED=true",
                    "-DMC_DEBUG_PATHFINDING=true",
                    "-DMC_DEBUG_GOAL_SELECTOR=true",
                    "-DMC_DEBUG_SHOW_LOCAL_SERVER_ENTITY_HIT_BOXES=true",
                    "-DMC_DEBUG_SHAPES=true",
                    "-DMC_DEBUG_MONITOR_TICK_TIMES=true",
                    "-XX:+IgnoreUnrecognizedVMOptions",
                    "-XX:+AllowEnhancedClassRedefinition"
                )
            }
        }
    }
    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
        }
        if (riftBenchBootstrap != null) {
            register("lobecorp_rift_bench") {
                sourceSet(riftBenchBootstrap)
            }
        }
    }
    unitTest {
        enable()
        testedMod.set(mods.named(modId))
        loadedMods.set(setOf(mods.named(modId).get()))
    }
    runs.configureEach {
        loadedMods.set(listOf(mods[modId]))
    }
    runs.named("client") {
        sourceSet.set(minecraftMcpClient)
        systemProperty("mcp.port", minecraftMcpGamePort.get())
    }
}

// Bench场景、环境与报告契约
tasks.named<VerifyBenchReportTask>("verifyBenchClientReport") {
    if (photonBenchEnabled.get() && photonPreviewFx.isPresent) {
        expectedScenarioIds.set(listOf(photonVisualScenario))
        expectedLoadedModIds.set(listOf("minecraft", "neoforge", modId, "photon", "modbench_runtime"))
        expectedMetricNames.set(listOf("client.frame.interval"))
        expectedArtifactPaths.set(listOf("artifacts/photon-preview/top-020.png", "artifacts/photon-preview/oblique-030.png"))
    } else if (photonBenchEnabled.get()) {
        expectedScenarioIds.set(
            listOf(
                "lobecorp.photon-00-empty",
                "lobecorp.photon-10-static-one",
                "lobecorp.photon-20-animated-one",
                "lobecorp.photon-30-static-sixteen",
                "lobecorp.photon-40-animated-sixteen",
                "lobecorp.photon-50-cold-sixteen",
                "lobecorp.photon-60-static-repeat",
                "lobecorp.photon-70-empty-repeat",
                "lobecorp.photon-80-static-thirtytwo",
                "lobecorp.photon-90-animated-thirtytwo",
                "lobecorp.photon-91-mixed-thirtytwo-laser",
                "lobecorp.photon-92-mixed-sixtyfour-four-lasers",
                "lobecorp.photon-99-empty-extreme-repeat"
            )
        )
        expectedMetricNames.set(listOf("client.frame.interval", "lobecorp.photon.loaded_models"))
        expectedLoadedModIds.set(listOf("minecraft", "neoforge", modId, "modbench_runtime", "sodium", "mcpmod"))
        expectedArtifactPaths.set(
            listOf(
                "artifacts/samples/lobecorp.photon-00-empty.jsonl",
                "artifacts/jfr/lobecorp.photon-00-empty.jfr",
                "artifacts/custom/photon-00-empty-workload.json",
                "artifacts/samples/lobecorp.photon-10-static-one.jsonl",
                "artifacts/jfr/lobecorp.photon-10-static-one.jfr",
                "artifacts/custom/photon-10-static-one-workload.json",
                "artifacts/samples/lobecorp.photon-20-animated-one.jsonl",
                "artifacts/jfr/lobecorp.photon-20-animated-one.jfr",
                "artifacts/custom/photon-20-animated-one-workload.json",
                "artifacts/samples/lobecorp.photon-30-static-sixteen.jsonl",
                "artifacts/jfr/lobecorp.photon-30-static-sixteen.jfr",
                "artifacts/custom/photon-30-static-sixteen-workload.json",
                "artifacts/samples/lobecorp.photon-40-animated-sixteen.jsonl",
                "artifacts/jfr/lobecorp.photon-40-animated-sixteen.jfr",
                "artifacts/custom/photon-40-animated-sixteen-workload.json",
                "artifacts/samples/lobecorp.photon-50-cold-sixteen.jsonl",
                "artifacts/jfr/lobecorp.photon-50-cold-sixteen.jfr",
                "artifacts/custom/photon-50-cold-sixteen-workload.json",
                "artifacts/samples/lobecorp.photon-60-static-repeat.jsonl",
                "artifacts/jfr/lobecorp.photon-60-static-repeat.jfr",
                "artifacts/custom/photon-60-static-repeat-workload.json",
                "artifacts/samples/lobecorp.photon-70-empty-repeat.jsonl",
                "artifacts/jfr/lobecorp.photon-70-empty-repeat.jfr",
                "artifacts/custom/photon-70-empty-repeat-workload.json",
                "artifacts/samples/lobecorp.photon-80-static-thirtytwo.jsonl",
                "artifacts/jfr/lobecorp.photon-80-static-thirtytwo.jfr",
                "artifacts/custom/photon-80-static-thirtytwo-workload.json",
                "artifacts/custom/photon-80-static-thirtytwo-frames.json",
                "artifacts/samples/lobecorp.photon-90-animated-thirtytwo.jsonl",
                "artifacts/jfr/lobecorp.photon-90-animated-thirtytwo.jfr",
                "artifacts/custom/photon-90-animated-thirtytwo-workload.json",
                "artifacts/custom/photon-90-animated-thirtytwo-frames.json",
                "artifacts/samples/lobecorp.photon-91-mixed-thirtytwo-laser.jsonl",
                "artifacts/jfr/lobecorp.photon-91-mixed-thirtytwo-laser.jfr",
                "artifacts/custom/photon-91-mixed-thirtytwo-laser-workload.json",
                "artifacts/custom/photon-91-mixed-thirtytwo-laser-frames.json",
                "artifacts/custom/photon-91-mixed-thirtytwo-laser-beam.png",
                "artifacts/samples/lobecorp.photon-92-mixed-sixtyfour-four-lasers.jsonl",
                "artifacts/jfr/lobecorp.photon-92-mixed-sixtyfour-four-lasers.jfr",
                "artifacts/custom/photon-92-mixed-sixtyfour-four-lasers-workload.json",
                "artifacts/custom/photon-92-mixed-sixtyfour-four-lasers-frames.json",
                "artifacts/custom/photon-92-mixed-sixtyfour-four-lasers-beam.png",
                "artifacts/samples/lobecorp.photon-99-empty-extreme-repeat.jsonl",
                "artifacts/jfr/lobecorp.photon-99-empty-extreme-repeat.jfr",
                "artifacts/custom/photon-99-empty-extreme-repeat-workload.json",
                "artifacts/custom/photon-99-empty-extreme-repeat-frames.json"
            )
        )
    } else {
        expectedScenarioIds.set(listOf("lobecorp.sweeper-render", "lobecorp.horde-encounter-performance"))
        expectedMetricNames.set(listOf("client.frame.interval", "lobecorp.sweeper_render.loaded_entities"))
        expectedLoadedModIds.set(listOf("minecraft", "neoforge", modId, "modbench_runtime"))
        expectedArtifactPaths.set(
            listOf(
                "artifacts/samples/lobecorp.sweeper-render.jsonl",
                "artifacts/jfr/lobecorp.sweeper-render.jfr",
                "artifacts/screenshots/sweeper-render.png",
                "artifacts/horde-encounter-performance.json"
            )
        )
    }
}

if (photonBenchEnabled.get()) {
    val photonShader = layout.projectDirectory.file("run/client/shaderpacks/ComplementaryReimagined_r5.9.3.zip")
    val photonShaderEnabled = providers.gradleProperty("photonShader").map(String::toBoolean).orElse(true)
    val photonSparkBackground = providers.gradleProperty("photonSpark").map(String::toBoolean).orElse(true)
    val photonBenchDirectory = layout.buildDirectory.dir("modBench/runs/default/client")
    tasks.named("prepareBenchClientOptions") {
        inputs.file(photonShader)
        inputs.property("photonShaderEnabled", photonShaderEnabled)
        inputs.property("photonSparkBackground", photonSparkBackground)
        doLast {
            val directory = photonBenchDirectory.get().asFile
            val shaderDirectory = directory.resolve("shaderpacks")
            shaderDirectory.mkdirs()
            photonShader.asFile.copyTo(shaderDirectory.resolve(photonShader.asFile.name), overwrite = true)
            directory.resolve("config").mkdirs()
            val shaderEnabled = photonShaderEnabled.get()
            directory.resolve("config/iris.properties").writeText(
                "enableShaders=" + shaderEnabled + "\nshaderPack=" +
                        (if (shaderEnabled) photonShader.asFile.name else "") + "\n"
            )
            val sparkDirectory = directory.resolve("config/spark")
            sparkDirectory.mkdirs()
            val configuration = sparkDirectory.resolve("config.json")
            val text = if (configuration.exists()) configuration.readText() else "{}"
            val values = groovy.json.JsonSlurper().parseText(text) as Map<*, *>
            val updated = values.entries.associate { it.key.toString() to it.value }.toMutableMap()
            updated["backgroundProfiler"] = photonSparkBackground.get()
            configuration.writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(updated)))
        }
    }
}

modBench {
    targetMod = modId
    // 测试矩阵按需只跑指定场景，避免每次重启都带跑其它场景。
    if (riftBenchCase != null) {
        scenarioFilter.set(riftBenchScenario)
        clientVsync = false
        clientFpsLimit = 120
        clientSimulationDistance = 8
    } else if (photonBenchEnabled.get()) {
        scenarioFilter.set(if (photonPreviewFx.isPresent) photonVisualScenario else providers.gradleProperty("photonScenarios").getOrElse("lobecorp.photon-*"))
    } else {
        scenarioFilter.set(providers.gradleProperty("benchScenarios").orElse(""))
    }
    clientRequireWindowFocus = riftBenchCase == null &&
            providers.gradleProperty("photonRequireFocus").map(String::toBoolean).orElse(true).get()
    // 2分钟浪潮需要2400测量tick，放大阶段超时以免被默认1200截断。
    phaseTimeoutTicks.set(3600L)
    expectedProviderCount = 1
    seed = 7
    jfrEnabled = riftBenchCase == null || riftBenchSampling == "full"
    serverLevelType = "minecraft:flat"
    clientWorldPreset = "flat"
    clientWorldId = if (riftBenchCase == null) "lobecorp-bench" else "rift-bench"
    clientWindowWidth = providers.gradleProperty("benchWindowWidth").map(String::toInt).getOrElse(2560)
    clientWindowHeight = providers.gradleProperty("benchWindowHeight").map(String::toInt).getOrElse(1494)
}

if (riftBenchCase != null) {
    require(!photonBenchEnabled.get()) { "裂缝采样使用独立的 Bench 客户端配置" }
    require(Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+").matches(riftBenchCase)) { "riftBenchCase 需要批次和场景 ID" }
    require(riftBenchSampling in setOf("off", "light", "full")) { "无效的裂缝采样档位：$riftBenchSampling" }
    require(riftBenchPack.isEmpty() || Regex("[A-Za-z0-9_.-]+[.]zip").matches(riftBenchPack)) { "无效的 Iris 光影包名" }
    val riftBenchDirectory = layout.buildDirectory.dir("modBench/rift/$riftBenchCase")
    val riftGameDirectory = riftBenchDirectory.map { it.dir("game") }
    val riftReportDirectory = riftBenchDirectory.map { it.dir("report") }
    afterEvaluate {
        neoForge.runs.named("benchClient") {
            gameDirectory = riftGameDirectory.get().asFile
            loadedMods.set(listOf(neoForge.mods[modId], neoForge.mods["lobecorp_rift_bench"]))
            logLevel = org.slf4j.event.Level.INFO
            systemProperty("modBench.resultDirectory", riftReportDirectory.get().asFile.absolutePath)
            systemProperty("lobecorp.bench.riftSampling", riftBenchSampling)
            systemProperty("lobecorp.bench.riftShaders", riftBenchPack.isNotEmpty().toString())
            systemProperty("lobecorp.developmentWindowTestMode", "native")
            systemProperty("spark.backgroundProfiler", "false")
            jvmArguments.add("-Xlog:gc,safepoint:file=rift-jvm.log:time,uptime")
        }
    }
    tasks.named<PrepareBenchClientOptionsTask>("prepareBenchClientOptions") {
        gameDirectory.set(riftGameDirectory)
        inputs.property("riftBenchPack", riftBenchPack)
        doLast {
            val config = riftGameDirectory.get().dir("config").asFile
            config.mkdirs()
            config.resolve("fml.toml").writeText("earlyWindowControl = false\n")
            config.resolve("iris.properties").writeText("enableShaders=${riftBenchPack.isNotEmpty()}\nshaderPack=$riftBenchPack\n")
            config.resolve("spark").mkdirs()
            config.resolve("spark/config.json").writeText("{\"backgroundProfiler\":false}\n")
        }
    }
    tasks.named<Delete>("cleanBenchClientResults") {
        setDelete(setOf(riftReportDirectory))
    }
    tasks.named<CollectBenchArtifactsTask>("collectBenchClientArtifacts") {
        resultDirectory.set(riftReportDirectory)
        gameLogsDirectory.set(riftGameDirectory.map { it.dir("logs") })
        crashReportsDirectory.set(riftGameDirectory.map { it.dir("crash-reports") })
        bundleDirectory.set(riftBenchDirectory.map { it.dir("bundle") })
    }
    tasks.named<VerifyBenchReportTask>("verifyBenchClientReport") {
        reportFile.set(riftReportDirectory.map { it.file("summary.json") })
        expectedScenarioIds.set(listOf(riftBenchScenario))
        expectedLoadedModIds.set(listOf("minecraft", "neoforge", modId, "photon", "modbench_runtime"))
        expectedMetricNames.set(listOf("client.frame.interval"))
        val artifacts = listOf("artifacts/custom/rift-sampling.json", "artifacts/custom/rift-sampling-frames.csv")
        expectedArtifactPaths.set(if (riftBenchSampling == "full") artifacts + "artifacts/jfr/$riftBenchScenario.jfr" else artifacts)
    }
}

tasks.named<VerifyBenchReportTask>("verifyBenchServerReport") {
    val dynamicWeapon = providers.gradleProperty("benchScenarios").orElse("").get() == "lobecorp.dynamic-weapon-skills"
    val weaponScenario = providers.gradleProperty("benchScenarios").orElse("").get() == "lobecorp.weapon-virtual-entities"
    val scenarioId = if (dynamicWeapon) "lobecorp.dynamic-weapon-skills" else if (weaponScenario) "lobecorp.weapon-virtual-entities" else "lobecorp.sweeper-ai"
    expectedScenarioIds.set(listOf(scenarioId))
    expectedMetricNames.set(listOf("server.tick.duration",
        if (dynamicWeapon) "lobecorp.dynamic_weapon.verified" else if (weaponScenario) "lobecorp.weapon_virtual.verified" else "lobecorp.sweeper_ai.loaded_entities"))
    expectedLoadedModIds.set(listOf("minecraft", "neoforge", modId, "modbench_runtime"))
    expectedArtifactPaths.set(
        listOf(
            "artifacts/samples/$scenarioId.jsonl",
            "artifacts/jfr/$scenarioId.jfr"
        )
    )
}

val isolatedScenario = providers.gradleProperty("benchScenarios").orElse("").get()
if (isolatedScenario in setOf("lobecorp.soul-overflow", "lobecorp.animation-tracking", "lobecorp.solemn-fire", "lobecorp.weapon-recovery", "lobecorp.native-hand-combat")) {
    val soulOverflowDirectory = layout.buildDirectory.dir("modBench/${isolatedScenario.removePrefix("lobecorp.")}")
    afterEvaluate {
        neoForge.runs.named("benchServer") {
            gameDirectory = soulOverflowDirectory.get().dir("server").asFile
            systemProperty("modBench.resultDirectory", soulOverflowDirectory.get().dir("report").asFile.absolutePath)
            programArguments.addAll("--port", "0")
        }
    }
    tasks.named<PrepareBenchServerWorldTask>("prepareBenchServerWorld") {
        gameDirectory.set(soulOverflowDirectory.map { it.dir("server") })
        if (isolatedScenario == "lobecorp.soul-overflow") {
            val serverProperties = soulOverflowDirectory.map { it.file("server/server.properties") }
            doLast {
                // 恢复场景要跨过默认的无人暂停时限。
                val file = serverProperties.get().asFile
                val properties = Properties().apply { file.inputStream().use(::load) }
                properties.setProperty("pause-when-empty-seconds", "0")
                file.outputStream().use { properties.store(it, "ModBench-provisioned benchmark server") }
            }
        }
    }
    tasks.named<Delete>("cleanBenchServerResults") {
        setDelete(setOf(soulOverflowDirectory.map { it.dir("report") }))
    }
    tasks.named<CollectBenchArtifactsTask>("collectBenchServerArtifacts") {
        resultDirectory.set(soulOverflowDirectory.map { it.dir("report") })
        gameLogsDirectory.set(soulOverflowDirectory.map { it.dir("server/logs") })
        crashReportsDirectory.set(soulOverflowDirectory.map { it.dir("server/crash-reports") })
        bundleDirectory.set(soulOverflowDirectory.map { it.dir("bundle") })
    }
    tasks.named<VerifyBenchReportTask>("verifyBenchServerReport") {
        reportFile.set(soulOverflowDirectory.map { it.file("report/summary.json") })
        expectedScenarioIds.set(listOf(isolatedScenario))
        expectedMetricNames.set(listOf("server.tick.duration", "${isolatedScenario.replace('-', '_')}.verified"))
        expectedArtifactPaths.set(listOf("artifacts/samples/$isolatedScenario.jsonl", "artifacts/jfr/$isolatedScenario.jfr"))
    }
}

// 资源展开、发布与内部测试制品
tasks.processResources {
    val replaceProperties = mapOf(
        "minecraft_version" to minecraftVersion,
        "neoforge_version" to neoforgeVersion,
        "geckolib_version" to libs.versions.geckolib.get(),
        "curios_version" to libs.versions.curios.get(),
        "particlestorm_version" to libs.versions.particlestorm.get(),
        "photon_version" to libs.versions.photon.get(),
        "ldlib2_version" to libs.versions.ldlib2.get(),
        "kilagraph_version" to libs.versions.kilagraph.get(),
        "mod_id" to modId,
        "mod_version" to modVersion,
        "mod_name" to providers.gradleProperty("mod_name").get(),
        "mod_license" to providers.gradleProperty("mod_license").get(),
        "mod_update_json_url" to providers.gradleProperty("mod_update_json_url").get(),
        "mod_display_url" to providers.gradleProperty("mod_display_url").get(),
        "mod_issue_tracker_url" to providers.gradleProperty("mod_issue_tracker_url").get(),
        "mod_logo_file" to providers.gradleProperty("mod_logo_file").get(),
        "mod_credits" to providers.gradleProperty("mod_credits").get(),
        "mod_authors" to providers.gradleProperty("mod_authors").get(),
        "mod_description" to providers.gradleProperty("mod_description").get()
    )
    inputs.properties(replaceProperties)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(replaceProperties)
    }
}

publishing {
    publications.register<MavenPublication>("mavenJava") {
        from(components["java"])
    }
    repositories.maven {
        url = uri(layout.projectDirectory.dir("repo"))
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.register<org.gradle.api.tasks.bundling.Zip>("internalTestBundle") {
    group = "distribution"
    description = "Builds the internal-test mod bundle with all runtime mod dependencies"
    dependsOn(tasks.named("jar"), tasks.named("verifyProductionJarHasNoBenchContent"))
    archiveFileName = "$modId-$minecraftVersion-$buildVersion-internal-test.zip"
    notCompatibleWithConfigurationCache("The archive name contains a local daily build number")
    destinationDirectory = layout.buildDirectory.dir("distributions")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    into("mods") {
        from(tasks.named<Jar>("jar").flatMap { it.archiveFile })
        from(internalTestMods) {
            exclude("*bench*.jar", "*Bench*.jar")
        }
    }
    from(resources.text.fromString(
        """Lobotomy Corporation internal test bundle
Minecraft: $minecraftVersion
NeoForge: $neoforgeVersion
Mod version: $modVersion

Install Minecraft $minecraftVersion with NeoForge $neoforgeVersion, then copy every file from mods into the instance mods directory.
"""
    )) {
        rename { "README.txt" }
    }
}

// MCP工具任务
tasks.register<Exec>("checkMinecraftMcpBridge") {
    group = "minecraft mcp"
    workingDir(minecraftMcpBridge)
    commandLine("node", "dist/cli.js", "--help")
}
listOf(
    "probeBridge" to emptyList(),
    "probeEffectRuntime" to listOf("--runtime"),
    "probeEffectAuthoring" to listOf("--authoring"),
    "probeEffectAnimation" to listOf("--animation"),
).forEach { (taskName, arguments) ->
    tasks.register<Exec>(taskName) {
        group = "minecraft mcp"
        workingDir(minecraftMcpBridge)
        commandLine(listOf("node", "scripts/check-effect-tools.mjs") + arguments)
        environment("MC_MCP_PORT", minecraftMcpGamePort.get())
    }
}

// IDEA启动入口
plugins.withType<IdeaExtPlugin> {
    val projectSettings = (idea.project as ExtensionAware).extensions.getByType<ProjectSettings>()
    val runConfigurations = (projectSettings as ExtensionAware).extensions.getByType<RunConfigurationContainer>()
    runConfigurations.create("Workspace Build", Gradle::class.java).apply {
        projectPath = rootDir.absolutePath
        taskNames = listOf("build")
    }

    listOf(
        "BenchMod Compile" to listOf("compileBenchJava", "verifyProductionJarHasNoBenchContent"),
        "BenchMod Server" to listOf("verifyBenchServer"),
        "BenchMod Client" to listOf("verifyBenchClient"),
    ).forEach { (name, benchTasks) ->
        runConfigurations.create(name, Gradle::class.java).apply {
            projectPath = rootDir.absolutePath
            taskNames = benchTasks
        }
    }
    runConfigurations.create("Minecraft MCP 检查", Gradle::class.java).apply {
        projectPath = rootDir.absolutePath
        taskNames = listOf(
            "compileJava", "prepareClientRun", "checkMinecraftMcpBridge", "probeBridge",
            "probeEffectRuntime", "probeEffectAuthoring", "probeEffectAnimation"
        )
    }
    // A使用独立游戏目录和固定MCP端口。
    runConfigurations.create("Horde 开发 - A", Application::class.java).apply {
        mainClass = "net.neoforged.devlaunch.Main"
        moduleRef(project, minecraftMcpClient)
        workingDirectory = file("run/horde-study/a").invariantSeparatorsPath
        programParameters = "@\"" + layout.buildDirectory.file("moddev/clientRunProgramArgs.txt")
            .get().asFile.invariantSeparatorsPath + "\" --gameDir \"$workingDirectory\""
        val folders = sourceSets.main.get().output.files
            .joinToString(";") { "$modId%%${it.invariantSeparatorsPath}" }
        jvmArgs = "@\"" + layout.buildDirectory.file("moddev/clientRunVmArgs.txt")
            .get().asFile.invariantSeparatorsPath + "\" -Dlobecorp.horde.variant=a" +
            " -Dlobecorp.developmentWindowTestPolicy=true -Dlobecorp.developmentWindowTestMode=native" +
            " -Dmcp.port=19882 -Dfml.modFolders=$folders"
    }
    runConfigurations.create("Photon Bench Debug", Application::class.java).apply {
        mainClass = "net.neoforged.devlaunch.Main"
        moduleRef(project, photonBenchClient)
        workingDirectory =
            layout.buildDirectory.dir("modBench/runs/default/client").get().asFile.invariantSeparatorsPath
        programParameters = "@" + layout.buildDirectory.file("moddev/benchClientRunProgramArgs.txt")
            .get().asFile.invariantSeparatorsPath
        val folders = (sourceSets.main.get().output.files + sourceSets["bench"].output.files)
            .joinToString(";") { "$modId%%${it.invariantSeparatorsPath}" }
        jvmArgs =
            "@" + layout.buildDirectory.file("moddev/benchClientRunVmArgs.txt").get().asFile.invariantSeparatorsPath +
                    " -Dfml.modFolders=$folders"
    }
    runConfigurations.create("BenchMod Photon Prepare", Gradle::class.java).apply {
        projectPath = rootDir.absolutePath
        taskNames = listOf("benchClasses", "prepareBenchClientRun", "prepareBenchClientOptions")
        scriptParameters = "-PphotonBench=true"
    }
    runConfigurations.create("BenchMod Photon", Gradle::class.java).apply {
        projectPath = rootDir.absolutePath
        taskNames = listOf("verifyBenchClient")
        scriptParameters = "-PphotonBench=true"
    }
}

idea.module {
    isDownloadSources = true
    isDownloadJavadoc = true
}
