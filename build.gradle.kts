plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.4.21"
    id("org.jetbrains.intellij.platform") version "2.20.1"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21"
}

group = "com.freetime"
version = "1.2.1"

val pluginVersion = version.toString()
tasks.register("printPluginVersion") {
    doLast { println(pluginVersion) }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    intellijPlatform {
        intellijIdea("2026.1")
    }

    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("com.squareup.okio:okio:3.18.2")
    implementation("com.google.code.gson:gson:2.15.0")
    implementation("org.json:json:20231013")
}

configurations.all {
    exclude(group = "org.ow2.asm")
    exclude(group = "org.objectweb.asm")
}

intellijPlatform {
    pluginConfiguration {
        id = "com.freetime.maic"
        name = "Multi AI Chat"

        version = project.version.toString()

        changeNotes = """
            <h3>$pluginVersion</h3>
            <ul>
                <li>Added a Refresh Models button to fetch available models from OpenAI, Gemini, and Anthropic.</li>
                <li>Expanded the built-in model lists and preserved saved model selections.</li>
                <li>Gemini API keys are now sent in a request header instead of the URL, and Gemini requests no longer follow redirects.</li>
                <li>Updated bundled dependencies: Kotlin standard library to 2.4.21, OkHttp to 5.5.1, and Gson to 2.15.0.</li>
            </ul>
        """.trimIndent()

        vendor {
            name = "Freetime Maker"
        }

        description = """
            Comprehensive Multi AI assistant for JetBrains IDEs.
            This tool integrates major AI providers including OpenAI,
            Anthropic, and Google Gemini into your coding workflow.
        """.trimIndent()
    }
}
