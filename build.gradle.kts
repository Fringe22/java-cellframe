plugins {
    `java-library`
    id("io.qameta.allure") version "2.11.2"
}

import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Delete

// Version and group are now defined in gradle.properties

repositories {
    mavenCentral()
}

dependencies {
    // JUnit 5 platform for unit testing
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testImplementation("org.junit.jupiter:junit-jupiter-engine:5.10.1")
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.10.1")
    
    // Mockito for mocking dependencies
    testImplementation("org.mockito:mockito-core:5.7.0")
    testImplementation("org.mockito:mockito-junit-jupiter:5.7.0")
    testImplementation("org.mockito:mockito-inline:5.2.0")
    
    // AssertJ for fluent assertions
    testImplementation("org.assertj:assertj-core:3.24.2")
    
    // Testcontainers for integration testing (if needed)
    testImplementation("org.testcontainers:junit-jupiter:1.19.3")
    
    // JMH for performance testing
    testImplementation("org.openjdk.jmh:jmh-core:1.37")
    testImplementation("org.openjdk.jmh:jmh-generator-annprocess:1.37")
    
    // System rules for testing system properties and environment
    testImplementation("com.github.stefanbirkner:system-lambda:1.2.1")
    
    // JSON processing for testing
    testImplementation("com.fasterxml.jackson.core:jackson-databind:2.16.1")
    
    // Allure reporting
    testImplementation("io.qameta.allure:allure-junit5:2.24.0")
    testImplementation("io.qameta.allure:allure-java-commons:2.24.0")
}

tasks.test {
    useJUnitPlatform()
    
    // Enable detailed test output
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
    
    // Configure test execution
    maxHeapSize = "1g"
    failFast = false
    
    // Enable parallel test execution
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
}

// Task for running integration tests separately
tasks.register<Test>("integrationTest") {
    useJUnitPlatform {
        includeTags("integration")
    }
    group = "verification"
    description = "Runs integration tests"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
}

// Task for running unit tests only
tasks.register<Test>("unitTest") {
    useJUnitPlatform {
        excludeTags("integration", "performance")
    }
    group = "verification"
    description = "Runs unit tests only"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
}

// Task for performance tests
tasks.register<Test>("performanceTest") {
    useJUnitPlatform {
        includeTags("performance")
    }
    group = "verification"
    description = "Runs performance tests"
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
}

// Configure Allure for all test tasks
allure {
    version = "2.24.0"
    adapter {
        aspectjWeaver.set(true)
        frameworks {
            junit5 {
                adapterVersion.set("2.24.0")
            }
        }
    }
}

// Fix task dependencies
tasks.named("compileTestJava") {
    dependsOn("copyNativeLibs")
}

// Configure all test tasks to use Allure
tasks.withType<Test> {
    useJUnitPlatform()
    
    // Allure results directory
    systemProperty("allure.results.directory", "${project.buildDir}/allure-results")
    
    // Enable Allure listener
    systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
}

// Task for CI-safe testing with Allure report generation
tasks.register<Test>("testWithAllureReport") {
    group = "verification"
    description = "Runs CI-safe tests and generates Allure report"
    
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    
    // Detect CI environment
    val isCIEnvironment = System.getenv("CI") == "true"
    
    // Configure test selection based on environment
    if (isCIEnvironment) {
        // In CI: Only run smoke tests to avoid JVM crashes
        useJUnitPlatform {
            includeTags("smoke")
            excludeTags("integration", "native-dependent", "performance")
        }
        
        // Conservative CI settings
        maxHeapSize = "512m"
        systemProperty("junit.jupiter.execution.parallel.enabled", "false")
        systemProperty("cellframe.ci.environment", "true")
        systemProperty("cellframe.native.libraries.skip", "true")
        
        // Force single-threaded execution
        maxParallelForks = 1
        
    } else {
        // Local development: Run all tests except problematic ones
        useJUnitPlatform {
            excludeTags("native-dependent")
        }
        
        // More resources for local testing
        maxHeapSize = "1g"
        systemProperty("junit.jupiter.execution.parallel.enabled", "true")
        systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    }
    
    // Common configuration
    failFast = false
    
    // Detailed logging
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
        showStandardStreams = isCIEnvironment // Only in CI for debugging
    }
    
    // Allure configuration
    systemProperty("allure.results.directory", "${project.buildDir}/allure-results")
    systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
    
    // Environment info for Allure
    systemProperty("allure.link.tms.pattern", "https://gitlab.demlabs.net/cellframe/java-cellframe/-/issues/{}")
    systemProperty("allure.link.issue.pattern", "https://gitlab.demlabs.net/cellframe/java-cellframe/-/issues/{}")
    
    // Finalized by Allure report generation
    finalizedBy("allureReport")
}

// Task for full local testing (development only)
tasks.register<Test>("testAllLocal") {
    group = "verification"
    description = "Runs all tests locally (not for CI)"
    
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    
    // Only exclude the most problematic tests
    useJUnitPlatform {
        excludeTags("native-dependent")
    }
    
    // Full resources for comprehensive testing
    maxHeapSize = "2g"
    failFast = false
    
    // Enable parallel execution for speed
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
    
    // Allure configuration
    systemProperty("allure.results.directory", "${project.buildDir}/allure-results")
    systemProperty("junit.jupiter.extensions.autodetection.enabled", "true")
    
    // Detailed logging
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
    
    finalizedBy("allureReport")
}

// Custom task for generating Allure report with CI-friendly output
tasks.register("generateAllureReport") {
    group = "reporting"
    description = "Generates Allure HTML report"
    dependsOn("testWithAllureReport")
    
    doLast {
        exec {
            commandLine("allure", "generate", "${project.buildDir}/allure-results", "--output", "${project.buildDir}/allure-report", "--clean")
        }
    }
}

val forcedPlatform: String? = project.findProperty("platform") as String?
val targetPlatform = forcedPlatform?.lowercase() ?: when {
    System.getProperty("os.name").lowercase().contains("windows") -> "windows"
    System.getProperty("os.name").lowercase().contains("mac") -> "darwin"
    System.getProperty("os.name").lowercase().contains("linux") -> "linux"
    else -> "android" // Default to android if not recognized (can be overridden)
}
val forcedArch: String? = project.findProperty("arch") as String?
val targetArch = forcedArch ?: when (targetPlatform) {
    "windows" -> "amd64"
    "darwin" -> {
        when (System.getProperty("os.arch")) {
            "aarch64" -> "arm64"
            else -> "x86_64"
        }
    }
    "android" -> "arm64-v8a" // Default Android ABI
    else -> "amd64" // Default for Linux and others
}

if (targetPlatform == "linux") {
    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(11))
        }
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

repositories {
    mavenCentral()
}

tasks.named<Jar>("jar") {
    enabled = true
    manifest {
        attributes("Main-Class" to "cellframe.SignTool")
    }
    from(sourceSets.main.get().output)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    dependsOn("copyNativeLibs")
}

// Define OS-specific flags
val dapOsFlags = mutableListOf<String>().apply {
    when (targetPlatform) {
        "darwin" -> {
            add("-DDAP_OS_UNIX=1")
            add("-DDAP_OS_DARWIN=1")
            add("-DDARWIN=1")
            add("-DDAP_OS_BSD=1")
        }
        "linux" -> {
            add("-DDAP_OS_UNIX=1")
            add("-DDAP_OS_LINUX=1")
        }
        "windows" -> {
            add("-DDAP_OS_WINDOWS=1")
            add("-D_WIN32")
        }
    }
}

// MXE root for Windows, concurrency
val mxeRoot: String = System.getenv("MXE_ROOT") ?: "/opt/mxe"
val numCores: Int = Runtime.getRuntime().availableProcessors().takeIf { it > 0 } ?: 3

// SDK directories
val sdkDir = file("$projectDir/cellframe-sdk")
val nativeBuildDir = file("$buildDir/native/$targetPlatform/$targetArch")

// Task: configure cellframe-sdk with CMake
tasks.register<Exec>("cmakeSdk") {
    group = "build"
    description = "Configure cellframe-sdk for $targetPlatform-$targetArch"
    doFirst { nativeBuildDir.mkdirs() }
    workingDir = nativeBuildDir

    val cmakeArgs = mutableListOf(
        "cmake",
        "-S", sdkDir.absolutePath,
        "-B", nativeBuildDir.absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DINSTALL_SDK=ON",
        "-DCELLFRAME_NO_OPTIMIZATION=1",
        "-DBUILD_TESTS=OFF",
        "-DCMAKE_INSTALL_PREFIX=${sdkDir.absolutePath}/install",
    )

    if (targetPlatform == "windows") {
        val mxeTriple = when (targetArch) {
            "amd64" -> "x86_64-w64-mingw32.static"
            "386" -> "i686-w64-mingw32.static"
            else -> throw GradleException("Unsupported arch for MXE: $targetArch")
        }
        val toolchainFile = file("$mxeRoot/usr/$mxeTriple/share/cmake/mxe-conf.cmake")
        doFirst {
            if (!toolchainFile.exists()) {
                throw GradleException("MXE toolchain file not found: $toolchainFile")
            }
        }

        environment("PATH", "${mxeRoot}/usr/bin:${System.getenv("PATH")}")
        cmakeArgs.addAll(listOf(
            "-DCMAKE_TOOLCHAIN_FILE=${toolchainFile.absolutePath}",
            "-DCMAKE_SYSTEM_NAME=Windows",
            "-DCMAKE_SYSTEM_PROCESSOR=$targetArch"
        ))
    }

    // Add macOS specific architecture flag for arm64
    if (targetPlatform == "darwin" && targetArch == "arm64") {
        cmakeArgs.add("-DCMAKE_OSX_ARCHITECTURES=arm64")
        cmakeArgs.add("-DCMAKE_C_FLAGS=-arch arm64")
        cmakeArgs.add("-DCMAKE_CXX_FLAGS=-arch arm64")
    }

    // Filter out problematic flags for Darwin arm64
    if (targetPlatform == "darwin" && targetArch == "arm64") {
        cmakeArgs.removeIf { it.contains("-march=core2") }
    }

    if (targetPlatform == "android") {
        val androidNdkRoot = System.getenv("ANDROID_NDK_ROOT")
        if (androidNdkRoot == null) {
            throw GradleException("ANDROID_NDK_ROOT environment variable is not set.")
        }
        val androidApi = project.findProperty("androidApi") as String? ?: "21" // Default Android API level
        cmakeArgs.addAll(listOf(
            "-DCMAKE_TOOLCHAIN_FILE=${androidNdkRoot}/build/cmake/android.toolchain.cmake",
            "-DANDROID_NDK=$androidNdkRoot",
            "-DANDROID_ABI=$targetArch",
            "-DANDROID_NATIVE_API_LEVEL=$androidApi",
            "-DANDROID_TOOLCHAIN=clang",
            "-DANDROID_PLATFORM=android-$androidApi",
            "-DANDROID_USE_LEGACY_TOOLCHAIN_FILE=OFF", // Try non-legacy toolchain
            "-DANDROID_CPP_FEATURES=exceptions", // Explicitly enable C++ features
            "-DANDROID_CPP_FEATURES=rtti", // Explicitly enable C++ features
            "-DANDROID_STL=c++_static", // Explicitly set STL
            "-G", "Ninja", // Use Ninja generator for Android
            "-DDAP_CRYPTO_XKCP_PLAINC=ON" // Force plain-c implementation for Android
        ))
        // Add workaround only for armeabi-v7a
        if (targetArch == "armeabi-v7a") {
            cmakeArgs.addAll(listOf(
                "-DCMAKE_C_FLAGS=-Dfseeko=fseek -Dftello=ftell",
                "-DCMAKE_CXX_FLAGS=-Dfseeko=fseek -Dftello=ftell"
            ))
        }
    }

    commandLine(cmakeArgs)
}

// Task: build cellframe-sdk
tasks.register<Exec>("makeSdk") {
    group = "build"
    description = "Build cellframe-sdk for $targetPlatform-$targetArch"
    workingDir = nativeBuildDir

    if (targetPlatform == "windows") {
        environment("PATH", "${mxeRoot}/usr/bin:${System.getenv("PATH")}")
        commandLine("make", "-j$numCores")
    } else {
        commandLine("cmake", "--build", nativeBuildDir.absolutePath, "--parallel", numCores.toString())
    }
    dependsOn("cmakeSdk")
}

// Task: install cellframe-sdk
tasks.register<Exec>("installSdk") {
    group = "build"
    description = "Install cellframe-sdk for $targetPlatform-$targetArch"
    workingDir = nativeBuildDir
    commandLine("cmake", "--install", nativeBuildDir.absolutePath)
    dependsOn("makeSdk")
}

// Task: clean cellframe-sdk install directory
tasks.register<Delete>("cleanSdkInstall") {
    group = "build"
    description = "Clean cellframe-sdk install directory"
    delete("${sdkDir.absolutePath}/install")
}

// Task: clean wallet directory before copying
tasks.register<Delete>("cleanWalletDir") {
    group = "build"
    description = "Clean wallet directory of old library files"
    delete(fileTree("$projectDir/src/main/c/wallet") {
        include("libdap_wallet.*")
    })
}

// Task: compile JNI wrapper
tasks.register<Exec>("compileJNI") {
    enabled = true
    group = "build"
    description = "Compile JNI wrapper for $targetPlatform-$targetArch"

    val javaHome = System.getProperty("java.home")
    val sdkInstallDir = "${sdkDir.absolutePath}/install"
    workingDir = file("$projectDir/src/main/c/wallet")

    val outputLibName = when (targetPlatform) {
        "windows" -> "libdap_wallet.dll"
        "darwin" -> "libdap_wallet.dylib"
        else -> "libdap_wallet.so"
    }

    val compileCommand = mutableListOf<String>()
    if (targetPlatform == "windows") {
        val mxeTriple = "x86_64-w64-mingw32.static"
        compileCommand.add("$mxeRoot/usr/bin/$mxeTriple-gcc")
        environment("PATH", "$mxeRoot/usr/bin:${System.getenv("PATH")}")
        val mxeJniInclude = "$mxeRoot/usr/$mxeTriple/include/jni"
        val mxeJniWinInclude = "$mxeRoot/usr/$mxeTriple/include/jni/win32"
        doFirst {
            if (!file(mxeJniInclude).exists() || !file(mxeJniWinInclude).exists()) {
                throw GradleException("MXE JNI headers not found in $mxeJniInclude and $mxeJniWinInclude. Please ensure MXE is installed correctly in the Docker image.")
            }
        }
        compileCommand.addAll(listOf(
            "-I$mxeJniInclude",
            "-I$mxeJniWinInclude",
            "-shared",
            "-std=c11"
        ))
    } else if (targetPlatform == "android") {
        val androidNdkRoot = System.getenv("ANDROID_NDK_ROOT")
        if (androidNdkRoot == null) {
            throw GradleException("ANDROID_NDK_ROOT environment variable is not set.")
        }
        val androidApi = project.findProperty("androidApi") as String? ?: "21"
        val toolchainPrefix = "$androidNdkRoot/toolchains/llvm/prebuilt/linux-x86_64/bin/"
        val ndkCompiler = when (targetArch) {
            "arm64-v8a" -> "${toolchainPrefix}aarch64-linux-android${androidApi}-clang"
            "armeabi-v7a" -> "${toolchainPrefix}armv7a-linux-androideabi${androidApi}-clang"
            "x86" -> "${toolchainPrefix}i686-linux-android${androidApi}-clang"
            "x86_64" -> "${toolchainPrefix}x86_64-linux-android${androidApi}-clang"
            else -> throw GradleException("Unsupported Android ABI: $targetArch")
        }

        compileCommand.add(ndkCompiler)
        compileCommand.addAll(listOf(
            "-shared",
            "-fPIC",
            "-std=c11",
            "-nostdinc++",
            "-I${sdkInstallDir}/include",
            "-I${sdkInstallDir}/include/dap/core",
            "-I${sdkInstallDir}/include/dap/crypto",
            "-I${sdkInstallDir}/include/dap/crypto/XKCP",
            "-I${sdkInstallDir}/include/dap/global_db",
            "-I${sdkInstallDir}/include/dap/io",
            "-I${sdkInstallDir}/include/dap/net",
            "-I${sdkInstallDir}/include/dap/net/client",
            "-I${sdkInstallDir}/include/dap/net/stream/stream",
            "-I${sdkInstallDir}/include/dap/net/stream/session",
            "-I${sdkInstallDir}/include/dap/net/stream/ch",
            "-I${sdkInstallDir}/include/dap/net/link_manager",
            "-I${sdkInstallDir}/include/dap/net/server/http_server",
            "-I${sdkInstallDir}/include/dap/net/server/enc_server",
            "-I${sdkInstallDir}/include/dap/plugin",
            "-I${sdkInstallDir}/include/modules/wallet",
            "-I${sdkInstallDir}/include/modules/common",
            "-I${sdkInstallDir}/include/modules/chain",
            "-I${sdkInstallDir}/include/modules/net",
            "-I${sdkInstallDir}/include/modules/type/blocks",
            "-I${sdkInstallDir}/include/json-c",
            "-L${sdkInstallDir}/lib",
            "-L${sdkInstallDir}/lib/modules/wallet",
            "-L${sdkInstallDir}/lib/modules/common",
            "-L${sdkInstallDir}/lib/modules/chain",
            "-L${sdkInstallDir}/lib/modules/net",
            "-L${sdkInstallDir}/lib/modules/consensus/esbocs",
            "-L${sdkInstallDir}/lib/modules/type/blocks",
            "-L${sdkInstallDir}/lib/dap/crypto",
            "-L${sdkInstallDir}/lib/dap/core",
            "-L${sdkInstallDir}/lib/dap/global_db",
            "-L${sdkInstallDir}/lib/dap/io",
            "-L${sdkInstallDir}/lib/dap/net/app-cli",
            "-L${sdkInstallDir}/lib/dap/net/client",
            "-L${sdkInstallDir}/lib/dap/net/link_manager",
            "-L${sdkInstallDir}/lib/dap/net/server/cli_server",
            "-L${sdkInstallDir}/lib/dap/net/server/enc_server",
            "-L${sdkInstallDir}/lib/dap/net/server/http_server",
            "-L${sdkInstallDir}/lib/dap/net/server/json_rpc",
            "-L${sdkInstallDir}/lib/dap/net/server/json_rpc/rpc_core",
            "-L${sdkInstallDir}/lib/dap/net/server/notify_server",
            "-L${sdkInstallDir}/lib/dap/net/stream/ch",
            "-L${sdkInstallDir}/lib/dap/net/stream/session",
            "-L${sdkInstallDir}/lib/dap/net/stream/stream",
            "-L${sdkInstallDir}/lib/dap/plugin",
            "-L${sdkInstallDir}/lib/modules/channel/chain-net-srv",
            "-L${sdkInstallDir}/lib/modules/channel/chain-net",
            "-L${sdkInstallDir}/lib/modules/consensus/dag-poa",
            "-L${sdkInstallDir}/lib/modules/consensus/none",
            "-L${sdkInstallDir}/lib/modules/mempool",
            "-L${sdkInstallDir}/lib/modules/mining",
            "-L${sdkInstallDir}/lib/modules/net/srv",
            "-L${sdkInstallDir}/lib/modules/service/bridge",
            "-L${sdkInstallDir}/lib/modules/service/stake",
            "-L${sdkInstallDir}/lib/modules/service/voting",
            "-L${sdkInstallDir}/lib/modules/service/vpn",
            "-L${sdkInstallDir}/lib/modules/service/xchange",
            "-L${sdkInstallDir}/lib/modules/type/dag",
            "-L${sdkInstallDir}/lib/dap/json-c/",
            "-ldap_json-c",
            when (targetArch) {
                "arm64-v8a" -> "-ldap-XKCP-plainc"
                "x86_64" -> "-ldap-XKCP-plainc-native"
                else -> "-ldap-XKCP-plainc"
            },
            "-ldap_chain_wallet",
            "-ldap_chain_mempool",
            "-ldap_chain",
            "-ldap_chain_common",
            "-ldap_chain_net",
            "-ldap_crypto_kyber512",
            "-ldap_crypto",
            "-ldap_core",
            "-ldap_global_db",
            "-ldap_io",
            "-ldap_app_cli",
            "-ldap_client",
            "-ldap_link_manager",
            "-ldap_cli_server",
            "-ldap_enc_server",
            "-ldap_http_server",
            "-ldap_json_rpc",
            "-ldap_json_rpc_core",
            "-ldap_notify_srv",
            "-ldap_stream_ch",
            "-ldap_session",
            "-ldap_stream",
            "-ldap_plugin",
            "-ldap_stream_ch_chain_net_srv",
            "-ldap_stream_ch_chain_net",
            "-ldap_chain_cs_dag_poa",
            "-ldap_chain_cs_none",
            "-ldap_chain_crypto",
            "-ldap_chain_net_srv",
            "-ldap_chain_net_srv_bridge",
            "-ldap_chain_net_srv_stake",
            "-ldap_chain_net_srv_voting",
            "-ldap_chain_net_srv_xchange",
            "-ldap_chain_cs_dag",
            "-ldap_chain_cs_blocks",
            "-ldap_chain_cs_esbocs",
            "-lmaxminddb",
            "-llog", // Link against Android log library
            "-landroid",
            "-lc", // Link with C standard library
            "-lm", // Link with math library
            "-include", "stddef.h", // Ensure size_t is defined
            "-include", "sys/types.h", // Include sys/types.h for size_t and other types
            "-include", "sys/socket.h", // Include sys/socket.h for sockaddr_storage
            "-include", "poll.h", // Include poll.h for poll related definitions
            "-DDAP_OS_ANDROID=1",
            "-DDAP_EVENTS_CAPS_EPOLL=1",
            "-DDAP_OS_LINUX=1" // Explicitly define DAP_OS_LINUX for Android
        ))
        // Add workaround only for armeabi-v7a
        if (targetArch == "armeabi-v7a") {
            compileCommand.addAll(listOf(
                "-Dfseeko=fseek",
                "-Dftello=ftell"
            ))
        }
    } else {
        compileCommand.add("gcc")
        val hostJniInclude = "$javaHome/include"
        val hostJniPlatformInclude = "$javaHome/include/$targetPlatform"
        compileCommand.addAll(listOf(
            "-I$hostJniInclude",
            "-I$hostJniPlatformInclude",
            "-shared",
            "-std=c11"
        ))
        if (targetPlatform == "darwin" && targetArch == "arm64") {
            compileCommand.add("-arch")
            compileCommand.add("arm64")
            compileCommand.addAll(listOf(
                "-ldap_core",
                "-ldap-XKCP-plainc-fat-native",
                "-ldap_crypto",
                "-ldap_crypto_kyber512",
                "-ldap_global_db",
                "-ldap_io",
                "-ldap_app_cli",
                "-ldap_client",
                "-ldap_link_manager",
                "-ldap_cli_server",
                "-ldap_enc_server",
                "-ldap_http_server",
                "-ldap_json_rpc",
                "-ldap_json_rpc_core",
                "-ldap_notify_srv",
                "-ldap_stream_ch",
                "-ldap_session",
                "-ldap_stream",
                "-ldap_plugin",
                "-ldap_json-c",
                "-ldap_chain",
                "-ldap_stream_ch_chain_net_srv",
                "-ldap_stream_ch_chain_net",
                "-ldap_chain_common",
                "-ldap_chain_cs_dag_poa",
                "-ldap_chain_cs_esbocs",
                "-ldap_chain_cs_none",
                "-ldap_chain_mempool",
                "-ldap_chain_crypto",
                "-ldap_chain_net",
                "-lmaxminddb",
                "-ldap_chain_net_srv",
                "-ldap_chain_net_srv_bridge",
                "-ldap_chain_net_srv_stake",
                "-ldap_chain_net_srv_voting",
                "-ldap_chain_net_srv_vpn",
                "-ldap_chain_net_srv_xchange",
                "-ldap_chain_cs_blocks",
                "-ldap_chain_cs_dag",
                "-ldap_chain_wallet"
            ))
        } else {
            compileCommand.addAll(listOf(
                "-ldap_json-c",
                "-ldap-XKCP-plainc-native", // Restored for Linux
                "-ldap_chain_wallet",
                "-ldap_chain_mempool",
                "-ldap_chain",
                "-ldap_chain_common",
                "-ldap_chain_net",
                "-ldap_crypto_kyber512",
                "-ldap_crypto",
                "-ldap_core",
                "-ldap_global_db",
                "-ldap_io",
                "-ldap_app_cli",
                "-ldap_client",
                "-ldap_link_manager",
                "-ldap_cli_server",
                "-ldap_enc_server",
                "-ldap_http_server",
                "-ldap_json_rpc",
                "-ldap_json_rpc_core",
                "-ldap_notify_srv",
                "-ldap_stream_ch",
                "-ldap_session",
                "-ldap_stream",
                "-ldap_plugin",
                "-ldap_stream_ch_chain_net_srv",
                "-ldap_stream_ch_chain_net",
                "-ldap_chain_cs_dag_poa",
                "-ldap_chain_cs_none",
                "-ldap_chain_crypto",
                "-ldap_chain_net_srv",
                "-ldap_chain_net_srv_bridge",
                "-ldap_chain_net_srv_stake",
                "-ldap_chain_net_srv_voting",
                "-ldap_chain_net_srv_xchange",
                "-ldap_chain_cs_dag",
                "-ldap_chain_cs_blocks",
                "-ldap_chain_cs_esbocs",
                "-lmaxminddb"
            ))
        }
    }

    compileCommand.addAll(dapOsFlags)
    if (targetPlatform == "linux") {
        compileCommand.addAll(listOf("-pthread", "-D_GNU_SOURCE"))
        compileCommand.addAll(listOf(
            "-Wl,-rpath,${sdkInstallDir}/lib",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/wallet",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/common",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/chain",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/net",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/consensus/esbocs",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/type/blocks",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/crypto",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/core",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/global_db",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/io",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/app-cli",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/client",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/link_manager",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/cli_server",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/enc_server",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/http_server",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/json_rpc",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/json_rpc/rpc_core",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/server/notify_server",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/stream/ch",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/stream/session",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/net/stream/stream",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/plugin",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/channel/chain-net-srv",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/channel/chain-net",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/consensus/dag-poa",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/consensus/none",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/mempool",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/mining",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/net/srv",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/bridge",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/stake",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/voting",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/vpn",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/xchange",
            "-Wl,-rpath,${sdkInstallDir}/lib/modules/type/dag",
            "-Wl,-rpath,${sdkInstallDir}/lib/dap/json-c/"
        ))
        compileCommand.add("-Wl,--whole-archive")
        compileCommand.addAll(listOf(
            "-ldap_core",
            "-ldap-XKCP-plainc-native", // Restored for Linux
            "-ldap_crypto",
            "-ldap_crypto_kyber512",
            "-ldap_global_db",
            "-ldap_io",
            "-ldap_app_cli",
            "-ldap_client",
            "-ldap_link_manager",
            "-ldap_cli_server",
            "-ldap_enc_server",
            "-ldap_http_server",
            "-ldap_json_rpc",
            "-ldap_json_rpc_core",
            "-ldap_notify_srv",
            "-ldap_stream_ch",
            "-ldap_session",
            "-ldap_stream",
            "-ldap_plugin",
            "-ldap_json-c",
            "-ldap_chain",
            "-ldap_stream_ch_chain_net_srv",
            "-ldap_stream_ch_chain_net",
            "-ldap_chain_common",
            "-ldap_chain_cs_dag_poa",
            "-ldap_chain_cs_esbocs",
            "-ldap_chain_cs_none",
            "-ldap_chain_mempool",
            "-ldap_chain_crypto",
            "-ldap_chain_net",
            "-lmaxminddb",
            "-ldap_chain_net_srv",
            "-ldap_chain_net_srv_bridge",
            "-ldap_chain_net_srv_stake",
            "-ldap_chain_net_srv_voting",
            "-ldap_chain_net_srv_vpn",
            "-ldap_chain_net_srv_xchange",
            "-ldap_chain_cs_blocks",
            "-ldap_chain_cs_dag",
            "-ldap_chain_wallet"
        ))
        compileCommand.add("-Wl,--no-whole-archive")
    } else if (targetPlatform == "windows") {
        compileCommand.add("-static-libgcc")
        compileCommand.add("-static")
        compileCommand.add("-Wl,--whole-archive")
        compileCommand.addAll(listOf(
            "-ldap_json-c",
            "-ldap-XKCP-plainc-native", // added for Windows
            "-ldap_chain_wallet",
            "-ldap_chain_mempool",
            "-ldap_chain",
            "-ldap_chain_common",
            "-ldap_chain_net",
            "-ldap_crypto_kyber512",
            "-ldap_crypto",
            "-ldap_core",
            "-ldap_global_db",
            "-ldap_io",
            "-ldap_app_cli",
            "-ldap_client",
            "-ldap_link_manager",
            "-ldap_cli_server",
            "-ldap_enc_server",
            "-ldap_http_server",
            "-ldap_json_rpc",
            "-ldap_json_rpc_core",
            "-ldap_notify_srv",
            "-ldap_stream_ch",
            "-ldap_session",
            "-ldap_stream",
            "-ldap_plugin",
            "-ldap_stream_ch_chain_net_srv",
            "-ldap_stream_ch_chain_net",
            "-ldap_chain_cs_dag_poa",
            "-ldap_chain_cs_none",
            "-ldap_chain_crypto",
            "-ldap_chain_net_srv",
            "-ldap_chain_net_srv_bridge",
            "-ldap_chain_net_srv_stake",
            "-ldap_chain_net_srv_voting",
            "-ldap_chain_net_srv_xchange",
            "-ldap_chain_cs_dag",
            "-ldap_chain_cs_blocks",
            "-ldap_chain_cs_esbocs",
            "-lmaxminddb"
        ))
        compileCommand.add("-Wl,--no-whole-archive")
        compileCommand.addAll(listOf(
            "-lws2_32",
            "-lntdll",
            "-lpsapi",
            "-lm"
        ))
    } else {
        compileCommand.addAll(listOf(
            "-ldap_json-c",
            "-ldap_chain_wallet",
            "-ldap_chain_mempool",
            "-ldap_chain",
            "-ldap_chain_common",
            "-ldap_chain_net",
            "-ldap_crypto_kyber512",
            "-ldap_crypto",
            "-ldap_core",
            "-ldap_global_db",
            "-ldap_io",
            "-ldap_app_cli",
            "-ldap_client",
            "-ldap_link_manager",
            "-ldap_cli_server",
            "-ldap_enc_server",
            "-ldap_http_server",
            "-ldap_json_rpc",
            "-ldap_json_rpc_core",
            "-ldap_notify_srv",
            "-ldap_stream_ch",
            "-ldap_session",
            "-ldap_stream",
            "-ldap_plugin",
            "-ldap_stream_ch_chain_net_srv",
            "-ldap_stream_ch_chain_net",
            "-ldap_chain_cs_dag_poa",
            "-ldap_chain_cs_none",
            "-ldap_chain_crypto",
            "-ldap_chain_net_srv",
            "-ldap_chain_net_srv_bridge",
            "-ldap_chain_net_srv_stake",
            "-ldap_chain_net_srv_voting",
            "-ldap_chain_net_srv_xchange",
            "-ldap_chain_cs_dag",
            "-ldap_chain_cs_blocks",
            "-ldap_chain_cs_esbocs",
            "-lmaxminddb"
        ))
    }

    compileCommand.addAll(listOf(
        "-DSPHINCSPLUS_FLEX=1",
        "-fPIC",
        "-I${sdkInstallDir}/include",
        "-I${sdkInstallDir}/include/dap/core",
        "-I${sdkInstallDir}/include/dap/crypto",
        "-I${sdkInstallDir}/include/dap/crypto/XKCP",
        "-I${sdkInstallDir}/include/dap/global_db",
        "-I${sdkInstallDir}/include/dap/io",
        "-I${sdkInstallDir}/include/dap/net",
        "-I${sdkInstallDir}/include/dap/net/client",
        "-I${sdkInstallDir}/include/dap/net/stream/stream",
        "-I${sdkInstallDir}/include/dap/net/stream/session",
        "-I${sdkInstallDir}/include/dap/net/stream/ch",
        "-I${sdkInstallDir}/include/dap/net/link_manager",
        "-I${sdkInstallDir}/include/dap/net/server/http_server",
        "-I${sdkInstallDir}/include/dap/net/server/enc_server",
        "-I${sdkInstallDir}/include/dap/plugin",
        "-I${sdkInstallDir}/include/modules/wallet",
        "-I${sdkInstallDir}/include/modules/common",
        "-I${sdkInstallDir}/include/modules/chain",
        "-I${sdkInstallDir}/include/modules/net",
        "-I${sdkInstallDir}/include/modules/type/blocks",
        "-I${sdkInstallDir}/include/json-c",
        "-L${sdkInstallDir}/lib",
        "-L${sdkInstallDir}/lib/modules/wallet",
        "-L${sdkInstallDir}/lib/modules/common",
        "-L${sdkInstallDir}/lib/modules/chain",
        "-L${sdkInstallDir}/lib/modules/net",
        "-L${sdkInstallDir}/lib/modules/consensus/esbocs",
        "-L${sdkInstallDir}/lib/modules/type/blocks",
        "-L${sdkInstallDir}/lib/dap/crypto",
        "-L${sdkInstallDir}/lib/dap/core",
        "-L${sdkInstallDir}/lib/dap/global_db",
        "-L${sdkInstallDir}/lib/dap/io",
        "-L${sdkInstallDir}/lib/dap/net/app-cli",
        "-L${sdkInstallDir}/lib/dap/net/client",
        "-L${sdkInstallDir}/lib/dap/net/link_manager",
        "-L${sdkInstallDir}/lib/dap/net/server/cli_server",
        "-L${sdkInstallDir}/lib/dap/net/server/enc_server",
        "-L${sdkInstallDir}/lib/dap/net/server/http_server",
        "-L${sdkInstallDir}/lib/dap/net/server/json_rpc",
        "-L${sdkInstallDir}/lib/dap/net/server/json_rpc/rpc_core",
        "-L${sdkInstallDir}/lib/dap/net/server/notify_server",
        "-L${sdkInstallDir}/lib/dap/net/stream/ch",
        "-L${sdkInstallDir}/lib/dap/net/stream/session",
        "-L${sdkInstallDir}/lib/dap/net/stream/stream",
        "-L${sdkInstallDir}/lib/dap/plugin",
        "-L${sdkInstallDir}/lib/modules/channel/chain-net-srv",
        "-L${sdkInstallDir}/lib/modules/channel/chain-net",
        "-L${sdkInstallDir}/lib/modules/consensus/dag-poa",
        "-L${sdkInstallDir}/lib/modules/consensus/none",
        "-L${sdkInstallDir}/lib/modules/mempool",
        "-L${sdkInstallDir}/lib/modules/mining",
        "-L${sdkInstallDir}/lib/modules/net/srv",
        "-L${sdkInstallDir}/lib/modules/service/bridge",
        "-L${sdkInstallDir}/lib/modules/service/stake",
        "-L${sdkInstallDir}/lib/modules/service/voting",
        "-L${sdkInstallDir}/lib/modules/service/vpn",
        "-L${sdkInstallDir}/lib/modules/service/xchange",
        "-L${sdkInstallDir}/lib/modules/type/dag",
        "-L${sdkInstallDir}/lib/dap/json-c/"
    ))

    if (targetPlatform == "windows") {
        compileCommand.add("-I${sdkInstallDir}/include/dap/core/win32")
    }

    compileCommand.addAll(listOf(
        "-o", outputLibName,
        "dap_wallet_jni.c",
        "dap_chain_addr_jni.c",
        "dap_enc_key_jni.c",
        "dap_chain_datum_tx_jni.c",
        "dap_signer_jni.c",
        "utils.c"
    ))

    commandLine(compileCommand)
    dependsOn("installSdk")
}

// Task: copy native libraries into Java resources
tasks.register<Copy>("copyNativeLibs") {
    group = "build"
    description = "Copy native libraries into Java resources for $targetPlatform/$targetArch"
    destinationDir = file("$buildDir/resources/main/native/$targetPlatform/$targetArch")
    duplicatesStrategy = DuplicatesStrategy.INCLUDE

    from(file("$projectDir/src/main/c/wallet")) {
        include("libdap_wallet.*")
        rename {
            when (targetPlatform) {
                "darwin" -> "libdap_wallet.$targetPlatform.$targetArch.dylib"
                "linux" -> "libdap_wallet.$targetPlatform.$targetArch.so"
                "windows" -> "libdap_wallet.$targetPlatform.$targetArch.dll"
                "android" -> "libdap_wallet.so"
                else -> it
            }
        }
    }
    dependsOn("cleanWalletDir", "compileJNI")
}

tasks.register("buildNative") {
    group = "build"
    description = "Configure, build, and install native SDK for $targetPlatform/$targetArch"
    dependsOn("cleanSdkInstall", "cmakeSdk", "makeSdk", "installSdk", "compileJNI", "copyNativeLibs")
}

// processResources dependencies are defined at the end of the file


// Set UTF-8 encoding for Java compilation (for Windows, becuase  NativeLibraryLoader.java russian comments)
tasks.named<JavaCompile>("compileJava") {
    options.encoding = "UTF-8"
}

// Task: generate version.properties file for runtime version access
tasks.register("generateVersionProperties") {
    group = "build"
    description = "Generate version.properties file with project version"
    
    val versionPropsFile = file("$buildDir/resources/main/version.properties")
    
    doLast {
        versionPropsFile.parentFile.mkdirs()
        versionPropsFile.writeText("""
            # Generated version properties file
            version=${project.version}
            group=${project.group}
            name=${project.name}
            buildTime=${System.currentTimeMillis()}
        """.trimIndent())
    }
    
    outputs.file(versionPropsFile)
}

// Make sure version.properties is generated before processing resources
tasks.named<ProcessResources>("processResources") {
    dependsOn("copyNativeLibs", "generateVersionProperties")
}
