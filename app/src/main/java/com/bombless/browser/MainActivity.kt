package com.bombless.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { BrowserScreen() } }
    }
}

@Composable
fun BrowserScreen() {
    var server by remember { mutableStateOf("https://your-b-server") }
    var token by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://example.com") }
    var status by remember { mutableStateOf("Connect to B Server") }
    var frame by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val client = remember { OkHttpClient() }

    suspend fun call(path: String, method: String = "GET", body: String? = null): ByteArray? = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(server.trimEnd('/') + path).header("Authorization", "Bearer $token")
        if (body != null) builder.method(method, body.toRequestBody("application/json".toMediaType()))
        val response = client.newCall(builder.build()).execute()
        if (!response.isSuccessful) error("Server returned ${response.code}")
        response.body?.bytes()
    }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(server, { server = it }, label = { Text("Server URL") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(token, { token = it }, label = { Text("Access token") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(url, { url = it }, label = { Text("Address") }, modifier = Modifier.weight(1f))
            Button(onClick = {
                status = "Loading…"
                kotlinx.coroutines.GlobalScope.launch(Dispatchers.Main) {
                    try {
                        val payload = JSONObject().put("url", url).toString()
                        call("/v1/profiles/default/navigate", "POST", payload)
                        val bytes = call("/v1/profiles/default/screenshot")
                        frame = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                        status = "Connected"
                    } catch (e: Exception) { status = e.message ?: "Request failed" }
                }
            }) { Text("Go") }
        }
        Text(status)
        frame?.let { Image(it.asImageBitmap(), contentDescription = "Remote browser", modifier = Modifier.fillMaxWidth().weight(1f)) }
    }
}
