pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        maven {
            url = uri("https://jitpack.io")
            content { includeGroup("com.github.itoseo.coui-kit") }
        }
    }
}

rootProject.name = "konamiku"
include(":app")

val localPropsFile = File(rootDir, "local.properties")
val localCouikitPath = if (localPropsFile.isFile) {
    java.util.Properties().apply {
        localPropsFile.inputStream().use { load(it) }
    }.getProperty("konamiku.couikit.mode")?.trim().orEmpty()
} else ""

if (localCouikitPath.isNotEmpty()) {
    val normalized = localCouikitPath
        .trim()
        .removeSurrounding("\"")
        .removeSurrounding("'")
        .let { p ->
            when {
                p == "~" -> System.getProperty("user.home")
                p.startsWith("~/") || p.startsWith("~\\") ->
                    System.getProperty("user.home") + "/" + p.substring(2)
                else -> p
            }
        }
        .replace('\\', '/')
    val rawFile = java.io.File(normalized)
    val couiDir = (if (rawFile.isAbsolute) rawFile else java.io.File(rootDir, normalized)).canonicalFile
    val hasSettings = java.io.File(couiDir, "settings.gradle.kts").isFile ||
        java.io.File(couiDir, "settings.gradle").isFile
    if (couiDir.isDirectory && hasSettings && java.io.File(couiDir, "coui").isDirectory) {
        println("[Konamiku] Using local COUI-Kit: ${couiDir.absolutePath}")
        includeBuild(couiDir) {
            dependencySubstitution {
                substitute(module("com.github.itoseo.coui-kit:coui"))
                    .using(project(":coui"))
                substitute(module("com.github.itoseo.coui-kit:coui-material3"))
                    .using(project(":coui-material3"))
                substitute(module("com.github.itoseo.coui-kit:coui-icons"))
                    .using(project(":coui-icons"))
            }
        }
    } else {
        println("[Konamiku] konamiku.couikit.mode='$localCouikitPath' is invalid; falling back to remote COUI-Kit.")
    }
}
