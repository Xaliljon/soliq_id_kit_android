pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // SoliqID va YuzID shu repodagi `maven/` papkadan olinadi.
        maven { url = uri("https://raw.githubusercontent.com/Xaliljon/soliq_id_kit_android/main/maven") }
    }
}

rootProject.name = "SoliqIDExample"
include(":app")
