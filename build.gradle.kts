plugins {
    `java-library`
}

import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Delete
group = "net.cellframe"
version = "1.4-0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.9.2")
}

tasks.test {
    useJUnitPlatform()
}

val forcedPlatform: String? = project.findProperty("platform") as String?
val targetPlatform = forcedPlatform?.lowercase() ?: when {
    System.getProperty("os.name").lowercase().contains("windows") -> "windows"
    System.getProperty("os.name").lowercase().contains("mac") -> "darwin"
    else -> "linux"
}
val forcedArch: String? = project.findProperty("arch") as String?
val targetArch = forcedArch ?: when {
    forcedPlatform == "windows" -> "amd64"
    System.getProperty("os.arch").contains("64") -> "amd64"
    else -> "386"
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
        // Windows: with MXE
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
    } else {
        // Linux/Darwin: native compilation
        compileCommand.add("gcc")
        val hostJniInclude = "$javaHome/include"
        val hostJniPlatformInclude = "$javaHome/include/$targetPlatform"
        compileCommand.addAll(listOf(
            "-I$hostJniInclude",
            "-I$hostJniPlatformInclude",
            "-shared",
            "-std=c11"
        ))
        // Add architecture flag for Darwin arm64
        if (targetPlatform == "darwin" && targetArch == "arm64") {
            compileCommand.add("-arch")
            compileCommand.add("arm64")
             // Conditional linking for Darwin arm64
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
        } else { // Linux and other Darwin architectures
             compileCommand.addAll(listOf(
                "-ldap_json-c",
                "-ldap-XKCP-plainc-native",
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

    // Add platform-specific includes
    if (targetPlatform == "windows") {
        compileCommand.add("-I${sdkInstallDir}/include/dap/core/win32")
    }

    // Add rpath flags for Linux
    if (targetPlatform == "linux") {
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
            "-ldap-XKCP-plainc-native",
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
            "-ldap-XKCP-plainc-native",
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
            "-ldap-XKCP-plainc-native",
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

tasks.named<ProcessResources>("processResources") {
    dependsOn("copyNativeLibs")
}
