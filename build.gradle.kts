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
import java.util.zip.ZipFile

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
val backgroundBench = providers.gradleProperty("backgroundBench").orNull
val backgroundDirectory = backgroundBench?.let { batch ->
    require(Regex("[A-Za-z0-9_-]+").matches(batch)) { "后台基准需要独立的批次名" }
    require(riftBenchCase == null) { "后台基准不能复用裂缝专项目录" }
    layout.buildDirectory.dir("modBench/background/$batch")
}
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
val queenWindowBootstrap = if (providers.gradleProperty("modBench.scenarios").orNull == "lobecorp.queen-windows") {
    require(backgroundDirectory != null) { "双女皇副窗口测试需要独立的 backgroundBench 批次" }
    sourceSets.create("queenWindowBootstrap") {
        resources.setSrcDirs(listOf("src/bench/queen-bootstrap"))
    }.also { sourceSets["bench"].runtimeClasspath += it.output }
} else null
val minecraftMcpJar = files("lib/minecraft-mcp-0.4.0.jar")
val minecraftMcpBridge = layout.projectDirectory.dir("lib/minecraft-mcp/bridge")
val photonMcpBridge = layout.projectDirectory.dir("lib/photon-mcp/bridge")
val minecraftMcpGamePort = providers.environmentVariable("MC_MCP_PORT")
    .orElse(providers.gradleProperty("MC_MCP_PORT")).orElse(
        providers.fileContents(layout.projectDirectory.file(".codex/config.toml")).asText.orElse("").map { config ->
            Regex("""(?m)^MC_MCP_PORT\s*=\s*"(\d+)"""").find(config)?.groupValues?.get(1)
                ?: error("此工作区的 MCP 客户端需要显式配置 MC_MCP_PORT")
        }
    )

val minecraftMcpClient = sourceSets.create("mcpClient") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + minecraftMcpJar
}

val photonBenchClient = sourceSets.create("photonBenchClient") {
    runtimeClasspath += sourceSets["bench"].runtimeClasspath + minecraftMcpJar
}

val clientLocalMods = fileTree("lib") {
    include("*IMBlocker-*.jar", "iris-neoforge-*.jar", "sodium-neoforge-*.jar")
}
val clientLibraries = listOf(libs.photon, libs.ldlib2, libs.kilagraph).map { it.get().module.name + "-" }
fun dedicatedRuntime(name: String, base: SourceSet): SourceSet {
    val prefixes = clientLibraries
    val shared = base.runtimeClasspath - clientLocalMods - minecraftMcpJar
    return sourceSets.create(name) {
        runtimeClasspath += shared.filter { file -> prefixes.none { file.name.startsWith(it) } }
    }
}
val serverRuntime = dedicatedRuntime("dedicatedServer", sourceSets.main.get())
val benchServerRuntime = dedicatedRuntime("dedicatedBenchServer", sourceSets["bench"])

// 普通 JVM 验证不经过游戏的嵌套 JAR 加载器，复用当前编译类路径的同版 MixinExtras。
val mixinExtrasCheckRuntime = sourceSets.main.get().compileClasspath.filter {
    it.name.startsWith("mixinextras-")
}
sourceSets.test {
    java.srcDir("src/check/java")
    java.srcDir("src/headless/java")
    runtimeClasspath += mixinExtrasCheckRuntime
}
sourceSets.named("bench") {
    java.srcDir("src/check/java")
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
// 仅在需要制品名或预留编号时读取，写回后同一构建的 JAR 和测试包仍共用这个编号。
val buildCount = objects.property<Int>().apply {
    set(providers.provider {
        val previous = Properties()
        if (buildCounterFile.isFile) buildCounterFile.inputStream().use(previous::load)
        if (previous.getProperty("date") == buildDate) {
            previous.getProperty("count")?.toIntOrNull()?.plus(1) ?: 1
        } else {
            1
        }
    })
    finalizeValueOnRead()
}
val artifactName = buildCount.map { "$modId-$minecraftVersion-$modVersion-$buildDate-$it" }
val reserveBuildIdentity = tasks.register("reserveBuildIdentity") {
    description = "Reserves the next local daily artifact build number"
    notCompatibleWithConfigurationCache("The daily build number is reserved in local persistent state")
    outputs.upToDateWhen { false }
    val reservedFile = buildCounterFile
    val reservedDate = buildDate
    val reservedCount = buildCount
    doLast {
        reservedFile.parentFile.mkdirs()
        val currentBuildCounter = Properties().apply {
            setProperty("date", reservedDate)
            setProperty("count", reservedCount.get().toString())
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
val generatedResources = layout.projectDirectory.dir("src/generated/resources")
val seedVersion = "0.1.9"
val contentVersions = mapOf("EGO-Abnormalities" to "0.1.8", "EGO-Curios" to "0.1.6",
    "EGO-Equipment" to "0.1.6", "Containment" to "0.1.11")
val contentProjects = contentVersions.keys.toList()
sourceSets.test { java.srcDir("src/assemblyTest/java") }
sourceSets.main {
    java.srcDir("src/assembly/java")
    resources {
        srcDir(generatedResources)
        exclude(".cache/**")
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
    implementation("org.unitego:SeedOfLight:$seedVersion")
    contentProjects.forEach { name ->
        val dependency = "org.unitego:$name:${contentVersions.getValue(name)}"
        implementation(dependency)
    }
    compileOnly(minecraftMcpJar)
    add("benchCompileOnly", "com.github.zhongbai2333.BenchMod:bench-runtime-neoforge-26.1:${libs.versions.benchmod.get()}") {
        isTransitive = false
    }

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockito.subclass)
    testRuntimeOnly(libs.junit.platform.launcher)

    // implementation(libs.anvilcraftlib)
    jarJar(libs.mixinsquared)?.let { implementation(it) }
    implementation(libs.geckolib)
    interfaceInjectionData(libs.geckolib)
    implementation(libs.curios)
    implementation(libs.jeiapi)
    implementation(libs.jei)
    runtimeOnly(libs.mezzconfig)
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

    // internalTestMods(libs.anvilcraftlib)
    internalTestMods(libs.geckolib)
    internalTestMods(libs.curios)
    internalTestMods(libs.jei)
    internalTestMods(libs.mezzconfig)
    internalTestMods(libs.jade)
    internalTestMods(libs.ldlib2)
    internalTestMods(libs.kilagraph)
    internalTestMods(libs.photon)
    internalTestMods(libs.particlestorm)
    internalTestMods(fileTree("lib") { include("*.jar"); exclude("minecraft-mcp-*.jar") })
}

val migrationTools = sourceSets.create("migrationTools") {
    java.srcDir("tools")
    java.include("MigrationAudit.java", "ExportModResources.java", "VerifyModExports.java")
}
dependencies.add(migrationTools.implementationConfigurationName, "com.google.code.gson:gson:2.15.0")
val migrationChecks = listOf("MigrationAudit", "VerifyModExports").map { entry ->
    tasks.register<JavaExec>("run$entry") {
        group = "verification"
        classpath = migrationTools.runtimeClasspath
        javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
        mainClass.set(entry)
    }
}
val allProjects = contentProjects + "SeedOfLight"
val availableProjects = gradle.includedBuilds.map { it.name }.toSet()
tasks.register("verifyModProjects") {
    group = "verification"
    dependsOn(tasks.named("compileJava"))
    if (availableProjects.containsAll(allProjects)) dependsOn(migrationChecks)
    for (build in gradle.includedBuilds) {
        dependsOn(build.task(":jar"), build.task(":test"))
    }
}

// Java与制品配置
base {
    archivesName = "$modId-$minecraftVersion"
}

val verifyGeneratedResources = tasks.register("verifyGeneratedResources") {
    group = "verification"
    description = "Checks the generated inputs required to assemble the release JAR"
    val root = generatedResources.asFile
    val assets = "assets/$modId"
    val data = "data/$modId"
    val providerOutputs = mapOf(
        "英文语言" to listOf("$assets/lang/en_us.json"),
        "中文语言" to listOf("$assets/lang/zh_cn.json"),
        "粒子描述" to listOf("$assets/particles/"),
        "声音定义" to listOf("$assets/sounds.json"),
        "物品定义与模型" to listOf("$assets/items/", "$assets/models/item/"),
        "异想体目录" to listOf("data/ego_abnormalities/catalog/abnormalities.json"),
        "憎恶皇后台词" to listOf("assets/ego_abnormalities/callouts/the_queen_of_hatred.json"),
        "异想体配方" to listOf("data/containment/recipe/anomaly_trace_carrier.json"),
        "城市维度" to listOf("$data/dimension/", "$data/dimension_type/", "$data/worldgen/biome/", "$data/world_clock/", "$data/timeline/"),
        "Curios" to listOf("data/ego_curios/curios/slots/", "data/curios/tags/item/",
            "assets/ego_curios/items/", "assets/ego_curios/models/item/curio/"),
        "实体类型标签" to listOf("$data/tags/entity_type/"),
        "实体技能标签" to listOf("$data/tags/$modId/entity_skill/"),
        "物品标签" to listOf("data/ego_equipment/tags/item/ego.json", "data/ego_equipment/tags/item/ego/weapon.json", "data/c/tags/item/", "data/minecraft/tags/item/")
    )
    val combatData = layout.projectDirectory.dir("../SeedOfLight/src/main/resources/data").asFile
    val equipmentTags = layout.projectDirectory.dir("../EGO-Equipment/src/main/resources/data/ego_equipment/tags/damage_type").asFile
    inputs.files(generatedResources.asFileTree)
    inputs.dir(combatData)
    inputs.dir(equipmentTags)
    doLast {
        val missing = linkedSetOf<String>()
        val damageGroups = mapOf(
            combatData.resolve("seed_of_light/damage_type") to 30,
            combatData.resolve("seed_of_light/tags/damage_type") to 7,
            combatData.resolve("minecraft/tags/damage_type") to 11,
            equipmentTags to 2
        )
        for ((directory, minimum) in damageGroups) {
            if (directory.listFiles().orEmpty().count { it.isFile && it.extension == "json" } < minimum) {
                missing.add("伤害类型或标签缺失 ($directory)")
            }
        }
        for ((provider, groups) in providerOutputs) {
            for (group in groups) {
                val output = root.resolve(group)
                val present = if (group.endsWith('/')) output.walkTopDown().any { it.isFile && it.extension == "json" } else output.isFile
                if (!present) missing.add("$provider ($group)")
            }
        }
        root.resolve(".cache").listFiles()?.filter { it.isFile }?.forEach { manifest ->
            manifest.forEachLine { line ->
                if (!line.startsWith("//") && line.isNotBlank()) {
                    val path = line.substringAfter(' ')
                    if (!root.resolve(path).isFile) missing.add(path)
                }
            }
        }
        check(missing.isEmpty()) { "发行所需的生成资源缺失，请先单独运行 runData。缺少 ${missing.joinToString()}" }
    }
}

val releaseJar = tasks.named<Jar>("jar") {
    dependsOn(reserveBuildIdentity, verifyGeneratedResources)
    archiveFileName.set(artifactName.map { "$it.jar" })
    exclude("fxpacks/**")
    exclude("org/unitego/lobecorp/mixin/bench/**", "org/unitego/lobecorp/bench/**",
        "META-INF/lobecorp.bench.mixins.json", "META-INF/services/com.zhongbai233.bench.api.BenchProvider")
    notCompatibleWithConfigurationCache("The archive name contains a local daily build number")
}

val verifyReleaseResources = tasks.register("verifyReleaseResources") {
    group = "verification"
    description = "Checks generated resource contents and cache exclusion in the assembled JAR"
    val archive = releaseJar.flatMap { it.archiveFile }
    val root = generatedResources.asFile
    val resources = generatedResources.asFileTree.matching { include("assets/**", "data/**") }
    inputs.file(archive)
    inputs.files(resources).withPathSensitivity(PathSensitivity.RELATIVE)
    doLast {
        ZipFile(archive.get().asFile).use { jar ->
            check(jar.entries().asSequence().none { it.name.startsWith(".cache/") }) { "发行 JAR 包含 Data 生成缓存" }
            for (source in resources.files) {
                val path = source.relativeTo(root).invariantSeparatorsPath
                val entry = checkNotNull(jar.getEntry(path)) { "发行 JAR 缺少生成资源 $path" }
                check(jar.getInputStream(entry).use { it.readBytes().contentEquals(source.readBytes()) }) {
                    "发行 JAR 与生成源内容不同：$path"
                }
            }
        }
    }
}
tasks.check { dependsOn(verifyReleaseResources) }

java.toolchain.languageVersion = JavaLanguageVersion.of(25)

// test 默认只跑代码。保留显式的完整选择和离屏驱动入口，后者不授权启动临时服。
val codeTestsOnly = providers.gradleProperty("codeTestsOnly").orNull?.toBooleanStrict()
val offscreenClientJar = providers.gradleProperty("offscreenClientJar").orNull
val runtimeTags = if (offscreenClientJar == null) arrayOf("headless-game", "external-runtime") else arrayOf("headless-game")
tasks.test {
    useJUnitPlatform {
        if (codeTestsOnly != false) excludeTags(*runtimeTags)
    }
    if (codeTestsOnly != false) systemProperty("lobecorp.test.codeOnly", "true")
    offscreenClientJar?.let { path ->
        require(codeTestsOnly != true) { "离屏驱动测试不能与 codeTestsOnly 同时启用" }
        val clientJar = file(path)
        inputs.file(clientJar).withPropertyName("offscreenClientJar")
        systemProperty("lobecorp.test.offscreenText", "true")
        systemProperty("lobecorp.test.clientJar", clientJar.absolutePath)
    }
}

val runtimeTest = tasks.register<Test>("runtimeTest") {
    group = "verification"
    description = "Runs headless game and external runtime tests excluded from the daily test task"
    if (codeTestsOnly == true) doFirst { throw GradleException("运行环境测试不能与 codeTestsOnly 同时启用") }
    // ModDev 只为默认 test 配置 NeoForge 参数文件、模组目录和工作目录。
    val daily = tasks.test.get()
    dependsOn("prepareNeoForgeTestFiles")
    shouldRunAfter(daily)
    testClassesDirs = daily.testClassesDirs
    classpath = daily.classpath
    javaLauncher.set(daily.javaLauncher)
    workingDir = daily.workingDir
    systemProperties(daily.systemProperties - "lobecorp.test.codeOnly")
    setJvmArgs(daily.jvmArgs.orEmpty())
    jvmArgumentProviders.addAll(daily.jvmArgumentProviders)
    useJUnitPlatform { includeTags(*runtimeTags) }
}
tasks.check {
    // 显式指定 codeTestsOnly 时沿用原来的 test 选择，避免完整测试重复执行。
    if (codeTestsOnly == null) dependsOn(runtimeTest)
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
            sourceSet.set(serverRuntime)
            gameDirectory = file("run/server")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("data") {
            clientData()
            gameDirectory = file("run/data")
            programArguments.addAll(
                "--mod", modId,
                "--all",
                "--output", generatedResources.asFile.absolutePath,
                "--existing", file("src/main/resources/").absolutePath
            )
        }
        configureEach {
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
            if (name.startsWith("bench") && !name.contains("Server")) {
                systemProperty("lobecorp.developmentWindowTestPolicy", "true")
                if (name != "benchClient" || (riftBenchCase == null && queenWindowBootstrap == null)) {
                    programArguments.addAll("--mixin", "META-INF/lobecorp.bench.mixins.json")
                }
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
        if (queenWindowBootstrap != null) {
            register("lobecorp_queen_bench") { sourceSet(queenWindowBootstrap) }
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
        systemProperties.put("mcp.port", minecraftMcpGamePort)
    }
}

// Bench场景、环境与报告契约
class BenchScenario(val id: String, definition: Map<*, *>) {
    val default = definition["default"] == true
    val photonDefault = definition["photonDefault"] == true
    val plainClient = definition["plainClient"] == true
    val requiresHybrid = definition["requiresHybrid"] == true
    val world = definition["world"] as String?
    val solo = definition["solo"] == true || world != null
    val metric = definition["metric"] as String?
    val artifacts = (definition["artifacts"] as List<*>?).orEmpty().map { it as String }
}

class BenchSelection(val scenarios: List<BenchScenario>, val problem: String? = null) {
    val ids = scenarios.map { it.id }
}

fun selectBenchScenarios(catalog: List<BenchScenario>, filter: String): BenchSelection {
    val patterns = filter.split(',').map(String::trim).filter(String::isNotEmpty)
    val selected = if (patterns.isEmpty()) catalog.filter { it.default } else {
        val matches = linkedSetOf<BenchScenario>()
        for (pattern in patterns) {
            val found = if (pattern.endsWith('*')) catalog.filter { it.id.startsWith(pattern.dropLast(1)) }
                else catalog.filter { it.id == pattern }
            if (found.isEmpty()) return BenchSelection(emptyList(), "当前端没有匹配 $pattern 的 Bench 场景")
            matches.addAll(found)
        }
        catalog.filter(matches::contains)
    }
    val exclusive = selected.filter { it.solo }
    if (selected.size > 1 && exclusive.isNotEmpty()) {
        return BenchSelection(selected, "这些场景需要独立启动：${exclusive.joinToString { it.id }}。请用 -PmodBench.scenarios 选择单项或兼容的组合")
    }
    return BenchSelection(selected)
}

fun benchFilter(official: String?, photonAlias: String?, alias: String?, required: String?, fallback: String): String {
    val supplied = official ?: photonAlias ?: alias
    return supplied?.takeIf { value -> value.split(',').any { it.isNotBlank() } } ?: required ?: fallback
}

val catalogFile = layout.projectDirectory.file("src/bench/resources/META-INF/lobecorp-bench-scenarios.json")
val benchCatalog = (groovy.json.JsonSlurper().parseText(providers.fileContents(catalogFile).asText.get()) as Map<*, *>)
    .entries.associate { (side, entries) ->
        (side as String) to (entries as Map<*, *>).map { (id, definition) -> BenchScenario(id as String, definition as Map<*, *>) }
    }
val photonMode = photonBenchEnabled.get()
val previewMode = photonPreviewFx.isPresent
val requiredClientScenario = when {
    riftBenchCase != null -> riftBenchScenario
    previewMode -> photonVisualScenario
    else -> null
}
val photonDefaults = benchCatalog.getValue("client").filter { it.photonDefault }
require(photonDefaults.isNotEmpty() && photonDefaults.none { it.solo || !it.plainClient }) { "默认 Photon 组需要可独立启动、可组合的普通客户端场景" }
val photonDefaultFilter = photonDefaults.joinToString(",") { it.id }
val requestedBenchFilter = benchFilter(providers.gradleProperty("modBench.scenarios").orNull,
    providers.gradleProperty("photonScenarios").orNull.takeIf { photonMode }, providers.gradleProperty("benchScenarios").orNull,
    requiredClientScenario, if (photonMode) photonDefaultFilter else "")
val benchSelections = benchCatalog.mapValues { (side, catalog) ->
    val selection = selectBenchScenarios(catalog, requestedBenchFilter)
    val problem = when {
        selection.problem != null -> selection.problem
        previewMode && !photonMode -> "资源预览需要 -PphotonBench=true"
        previewMode && riftBenchCase != null -> "资源预览与裂缝采样需要分别启动"
        side == "server" && requiredClientScenario != null -> "当前运行配置仅支持客户端场景 $requiredClientScenario"
        side == "client" && requiredClientScenario != null && selection.ids.singleOrNull() != requiredClientScenario ->
            "当前运行配置只接受 $requiredClientScenario"
        riftBenchCase == null && riftBenchScenario in selection.ids -> "裂缝采样需要 -PriftBenchCase=<批次>/<场景>"
        else -> null
    }
    BenchSelection(selection.scenarios, problem)
}
val benchJfrEnabled = riftBenchCase == null || riftBenchSampling == "full"
val photonHost = photonMode && if (previewMode) backgroundDirectory == null
    else benchSelections.getValue("client").scenarios.any { !it.plainClient }
if (photonHost) dependencies.add("benchRuntimeMod", minecraftMcpJar)

val verifyBenchSelections = tasks.register<JavaExec>("verifyBenchSelectionContracts") {
    group = "verification"
    description = "Checks the default, exact, prefix, list and isolated Bench selections without starting a game"
    classpath = sourceSets["bench"].runtimeClasspath
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    mainClass.set("org.unitego.lobecorp.bench.BenchProviderSelectionCheck")
    val failures = mutableListOf<String>()
    fun expect(side: String, filter: String, vararg ids: String) {
        val selection = selectBenchScenarios(benchCatalog.getValue(side), filter)
        if (ids.isEmpty()) {
            if (selection.problem == null) failures.add("$side [$filter] 应拒绝组合或未知项，实际选中 ${selection.ids}")
        } else if (selection.problem != null || selection.ids.toSet() != ids.toSet()) {
            failures.add("$side [$filter] 应选中 ${ids.toList()}，实际 ${selection.problem ?: selection.ids}")
        }

        val effective = if (selection.problem == null) selection.ids.joinToString(",") else filter
        val expected = ids.joinToString(",")
        args(side, effective, expected)
        if (filter != effective && selection.scenarios.none { it.solo }) args(side, filter, expected)
    }
    expect("server", "", "lobecorp.sweeper-ai")
    expect("server", "lobecorp.animation-alignment", "lobecorp.animation-alignment")
    expect("server", "lobecorp.animation-alignment, lobecorp.gecko-eval*", "lobecorp.animation-alignment", "lobecorp.gecko-evaluation")
    expect("server", "lobecorp.native-hand-*", "lobecorp.native-hand-combat")
    expect("server", "lobecorp.animation-*")
    expect("server", "lobecorp.sweeper-ai,lobecorp.unknown")
    expect("client", "", "lobecorp.sweeper-render", "lobecorp.horde-tide-acceptance", "lobecorp.corpse-render",
        "lobecorp.sweeper30-ai", "lobecorp.sweeper30-noai", "lobecorp.corpse-random100")
    expect("client", "lobecorp.sweeper30-*", "lobecorp.sweeper30-ai", "lobecorp.sweeper30-noai")
    expect("client", "lobecorp.sweeper-render, lobecorp.corpse-render", "lobecorp.sweeper-render", "lobecorp.corpse-render")
    expect("client", "lobecorp.horde-encounter-performance", "lobecorp.horde-encounter-performance")
    expect("client", "lobecorp.horde-encounter-performance,lobecorp.sweeper-render")
    expect("client", "lobecorp.horde-*")
    expect("client", "lobecorp.photon-12-run-*")
    expect("client", benchFilter(null, null, null, null, photonDefaultFilter), "lobecorp.photon-11-global-contracts")
    expect("client", benchFilter("", null, null, null, photonDefaultFilter), "lobecorp.photon-11-global-contracts")
    expect("client", benchFilter(null, null, null, photonVisualScenario, photonDefaultFilter), photonVisualScenario)
    expect("server", benchFilter("lobecorp.native-hand-combat", null, "lobecorp.sweeper-ai", null, ""), "lobecorp.native-hand-combat")
    expect("client", "lobecorp.photon-09-workspace-contract")
    expect("client", benchFilter(null, "lobecorp.photon-07-workspace-review", "lobecorp.sweeper-render", null, photonDefaultFilter),
        "lobecorp.photon-07-workspace-review")
    inputs.file(catalogFile)
    doFirst { check(failures.isEmpty()) { failures.joinToString("\n") } }
}
tasks.check { dependsOn(verifyBenchSelections) }
tasks.register("localCheck") {
    group = "verification"
    description = "Checks code, existing generated resources and Bench selections without assembling a release JAR"
    dependsOn(tasks.test, verifyGeneratedResources, verifyBenchSelections)
}

for (side in listOf("server", "client")) {
    val name = side.replaceFirstChar(Char::uppercaseChar)
    val selection = benchSelections.getValue(side)
    val problem = selection.problem
    val validate = tasks.register("validateBench${name}Selection") {
        group = "verification"
        inputs.property("selection", selection.ids)
        inputs.property("problem", problem.orEmpty())
        val ids = selection.ids.joinToString(", ")
        doLast {
            check(problem == null) { problem.orEmpty() }
            logger.lifecycle("Bench $side: $ids")
        }
    }
    tasks.named("cleanBench${name}Results") { dependsOn(validate) }
    val participant = if (side == "server") "PairedServer" else "RemoteClient"
    tasks.matching { it.name == "runBench$name" || it.name == "runBench$participant" }.configureEach { dependsOn(validate) }
    afterEvaluate {
        for (run in listOf("bench$name", "bench$participant")) {
            neoForge.runs.named(run) {
                if (side == "server") sourceSet.set(benchServerRuntime)
                systemProperty("modBench.scenarios", if (problem == null) selection.ids.joinToString(",") else requestedBenchFilter)
                if (side == "client" && selection.scenarios.any { it.requiresHybrid }) {
                    systemProperty("lobecorp.photon.creation.mode", "hybrid")
                }
                if (run == "benchClient" && photonMode) {
                    if (photonHost) systemProperties.put("mcp.port", minecraftMcpGamePort)
                    photonPreviewFx.orNull?.let {
                        systemProperty("lobecorp.photon.previewFx", it)
                        systemProperty("lobecorp.photon.bench.preserveWindow", "true")
                    }
                }
            }
        }
    }
    val archived = tasks.register<VerifyBenchReportTask>("verifyArchivedBench${name}Report") {
        group = "verification"
        description = "Verifies an existing $side summary and its artifacts without starting a game"
        reportFile.set(layout.projectDirectory.file(providers.gradleProperty("benchReport")))
        expectedRunType.set(side)
    }
    val current = tasks.named<VerifyBenchReportTask>("verifyBench${name}Report")
    fun VerifyBenchReportTask.configureContract(replay: Boolean) {
        dependsOn(validate)
        val standardMetric = if (side == "server") "server.tick.duration" else "client.frame.interval"
        val expectedMetrics = selection.scenarios.associate { it.id to listOfNotNull(standardMetric, it.metric) }
        expectedScenarioIds.set(selection.ids)
        expectedLoadedModIds.set(buildList {
            addAll(listOf("minecraft", "neoforge", modId, "modbench_runtime"))
            if (side == "client" && (photonMode || riftBenchCase != null)) add("photon")
            if (side == "client" && photonHost && !previewMode) addAll(listOf("sodium", "mcpmod"))
        })
        expectedArtifactPaths.set(buildList {
            for (scenario in selection.scenarios) {
                if (scenario.id != riftBenchScenario) add("artifacts/samples/${scenario.id}.jsonl")
                addAll(scenario.artifacts)
            }
            if (side == "client" && previewMode) {
                addAll(listOf("artifacts/photon-preview/top-020.png", "artifacts/photon-preview/oblique-030.png"))
            }
        })
        inputs.property("metricsByScenario", expectedMetrics)
        val report = reportFile
        val requiredRiftMode = riftBenchSampling.takeIf { riftBenchScenario in selection.ids }
        val requiredJfr = benchJfrEnabled.takeIf { !replay || requiredRiftMode != null }
        inputs.property("expectedJfr", requiredJfr?.toString() ?: "recorded")
        inputs.property("riftSampling", requiredRiftMode.orEmpty())
        doLast {
            val file = report.get().asFile
            val root = groovy.json.JsonSlurper().parse(file) as Map<*, *>
            val rows = (root["scenarios"] as List<*>).map { it as Map<*, *> }.filterNot { it["status"] == "SKIPPED" }
            val ids = rows.map { it["id"] as String }
            check(ids.size == expectedMetrics.size && ids.toSet() == expectedMetrics.keys) { "报告实际场景 $ids，预期 ${expectedMetrics.keys}" }
            val parameters = (root["run"] as Map<*, *>)["parameters"] as Map<*, *>
            val recordedJfr = parameters["jfrEnabled"] as Boolean
            check(requiredJfr == null || recordedJfr == requiredJfr) { "报告中的 Bench JFR 开关与当前选择不一致" }
            val paths = (root["artifacts"] as List<*>).map { (it as Map<*, *>)["path"] }.toSet()
            if (requiredRiftMode != null) {
                val sampling = groovy.json.JsonSlurper().parse(file.parentFile.resolve("artifacts/custom/rift-sampling.json")) as Map<*, *>
                check(sampling["mode"] == requiredRiftMode) { "裂缝实测采样档位为 ${sampling["mode"]}，预期 $requiredRiftMode" }
            }
            for (row in rows) {
                val id = row["id"] as String
                check(row["status"] == "PASSED") { "场景 $id 的结果为 ${row["status"]}" }
                val metrics = (row["metrics"] as List<*>).map { (it as Map<*, *>)["name"] }
                val missing = expectedMetrics.getValue(id).filterNot(metrics::contains)
                check(missing.isEmpty()) { "场景 $id 缺少指标 ${missing.joinToString()}" }
                val recording = "artifacts/jfr/$id.jfr"
                val recordingFile = file.parentFile.resolve(recording)
                val present = recording in paths && recordingFile.isFile && recordingFile.length() > 0
                check(if (recordedJfr) present else recording !in paths && !recordingFile.exists()) {
                    "场景 $id 的 JFR 制品与报告开关不一致：$recording"
                }
            }
        }
    }
    current.configure { configureContract(false) }
    archived.configure { configureContract(true) }
}

if (photonBenchEnabled.get()) {
    val photonShader = layout.projectDirectory.file("run/client/shaderpacks/ComplementaryReimagined_r5.9.3.zip")
    val photonShaderEnabled = providers.gradleProperty("photonShader").map(String::toBoolean).orElse(photonHost)
    val photonSparkBackground = providers.gradleProperty("photonSpark").map(String::toBoolean).orElse(photonHost)
    val photonBenchDirectory = backgroundDirectory?.map { it.dir("game") } ?: layout.buildDirectory.dir("modBench/runs/default/client")
    tasks.named("prepareBenchClientOptions") {
        if (photonShaderEnabled.get()) inputs.file(photonShader)
        inputs.property("photonShaderEnabled", photonShaderEnabled)
        inputs.property("photonSparkBackground", photonSparkBackground)
        doLast {
            val directory = photonBenchDirectory.get().asFile
            val shaderEnabled = photonShaderEnabled.get()
            if (shaderEnabled) {
                val shaderDirectory = directory.resolve("shaderpacks")
                shaderDirectory.mkdirs()
                photonShader.asFile.copyTo(shaderDirectory.resolve(photonShader.asFile.name), overwrite = true)
            }
            directory.resolve("config").mkdirs()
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
    scenarioFilter.set(requestedBenchFilter)
    if (riftBenchCase != null) {
        clientVsync = false
        clientFpsLimit = 120
        clientSimulationDistance = 8
    }
    clientRequireWindowFocus = backgroundBench == null && riftBenchCase == null &&
            providers.gradleProperty("photonRequireFocus").map(String::toBoolean).orElse(true).get()
    // 2分钟浪潮需要2400测量tick，放大阶段超时以免被默认1200截断。
    phaseTimeoutTicks.set(3600L)
    expectedProviderCount = 1
    seed = 7
    jfrEnabled = benchJfrEnabled
    serverLevelType = "minecraft:flat"
    clientWorldPreset = "flat"
    clientWorldId = if (riftBenchCase == null) "lobecorp-bench" else "rift-bench"
    clientWindowWidth = providers.gradleProperty("benchWindowWidth").map(String::toInt).getOrElse(2560)
    clientWindowHeight = providers.gradleProperty("benchWindowHeight").map(String::toInt).getOrElse(1494)
}

if (backgroundDirectory != null) {
    val game = backgroundDirectory.map { it.dir("game") }
    val report = backgroundDirectory.map { it.dir("report") }
    val width = providers.gradleProperty("benchWindowWidth").getOrElse("2560")
    val height = providers.gradleProperty("benchWindowHeight").getOrElse("1494")
    afterEvaluate {
        neoForge.runs.named("benchClient") {
            gameDirectory = game.get().asFile
            if (queenWindowBootstrap != null) {
                loadedMods.set(listOf(neoForge.mods[modId], neoForge.mods["lobecorp_queen_bench"]))
                systemProperty("lobecorp.queen.readyWorld", providers.gradleProperty("queenReadyWorld").getOrElse("false").toBooleanStrict().toString())
            }
            systemProperty("modBench.resultDirectory", report.get().asFile.absolutePath)
            systemProperty("lobecorp.developmentWindowTestMode", "background")
            systemProperty("lobecorp.photon.bench.preserveWindow", "true")
            systemProperty("spark.backgroundProfiler", "false")
            programArguments.addAll("--width", width, "--height", height)
        }
    }
    tasks.named<PrepareBenchClientOptionsTask>("prepareBenchClientOptions") {
        gameDirectory.set(game)
        doLast {
            val directory = game.get().asFile
            val config = directory.resolve("config")
            config.mkdirs()
            config.resolve("fml.toml").writeText("earlyWindowControl = false\n")
            val options = directory.resolve("options.txt")
            val kept = options.readLines().filterNot { it.startsWith("fullscreen:") || it.startsWith("soundCategory_master:") }
            options.writeText((kept + listOf("fullscreen:false", "soundCategory_master:0.0")).joinToString("\n", postfix = "\n"))
        }
    }
    tasks.named<Delete>("cleanBenchClientResults") {
        setDelete(setOf(report))
        doFirst { check(!report.get().asFile.exists()) { "后台基准批次已有证据，请更换批次名" } }
    }
    tasks.named<CollectBenchArtifactsTask>("collectBenchClientArtifacts") {
        resultDirectory.set(report)
        gameLogsDirectory.set(game.map { it.dir("logs") })
        crashReportsDirectory.set(game.map { it.dir("crash-reports") })
        bundleDirectory.set(backgroundDirectory.map { it.dir("bundle") })
    }
    tasks.named<VerifyBenchReportTask>("verifyBenchClientReport") {
        reportFile.set(report.map { it.file("summary.json") })
    }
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
    }
}

val serverSelection = benchSelections.getValue("server")
val isolatedServerScenario = serverSelection.scenarios.singleOrNull()?.takeIf { it.world != null && serverSelection.problem == null }
if (isolatedServerScenario != null) {
    val isolatedDirectory = layout.buildDirectory.dir("modBench/${isolatedServerScenario.id.removePrefix("lobecorp.")}")
    val game = isolatedDirectory.map { it.dir("server") }
    val report = isolatedDirectory.map { it.dir("report") }
    afterEvaluate {
        neoForge.runs.named("benchServer") {
            gameDirectory = game.get().asFile
            systemProperty("modBench.resultDirectory", report.get().asFile.absolutePath)
            programArguments.addAll("--port", "0")
        }
    }
    tasks.named<PrepareBenchServerWorldTask>("prepareBenchServerWorld") {
        gameDirectory.set(game)
        if (isolatedServerScenario.world == "unpaused") {
            val serverProperties = game.map { it.file("server.properties") }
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
        setDelete(setOf(report))
    }
    tasks.named<CollectBenchArtifactsTask>("collectBenchServerArtifacts") {
        resultDirectory.set(report)
        gameLogsDirectory.set(game.map { it.dir("logs") })
        crashReportsDirectory.set(game.map { it.dir("crash-reports") })
        bundleDirectory.set(isolatedDirectory.map { it.dir("bundle") })
    }
    tasks.named<VerifyBenchReportTask>("verifyBenchServerReport") {
        reportFile.set(report.map { it.file("summary.json") })
    }
}

// 资源展开、发布与内部测试制品
tasks.processResources {
    val replaceProperties = mapOf(
        "minecraft_version" to minecraftVersion,
        "seed_version" to seedVersion,
        "ego_curios_version" to contentVersions.getValue("EGO-Curios"),
        "ego_equipment_version" to contentVersions.getValue("EGO-Equipment"),
        "ego_abnormalities_version" to contentVersions.getValue("EGO-Abnormalities"),
        "containment_version" to contentVersions.getValue("Containment"),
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
    dependsOn(verifyReleaseResources, tasks.named("verifyProductionJarHasNoBenchContent"))
    archiveFileName.set(artifactName.map { "$it-internal-test.zip" })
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
        workingDir(photonMcpBridge)
        commandLine(listOf("node", "scripts/check-effect-tools.mjs") + arguments)
        val port = minecraftMcpGamePort
        inputs.property("minecraftMcpGamePort", port)
        doFirst {
            environment.remove("PHOTON_MCP_PORT")
            environment("MC_MCP_PORT", port.get())
        }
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
        "BenchMod Compile" to listOf("compileBenchJava"),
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
