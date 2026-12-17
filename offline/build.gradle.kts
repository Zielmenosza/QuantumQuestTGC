plugins {
    id("com.android.application") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "2.0.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.0"
}

val copyDuel by tasks.registering(Sync::class) {
    from("../app/src/main/res") {
        include("drawable-nodpi/quest_atlas.webp")
        into("res")
    }
    from("../app/src/main/java") {
        include("com/example/quantumquest/duel/**")
        into("java")
    }
    into(layout.buildDirectory.dir("generated/quest"))
}
android {
    namespace = "com.example.quantumquest"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.example.quantumquest.offline"
        minSdk = 23
        targetSdk = 34
        versionCode = 5
        versionName = "0.5"
    }
    sourceSets["main"].java.srcDir(layout.buildDirectory.dir("generated/quest/java"))
    sourceSets["main"].res.srcDir(layout.buildDirectory.dir("generated/quest/res"))
    sourceSets["test"].java.srcDir("../app/src/test/java/com/example/quantumquest/duel")
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
tasks.named("preBuild") { dependsOn(copyDuel) }
dependencies {
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.compose.foundation:foundation:1.6.8")
    implementation("androidx.compose.material3:material3:1.2.1")
    testImplementation("junit:junit:4.13.2")
}
