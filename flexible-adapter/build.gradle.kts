plugins {
    id("mihon.library")
    kotlin("android")
}

// Source of com.github.arkon.FlexibleAdapter:flexible-adapter:c8013533 (Apache License 2.0, see LICENSE),
// included here because JitPack no longer serves that artifact.
android {
    namespace = "eu.davidea.flexibleadapter"
}

dependencies {
    implementation(androidx.recyclerview)
}
