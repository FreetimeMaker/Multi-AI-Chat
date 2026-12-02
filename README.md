# Multi AI Chat

Multi AI Chat is a JetBrains IDE plugin for chatting with OpenAI, Google Gemini, and Anthropic Claude from one tool window. You can switch providers and models without leaving the editor, or ask for an explanation of selected code.

## Installation

The plugin targets the IntelliJ Platform 2026.1 (build 261 or later).

### Install manually

1. Download the `multi-ai-chat-plugin` artifact from a successful [Build plugin run](https://github.com/FreetimeMaker/Multi-AI-Chat/actions) and extract the outer artifact archive. Find the installable plugin ZIP in the extracted `distributions/` directory and keep it intact. Alternatively, [build the plugin ZIP locally](#build-locally).
2. In the IDE, go to **Settings → Plugins**, open the gear menu, and choose **Install Plugin from Disk…**. Select the plugin ZIP and restart the IDE if prompted.

### Install from JetBrains Marketplace

<iframe width="384px" height="319px" src="https://plugins.jetbrains.com/embeddable/card/31689"></iframe>

## Setup and usage

1. Search the IDE settings for **Multi AI Chat** and enter an API key for the provider you want to use: [OpenAI](https://platform.openai.com/api-keys), [Google AI Studio](https://aistudio.google.com/apikey), or [Anthropic Console](https://console.anthropic.com/settings/keys).
2. Open **View → Tool Windows → Multi AI Chat**, select a provider and model, and send a message. Replies stream into the chat window.
3. Click **Refresh Models** to add models returned by the selected provider’s API to the dropdown. Availability depends on your API access, and not every listed model is guaranteed to support the plugin’s chat endpoint.

To explain code, select it in the editor and choose **Multi AI → Explain Code** from the context menu.

**API access:** The plugin does not support signing in with a consumer ChatGPT, Gemini, or Claude subscription. Requests use the configured API key and are subject to the provider’s API pricing and limits.

**Privacy:** Prompts and code selected for explanation are sent to the configured provider. API keys are stored in the IDE’s local plugin settings XML, not in its password vault. Don’t share that file or submit sensitive code unless your provider and organization policies allow it.

## Build locally

Use JDK 21 and the included Gradle Wrapper. The first build needs internet access to download Gradle and the IntelliJ Platform dependencies.

```bash
bash build_plugin.sh
```

On Windows without Bash, run `gradlew.bat clean buildPlugin`. The installable ZIP is written to `build/distributions/`.

To launch a sandbox IDE with the plugin installed, run `./gradlew runIde` (`gradlew.bat runIde` on Windows).

## Continuous integration

The [Build plugin workflow](.github/workflows/build-plugin.yml) runs on pushes to `master` and on `v*` tag pushes, or manually on `master`. It builds with `build_plugin.sh` and uploads the contents of `build/` as the `multi-ai-chat-plugin` artifact. Use the plugin ZIP in `distributions/` for installation or verification, not the main JAR alone.

The [Test plugin workflow](.github/workflows/test-plugin.yml) builds and runs Gradle tests on pull requests and pushes to branches other than `master`. It can also be started manually on a non-`master` branch. It uploads `build/` as `multi-ai-chat-plugin-test` and never creates tags.

After a successful build and upload on the default branch, the workflow creates a `v<version>` Git tag if that tag does not already exist. The version comes from [`build.gradle.kts`](build.gradle.kts). Existing tags are never moved. The workflow uploads a build artifact; it does not publish a GitHub release or a JetBrains Marketplace listing.

## License

Multi AI Chat is licensed under the [Apache License 2.0](LICENSE).
