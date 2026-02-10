package com.example.encryptedchat

import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    // Minimal pre-shared key (for prototype) - in real apps use Android Keystore
    private val keyBytes = "0123456789abcdef0123456789abcdef".toByteArray() // 32 bytes
    private val secretKey: SecretKey = SecretKeySpec(keyBytes, "AES")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("chat_prefs", MODE_PRIVATE)

        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                var input by remember { mutableStateOf("") }
                var messages by remember { mutableStateOf(loadMessages(prefs)) }

                fun save() {
                    saveMessages(prefs, messages)
                }

                Column(Modifier.fillMaxSize().padding(12.dp)) {
                    Text("Encrypted Android Chat (Minimal)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { m ->
                            Surface(tonalElevation = 1.dp, shape = MaterialTheme.shapes.medium) {
                                Text(m, Modifier.padding(10.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Type message...") }
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            val text = input.trim()
                            if (text.isEmpty()) {
                                Toast.makeText(this@MainActivity, "Message is empty", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            try {
                                // SEND: encrypt -> store -> decrypt for display
                                val enc = encrypt(text)
                                val dec = decrypt(enc)
                                messages = messages + "Me: $dec"
                                save()
                                input = ""

                                // RECEIVE (simulated)
                                scope.launch {
                                    delay(800)
                                    val replyEnc = encrypt("OK ✅ (simulated reply)")
                                    val replyDec = decrypt(replyEnc)
                                    messages = messages + "Other: $replyDec"
                                    save()
                                }

                            } catch (e: Exception) {
                                Toast.makeText(this@MainActivity, "Encrypt/Decrypt error", Toast.LENGTH_SHORT).show()
                            }

                        }) { Text("Send") }
                    }
                }
            }
        }
    }

    // --- encryption result: base64(IV) + ":" + base64(ciphertext)
    private fun encrypt(plain: String): String {
        val iv = ByteArray(16)
        Random.nextBytes(iv) // simple random IV for prototype
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(iv))
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))

        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    private fun decrypt(enc: String): String {
        val parts = enc.split(":")
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ct = Base64.decode(parts[1], Base64.NO_WRAP)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))
        val pt = cipher.doFinal(ct)
        return pt.toString(Charsets.UTF_8)
    }

    private fun loadMessages(prefs: android.content.SharedPreferences): List<String> {
        val raw = prefs.getString("messages", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) list.add(arr.getString(i))
        return list
    }

    private fun saveMessages(prefs: android.content.SharedPreferences, msgs: List<String>) {
        val arr = JSONArray()
        msgs.forEach { arr.put(it) }
        prefs.edit().putString("messages", arr.toString()).apply()
    }
}
