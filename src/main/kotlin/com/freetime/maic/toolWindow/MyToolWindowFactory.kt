package com.freetime.maic.toolWindow

import com.freetime.maic.api.AiClientFactory
import com.freetime.maic.api.ModelCatalog
import com.freetime.maic.services.ChatService
import com.freetime.maic.settings.AppSettingsState
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.content.ContentFactory
import com.intellij.openapi.ui.ComboBox
import com.intellij.openapi.ui.Messages
import kotlinx.coroutines.*
import java.awt.BorderLayout
import javax.swing.DefaultComboBoxModel
import javax.swing.JButton
import javax.swing.JPanel
import javax.swing.JTextField

class MyToolWindowFactory : ToolWindowFactory {
    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val myToolWindow = MyToolWindowContent(project)
        val content = ContentFactory.getInstance().createContent(myToolWindow.contentPanel, "", false)
        toolWindow.contentManager.addContent(content)
    }

    private class MyToolWindowContent(val project: Project) {
        val contentPanel = JPanel(BorderLayout())
        private val chatArea = JBTextArea()
        private val inputField = JTextField()
        private val sendButton = JButton("Send")
        private val providerBox = ComboBox(arrayOf("OpenAI", "Gemini", "Anthropic"))
        private val modelBox = ComboBox<String>()
        private val refreshModelsButton = JButton("Refresh Models")
        private val fetchedModels = mutableMapOf<String, List<String>>()
        private val clearButton = JButton("Clear")
        private val chatService = project.service<ChatService>()
        private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

        private val providerModels = mapOf(
            "OpenAI" to arrayOf(
                "gpt-5", "gpt-5-mini", "gpt-5-nano", "gpt-4.1", "gpt-4.1-mini", "gpt-4.1-nano",
                "gpt-4o", "gpt-4o-mini", "gpt-4-turbo", "gpt-3.5-turbo"
            ),
            "Gemini" to arrayOf("gemini-3.6-flash", "gemini-3.6-pro", "gemini-3.1-flash-lite"),
            "Anthropic" to arrayOf(
                "claude-opus-4-6", "claude-sonnet-4-6", "claude-haiku-4-5",
                "claude-3-5-sonnet-20240620", "claude-3-opus-20240229", "claude-3-haiku-20240307"
            )
        )

        init {
            val topPanel = JPanel(BorderLayout())
            val comboPanel = JPanel(BorderLayout())

            providerBox.selectedItem = AppSettingsState.instance.selectedProvider
            updateModelBox(AppSettingsState.instance.selectedProvider)

            providerBox.addActionListener {
                val provider = providerBox.selectedItem as String
                AppSettingsState.instance.selectedProvider = provider
                updateModelBox(provider)
            }

            modelBox.addActionListener {
                val model = modelBox.selectedItem as? String ?: return@addActionListener
                val settings = AppSettingsState.instance
                when (settings.selectedProvider) {
                    "OpenAI" -> settings.openAiModel = model
                    "Gemini" -> settings.geminiModel = model
                    "Anthropic" -> settings.anthropicModel = model
                }
            }

            comboPanel.add(providerBox, BorderLayout.WEST)
            comboPanel.add(modelBox, BorderLayout.CENTER)

            topPanel.add(comboPanel, BorderLayout.CENTER)
            val actions = JPanel(BorderLayout())
            actions.add(refreshModelsButton, BorderLayout.WEST)
            actions.add(clearButton, BorderLayout.EAST)
            topPanel.add(actions, BorderLayout.EAST)
            refreshModelsButton.addActionListener { refreshModels() }

            chatArea.isEditable = false
            chatArea.lineWrap = true
            chatArea.wrapStyleWord = true

            val inputPanel = JPanel(BorderLayout())
            inputPanel.add(inputField, BorderLayout.CENTER)
            inputPanel.add(sendButton, BorderLayout.EAST)

            contentPanel.add(topPanel, BorderLayout.NORTH)
            contentPanel.add(JBScrollPane(chatArea), BorderLayout.CENTER)
            contentPanel.add(inputPanel, BorderLayout.SOUTH)

            sendButton.addActionListener { handleUserInput() }
            inputField.addActionListener { handleUserInput() }
            clearButton.addActionListener { chatArea.text = "" }

            scope.launch {
                chatService.messages.collect { delta ->
                    if (delta.isNewMessage) {
                        chatArea.append("\n${delta.sender}: ${delta.text}")
                    } else {
                        chatArea.append(delta.text)
                    }
                    chatArea.caretPosition = chatArea.document.length
                }
            }
        }

        private fun refreshModels() {
            val provider = providerBox.selectedItem as? String ?: return
            val settings = AppSettingsState.instance
            val key = when (provider) {
                "OpenAI" -> settings.openAiKey
                "Gemini" -> settings.geminiKey
                "Anthropic" -> settings.anthropicKey
                else -> return
            }
            refreshModelsButton.isEnabled = false
            scope.launch {
                try {
                    val models = withContext(Dispatchers.IO) { ModelCatalog.list(provider, key) }
                    fetchedModels[provider] = models
                    if (providerBox.selectedItem == provider) updateModelBox(provider)
                    if (models.isEmpty()) Messages.showInfoMessage(project, "No chat models found for $provider.", "Refresh Models")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IllegalArgumentException) {
                    val message = if (key.isBlank()) "Configure the $provider API key first." else "Could not load $provider models."
                    Messages.showErrorDialog(project, message, "Refresh Models")
                } catch (e: Exception) {
                    Messages.showErrorDialog(project, "Could not load $provider models. Check your API key and connection.", "Refresh Models")
                } finally {
                    refreshModelsButton.isEnabled = true
                }
            }
        }

        private fun updateModelBox(provider: String) {

            val settings = AppSettingsState.instance
            val selectedModel = when (provider) {
                "OpenAI" -> settings.openAiModel
                "Gemini" -> settings.geminiModel
                "Anthropic" -> settings.anthropicModel
                else -> ""
            }
            val models = (fetchedModels[provider].orEmpty() + providerModels[provider].orEmpty()).distinct().toTypedArray()
            modelBox.model = DefaultComboBoxModel(models).apply {
                if (selectedModel.isNotBlank() && selectedModel !in models) addElement(selectedModel)
                if (selectedModel.isNotBlank()) selectedItem = selectedModel
            }
        }

        private fun handleUserInput() {
            val text = inputField.text
            if (text.isNotBlank()) {
                inputField.text = ""
                scope.launch {
                    chatService.emitDelta("You", text, true)
                    chatService.emitDelta("AI", "", true)

                    withContext(Dispatchers.IO) {
                        AiClientFactory.getClient().generateResponseStream(text).collect { chunk ->
                            chatService.emitDelta("AI", chunk, false)
                        }
                    }
                }
            }
        }
    }
}
