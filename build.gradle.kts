plugins{
    java
}

sourceSets.main{
    java.setSrcDirs(listOf("src"))
}

val mindustryVersion = "v160"
val isWindows = System.getProperty("os.name").lowercase().contains("windows")
val sdkRoot: String? = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
val projectName = project.name

repositories{
    mavenCentral()
    ivy{
        url = uri("https://github.com/")
        patternLayout{
            val pattern = when(mindustryVersion){
                "latest" -> "/[organisation]/[module]/releases/[revision]/download/dependencies.jar"
                "be" -> "/[organisation]/[module]/releases/download/master/[revision].jar"
                else -> "/[organisation]/[module]/releases/download/[revision]/dependencies.jar"
            }
            val path = pattern.substring(0, pattern.lastIndexOf('/'))
            artifact("$path/[classifier].jar")
            artifact(pattern.replaceFirst(Regex("""\.jar$"""), "(-[classifier]).jar"))
        }
        metadataSources{ artifact() }
        content{
            if(mindustryVersion == "be"){
                includeVersion("Anuken", "MindustryBuilds", "latest")
            }else{
                includeVersion("Anuken", "Mindustry", mindustryVersion)
            }
        }
    }
}

java{
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// Prefer a locally downloaded game jar: GitHub release downloads can be extremely slow here.
val localGameJar = file("libs/dependencies.jar")

dependencies{
    if(localGameJar.exists() && localGameJar.length() > 15_000_000L){
        compileOnly(files(localGameJar))
    }else{
        compileOnly(if(mindustryVersion == "be") "Anuken:MindustryBuilds:latest" else "Anuken:Mindustry:$mindustryVersion")
    }
}

// ---- Android packaging ----
// Mindustry on Android loads java mods through DexClassLoader, so the jar must also contain classes.dex.
// Desktop ignores it and keeps using the .class files, so one jar works everywhere.
val sdkDir: File? = listOfNotNull(
    System.getenv("ANDROID_HOME"),
    System.getenv("ANDROID_SDK_ROOT"),
    System.getProperty("user.home")?.let{ "$it/AppData/Local/Android/Sdk" },
    System.getProperty("user.home")?.let{ "$it/Android/Sdk" }
).map{ file(it) }.firstOrNull{ it.isDirectory }

fun newestDirWith(parent: File?, names: List<String>): File? =
    parent?.listFiles()?.sortedByDescending{ it.name }?.firstOrNull{ dir -> names.any{ File(dir, it).exists() } }

val buildToolsDir = newestDirWith(sdkDir?.resolve("build-tools"), listOf("d8.bat", "d8"))
val androidJar = newestDirWith(sdkDir?.resolve("platforms"), listOf("android.jar"))?.resolve("android.jar")

val dexInput = layout.buildDirectory.file("dex-input.jar")
val dexOutput = layout.buildDirectory.dir("dex")

val dexClassesJar = tasks.register<Jar>("dexClassesJar"){
    dependsOn(tasks.classes)
    archiveFileName.set("dex-input.jar")
    destinationDirectory.set(layout.buildDirectory)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(layout.buildDirectory.dir("classes/java/main"))
    include("**/*.class")
}

val dex = tasks.register("dex"){
    group = "build"
    description = "Converts the compiled classes into classes.dex so the jar loads on Android."
    dependsOn(dexClassesJar)
    outputs.file(dexOutput.map{ it.file("classes.dex") })
    onlyIf{ buildToolsDir != null && androidJar != null }
    doLast{
        val d8 = buildToolsDir!!.resolve(if(isWindows) "d8.bat" else "d8")
        val out = dexOutput.get().asFile
        out.mkdirs()
        File(out, "classes.dex").delete()

        val cmd = mutableListOf(
            d8.absolutePath,
            "--min-api", "21",
            "--lib", androidJar!!.absolutePath
        )
        if(localGameJar.exists()) cmd.addAll(listOf("--classpath", localGameJar.absolutePath))
        cmd.addAll(listOf("--output", out.absolutePath, dexInput.get().asFile.absolutePath))

        val code = ProcessBuilder(cmd).inheritIO().start().waitFor()
        if(code != 0) throw GradleException("d8 failed with exit code $code")
        println("classes.dex: ${File(out, "classes.dex").length()} bytes")
    }
}

tasks.jar{
    archiveFileName.set("MoreDrones.jar")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    dependsOn(dex)

    doFirst{
        if(!File(dexOutput.get().asFile, "classes.dex").exists()){
            logger.warn("[more-drones] classes.dex is missing: this jar will work on desktop but NOT on Android. Set ANDROID_HOME/ANDROID_SDK_ROOT or install the Android SDK build-tools.")
        }
    }

    from(configurations.runtimeClasspath.map{ files ->
        files.map{ if(it.isDirectory) it else zipTree(it) }
    })

    from(dexOutput){
        include("classes.dex")
    }

    from(projectDir){
        include("mod.hjson")
        include("icon.png")
    }

    from("assets/"){
        include("**")
    }
}
