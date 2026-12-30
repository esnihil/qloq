plugins {
    id("qloq.android.library")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.esnihil.qloq.workspace"

    defaultConfig {
        externalNativeBuild {
            cmake {
                cppFlags += ""
            }
        }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.xz)
    implementation(libs.jsch)
    // Android does not support multi-release JARs; use BouncyCastle for JSch Ed25519 / Curve25519 algorithms
    implementation(libs.bouncycastle.bcprov)
    testImplementation(libs.junit)
    // Embedded SSH/SFTP server used in unit tests to verify SshWorkspaceBackend
    testImplementation(libs.apache.sshd.core)
    testImplementation(libs.apache.sshd.sftp)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
