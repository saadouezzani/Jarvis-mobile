plugins {
    id("com.android.application")
}

android {
    namespace = "com.saadouezzani.jarvismobile"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.saadouezzani.jarvismobile"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/web-assets"))
}

val copyWebAssets by tasks.registering(Copy::class) {
    from(rootProject.projectDir.parentFile) {
        include("index.html", "app.js", "style.css")
        include("icons/**")
    }
    into(layout.buildDirectory.dir("generated/web-assets/www"))
}

tasks.named("preBuild").configure {
    dependsOn(copyWebAssets)
}
