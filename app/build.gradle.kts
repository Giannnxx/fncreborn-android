import java.io.Closeable
import java.net.CookieHandler
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLClassLoader
import java.net.URLEncoder
import java.util.zip.ZipInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.fncreborn.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.fncreborn.qxkpzm"
        minSdk = 33
        targetSdk = 35
        versionCode = 102
        versionName = "1.0.2"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            // ReXGlue loads librexgpu-xenos.so and libadrenotools hook libraries
            // by file path from nativeLibraryDir, so .so libs must be unpacked.
            useLegacyPackaging = true
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.directories.add(
                layout.buildDirectory.dir("generated/rootJniLibs").get().asFile.absolutePath
            )
        }
    }
}

val jniArm64Dir = file("src/main/jniLibs/arm64-v8a")
val driveDownloadMarker = layout.buildDirectory.file("drive_native_libs.marker")

val sevenZipTools by configurations.creating

val fetchNativeLibs = tasks.register("fetchNativeLibs") {
    val driveFileId = "1VudC387N4k5OCONZLovxGEV9Kziaor9E"
    val markerFile = driveDownloadMarker.get().asFile
    inputs.files(sevenZipTools)
    outputs.file(markerFile)
    onlyIf {
        !File(jniArm64Dir, "libmain.so").isFile ||
            !File(jniArm64Dir, "librexruntime.so").isFile
    }

    doLast {
        jniArm64Dir.mkdirs()
        markerFile.parentFile.mkdirs()

        val cookieManager = CookieManager().apply {
            setCookiePolicy(CookiePolicy.ACCEPT_ALL)
        }
        CookieHandler.setDefault(cookieManager)

        fun openUrl(urlStr: String): HttpURLConnection {
            var current = urlStr
            repeat(10) {
                val conn = (URI(current).toURL().openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location") ?: return conn
                    conn.disconnect()
                    current = URI(current).resolve(loc).toString()
                } else {
                    return conn
                }
            }
            throw GradleException("Too many redirects fetching $urlStr")
        }

        val tempBin = File(temporaryDir, "drive_download.bin")
        try {
            var conn = openUrl("https://drive.google.com/uc?export=download&id=$driveFileId")
            var contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                val html = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val actionMatch = Regex("""action="([^"]+)"""").find(html)?.groupValues?.get(1)
                val hiddenInputs = Regex("""<input[^>]*type="hidden"[^>]*>""").findAll(html).mapNotNull { tag ->
                    val name = Regex("""name="([^"]+)"""").find(tag.value)?.groupValues?.get(1)
                    val value = Regex("""value="([^"]*)"""").find(tag.value)?.groupValues?.get(1)
                    if (name != null && value != null) name to value else null
                }.toList()

                val confirmUrl = if (actionMatch != null && hiddenInputs.isNotEmpty()) {
                    val query = hiddenInputs.joinToString("&") { (k, v) ->
                        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
                    }
                    if (actionMatch.contains("?")) "$actionMatch&$query" else "$actionMatch?$query"
                } else {
                    val confirmToken = Regex("""confirm=([0-9A-Za-z_]+)""").find(html)?.groupValues?.get(1)
                    if (confirmToken != null) {
                        "https://drive.usercontent.google.com/download?id=$driveFileId&export=download&confirm=$confirmToken"
                    } else {
                        "https://drive.usercontent.google.com/download?id=$driveFileId&export=download&confirm=t"
                    }
                }
                logger.lifecycle("fetchNativeLibs: Following Google Drive confirmation URL")
                conn = openUrl(confirmUrl)
                contentType = conn.contentType.orEmpty().lowercase()
            }

            val disposition = conn.getHeaderField("Content-Disposition").orEmpty()
            conn.inputStream.use { input ->
                tempBin.outputStream().use { out ->
                    input.copyTo(out)
                }
            }
            conn.disconnect()

            val header = ByteArray(6)
            tempBin.inputStream().use { it.read(header) }
            val isZip = header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            val is7z = header[0] == 0x37.toByte() && header[1] == 0x7A.toByte() &&
                header[2] == 0xBC.toByte() && header[3] == 0xAF.toByte() &&
                header[4] == 0x27.toByte() && header[5] == 0x1C.toByte()
            val isElf = header[0] == 0x7F.toByte() && header[1] == 0x45.toByte() &&
                header[2] == 0x4C.toByte() && header[3] == 0x46.toByte()

            if (is7z) {
                val urls = sevenZipTools.files.map { it.toURI().toURL() }.toTypedArray()
                var extractedSo = 0
                var extractedJava = 0
                URLClassLoader(urls, ClassLoader.getPlatformClassLoader()).use { loader ->
                    val sevenZClass = loader.loadClass("org.apache.commons.compress.archivers.sevenz.SevenZFile")
                    val builder = sevenZClass.getMethod("builder").invoke(null)
                    builder::class.java.getMethod("setFile", File::class.java).invoke(builder, tempBin)
                    val sevenZ = builder::class.java.getMethod("get").invoke(builder) as Closeable
                    sevenZ.use { archive ->
                        val nextEntryMethod = sevenZClass.getMethod("getNextEntry")
                        val readMethod = sevenZClass.getMethod(
                            "read",
                            ByteArray::class.java,
                            Int::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType
                        )
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val entry = nextEntryMethod.invoke(archive) ?: break
                            val isDir = entry::class.java.getMethod("isDirectory").invoke(entry) as Boolean
                            val name = entry::class.java.getMethod("getName").invoke(entry) as String
                            logger.lifecycle("fetchNativeLibs: 7z entry: $name (dir=$isDir)")
                            if (!isDir && name.endsWith(".so")) {
                                val fileName = File(name).name
                                val outFile = File(jniArm64Dir, fileName)
                                outFile.outputStream().use { out ->
                                    while (true) {
                                        val n = readMethod.invoke(archive, buf, 0, buf.size) as Int
                                        if (n <= 0) break
                                        out.write(buf, 0, n)
                                    }
                                }
                                logger.lifecycle("fetchNativeLibs: Extracted $fileName (${outFile.length()} bytes)")
                                extractedSo++
                            } else if (!isDir && name.contains("org/libsdl/app/") && name.endsWith(".java")) {
                                val sdlDir = file("src/main/java/org/libsdl/app")
                                sdlDir.mkdirs()
                                val outFile = File(sdlDir, File(name).name)
                                outFile.outputStream().use { out ->
                                    while (true) {
                                        val n = readMethod.invoke(archive, buf, 0, buf.size) as Int
                                        if (n <= 0) break
                                        out.write(buf, 0, n)
                                    }
                                }
                                logger.lifecycle("fetchNativeLibs: Extracted SDL Java ${outFile.name}")
                                extractedJava++
                            }
                        }
                    }
                }
                logger.lifecycle("fetchNativeLibs: Extracted $extractedSo .so and $extractedJava .java file(s) from 7z")
                markerFile.writeText("7z:$extractedSo:$extractedJava")
            } else if (isZip) {
                var extractedCount = 0
                ZipInputStream(tempBin.inputStream().buffered()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val name = entry.name
                            if (name.endsWith(".so")) {
                                val fileName = File(name).name
                                val outFile = File(jniArm64Dir, fileName)
                                outFile.outputStream().use { out -> zis.copyTo(out) }
                                logger.lifecycle("fetchNativeLibs: Extracted $fileName (${outFile.length()} bytes)")
                                extractedCount++
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
                logger.lifecycle("fetchNativeLibs: Extracted $extractedCount .so file(s) from ZIP into ${jniArm64Dir.absolutePath}")
                markerFile.writeText("zip:$extractedCount")
            } else if (isElf) {
                val fileName = Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""")
                    .find(disposition)?.groupValues?.get(1)
                    ?.let { File(it).name }
                    ?.takeIf { it.endsWith(".so") }
                    ?: "libmain.so"
                val outFile = File(jniArm64Dir, fileName)
                tempBin.copyTo(outFile, overwrite = true)
                logger.lifecycle("fetchNativeLibs: Saved ELF library $fileName (${outFile.length()} bytes) into ${jniArm64Dir.absolutePath}")
                markerFile.writeText("elf:$fileName")
            } else {
                val preview = tempBin.readText().take(300)
                logger.warn("fetchNativeLibs: Downloaded ${tempBin.length()} bytes (contentType=$contentType) which is neither 7z, ZIP, nor ELF. Preview: $preview")
            }
        } catch (e: Exception) {
            logger.warn("fetchNativeLibs: Could not download/extract native libs from Google Drive: ${e.message}", e)
        } finally {
            tempBin.delete()
        }
    }
}

val stageRootNativeLibs = tasks.register<Copy>("stageRootNativeLibs") {
    dependsOn(fetchNativeLibs)
    from(rootDir) {
        include("*.so")
        exclude { fileTreeElement ->
            File(jniArm64Dir, fileTreeElement.name).exists()
        }
    }
    into(layout.buildDirectory.dir("generated/rootJniLibs/arm64-v8a"))
}

tasks.named("preBuild").configure {
    dependsOn(fetchNativeLibs, stageRootNativeLibs)
}

dependencies {
    sevenZipTools("org.apache.commons:commons-compress:1.27.1")
    sevenZipTools("org.tukaani:xz:1.10")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
