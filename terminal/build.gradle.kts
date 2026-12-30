plugins {
    id("qloq.android.library")
}

android {
    namespace = "io.github.esnihil.qloq.terminal"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    testOptions {
        // Upstream unit tests touch Android classes like android.util.Base64; keep returning default values
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    testImplementation(libs.junit)
}
