plugins {
    `java-library`
}

group = "org.demlabs"
version = "1.0-0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.9.2")
}

tasks.test {
    useJUnitPlatform()
}

// Platform-specific configuration
val os = System.getProperty("os.name").lowercase()
val arch = System.getProperty("os.arch").lowercase()
val platform = when {
    os.contains("mac") -> "darwin"
    os.contains("linux") -> "linux"
    os.contains("windows") -> "windows"
    else -> throw GradleException("Unsupported operating system: $os")
}

// Define OS-specific flags
val dapOsFlags = mutableListOf<String>().apply {
    when (platform) {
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
        }
    }
}



// Configure native library build
tasks.register<Exec>("cmakeConfigure") {
    workingDir("${project.projectDir}/cellframe-sdk")
    commandLine(
        "cmake",
        "-B", "build",
        "-S", ".",
        "-DCMAKE_BUILD_TYPE=Release",
        "-DINSTALL_SDK=ON",
        "-DCELLFRAME_NO_OPTIMIZATION=1",
        "-DCMAKE_INSTALL_PREFIX=${project.projectDir}/cellframe-sdk/install"
    )
}

tasks.register<Exec>("cmakeBuild") {
    workingDir("${project.projectDir}/cellframe-sdk")
    commandLine("cmake", "--build", "build")
    dependsOn("cmakeConfigure")
}

tasks.register<Exec>("cmakeInstall") {
    workingDir("${project.projectDir}/cellframe-sdk")
    commandLine("cmake", "--install", "build")
    dependsOn("cmakeBuild")
}

// Configure JNI build
tasks.register<Exec>("compileJNI") {
    val javaHome = System.getProperty("java.home")
    val includePath = "${javaHome}/include"
    val includePlatformPath = "${javaHome}/include/${platform}"
    val sdkInstallDir = "${project.projectDir}/cellframe-sdk/install"
    
    workingDir("${project.projectDir}/src/main/c/wallet")
    
    val compileCommand = mutableListOf(
        "gcc",
        "-shared",
        "-std=c11"
    )
    
    // Add OS-specific flags
    compileCommand.addAll(dapOsFlags)
    
    // Add platform-specific compiler flags
    when (platform) {
        "linux" -> {
            compileCommand.add("-pthread")
            compileCommand.add("-D_GNU_SOURCE") // For valloc support
        }
        else -> {
            // No additional flags needed for other platforms
        }
    }
    
    // Add the rest of the flags
    compileCommand.addAll(
        listOf(
        "-DSPHINCSPLUS_FLEX=1",
        "-fPIC",
        "-I${includePath}",
        "-I${includePlatformPath}",
        "-I${System.getenv("JAVA_HOME")}/include",
        "-I${System.getenv("JAVA_HOME")}/include/${platform}",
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
        "-L${sdkInstallDir}/lib/modules/service/emit-delegate",
        "-L${sdkInstallDir}/lib/modules/service/stake",
        "-L${sdkInstallDir}/lib/modules/service/voting",
        "-L${sdkInstallDir}/lib/modules/service/vpn",
        "-L${sdkInstallDir}/lib/modules/service/xchange",
        "-L${sdkInstallDir}/lib/modules/type/dag",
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
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/emit-delegate",
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/stake",
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/voting",
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/vpn",
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/service/xchange",
        "-Wl,-rpath,${sdkInstallDir}/lib/modules/type/dag",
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
        "-ldap_chain_net_srv_emit_delegate",
        "-ldap_chain_net_srv_stake",
        "-ldap_chain_net_srv_voting",
        "-ldap_chain_net_srv_vpn",
        "-ldap_chain_net_srv_xchange",
        "-ldap_chain_cs_blocks",
        "-ldap_chain_cs_dag",
        "-ldap_chain_wallet",
        "-o", "libdap_wallet.so",
        "dap_wallet_jni.c",
        "dap_chain_addr_jni.c",
        "dap_enc_key_jni.c",
        "dap_chain_datum_tx_jni.c",
        "dap_signer_jni.c",
        "utils.c"
        )
    )
    
    commandLine(compileCommand)
    dependsOn("cmakeInstall")
}

// Task to copy native libraries to a platform-specific directory
tasks.register<Copy>("copyNativeLibs") {
    dependsOn("cmakeBuild", "compileJNI")
    
    // Create the directory structure that matches what the JVM will expect
    destinationDir = layout.buildDirectory.dir("resources/main/native/${platform}/${arch}").get().asFile
    
    from("${project.projectDir}/src/main/c/wallet") {
        include("libdap_wallet.so")
        when (platform) {
            "darwin" -> rename { "libdap_wallet.${platform}.${arch}.dylib" }
            "linux" -> rename { "libdap_wallet.${platform}.${arch}.so" }
            "windows" -> rename { "libdap_wallet.${platform}.${arch}.dll" }
            else -> rename { "libdap_wallet.${platform}.${arch}.so" } // Default to .so
        }
    }
}

tasks.named<Jar>("jar") {
    manifest {
        attributes(
            "Main-Class" to "net.cellframe.sdk.SignTool"
        )
    }

    from(sourceSets.main.get().output)
    
    // No need to copy from build/native as the copyNativeLibs task now puts files directly 
    // into build/resources/main which will be included in the JAR automatically
    
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    
    dependsOn("copyNativeLibs")
}