package com.example.aiintegration

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiintegration.ui.theme.AIIntegrationTheme
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val API_KEY = "YOUR_API_KEY" // DO NOT COMMIT REAL KEYS

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AIIntegrationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ChatScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

data class ChatMessage(val text: String, val isUser: Boolean, val image: Bitmap? = null)

class ChatViewModel : ViewModel() {
    private val generativeModel = GenerativeModel(
        modelName = "gemini-3.5-flash-lite", // Fast model with multimodality capabilities
        apiKey = API_KEY
    )
    
    // Feature 2: Start a chat session to maintain conversation history
    private val chat = generativeModel.startChat()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun sendMessage(userText: String, image: Bitmap?) {
        if (userText.isBlank() && image == null) return

        _messages.value = _messages.value + ChatMessage(userText, isUser = true, image = image)
        _isLoading.value = true

        viewModelScope.launch {
            try {
                // Add an initial empty message for the bot
                _messages.value = _messages.value + ChatMessage("", isUser = false)

                // Feature 3: Add Multimodal Input using the `content {}` builder
                val inputContent = content {
                    if (image != null) {
                        image(image) 
                    }
                    if (userText.isNotBlank()) {
                        text(userText)
                    }
                }

                // Feature 1 & 2: Stream response and maintain chat history
                chat.sendMessageStream(inputContent).collect { chunk ->
                    if (_isLoading.value) {
                        _isLoading.value = false
                    }

                    val currentMessages = _messages.value.toMutableList()
                    val lastMessage = currentMessages.last()
                    currentMessages[currentMessages.size - 1] = lastMessage.copy(
                        text = lastMessage.text + (chunk.text ?: "")
                    )
                    _messages.value = currentMessages
                }
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage("Error: ${e.localizedMessage}", isUser = false)
            } finally {
                _isLoading.value = false
            }
        }
    }
}

@Composable
fun ChatScreen(modifier: Modifier = Modifier, viewModel: ChatViewModel = viewModel()) {
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var selectedImageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val context = LocalContext.current

    // ActivityResultLauncher to pick an image from the gallery
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            if (Build.VERSION.SDK_INT < 28) {
                @Suppress("DEPRECATION")
                selectedImageBitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            } else {
                val source = ImageDecoder.createSource(context.contentResolver, it)
                selectedImageBitmap = ImageDecoder.decodeBitmap(source)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            reverseLayout = false
        ) {
            items(messages) { message ->
                MessageBubble(message)
            }
            if (isLoading) {
                item {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(16.dp)
                            .wrapContentWidth(Alignment.CenterHorizontally)
                    )
                }
            }
        }

        // Preview the selected image above the input box
        selectedImageBitmap?.let { bitmap ->
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Selected image preview",
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(100.dp)
                    .wrapContentWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Button to launch image picker
            Button(
                onClick = { imagePickerLauncher.launch("image/*") },
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Text("+ IMG")
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Gemini...") },
                maxLines = 3
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    viewModel.sendMessage(inputText.text, selectedImageBitmap)
                    inputText = TextFieldValue("")
                    selectedImageBitmap = null // Clear the image after sending
                },
                enabled = (inputText.text.isNotBlank() || selectedImageBitmap != null) && !isLoading
            ) {
                Text("Send")
            }
        }
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val backgroundColor = if (message.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .background(
                    color = backgroundColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(12.dp)
        ) {
            Column {
                // Display the image in the chat bubble if it exists
                message.image?.let { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Attached image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .padding(bottom = if (message.text.isNotBlank()) 8.dp else 0.dp)
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(text = message.text)
                }
            }
        }
    }
}
