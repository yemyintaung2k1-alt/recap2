package com.example.api

import android.util.Log
import com.example.BuildConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generateBurmeseRecap(
        videoTitle: String,
        contextPrompt: String,
        genre: String,
        tone: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(TAG, "API Key is empty or placeholder!")
            return@withContext getMockScript(videoTitle, genre, tone)
        }

        val prompt = """
            You are an expert movie recap narrator. Generate a fully localized, theatrical, highly engaging Burmese (မြန်မာဘာသာ) voiceover script summarizing the following cinematic context:
            
            - Movie Context: $contextPrompt
            - Video Identifier: $videoTitle
            - Recap Genre Mood: $genre
            - Narrative Accent/Tone Style: $tone
            
            Format the script into 4 clear timestampped paragraphs. Add beautiful cinematic expressions and suspenseful/humorous/dramatic flow match.
            Each line must start with a [MM:SS] timestamp (e.g. [00:00], [00:15], [00:30], [00:45]) so that we can sync the audio.
            Output ONLY the Burmese script. Do not output English headers or boilerplate.
        """.trimIndent()

        try {
            val requestJson = JSONObject().apply {
                val contentsArray = JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                }
                put("contents", contentsArray)
                
                // Set system instruction
                val systemPart = JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "You are a professional movie recapper speaking fluent theatrical Burmese language. Use dramatic gestures in your textual tone.")
                        })
                    })
                }
                put("systemInstruction", systemPart)
            }

            val requestBody = requestJson.toString().toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$BASE_URL?key=$apiKey")
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Unsuccessful response from Gemini: Code ${response.code}, Body: $errBody")
                    return@withContext getMockScript(videoTitle, genre, tone)
                }

                val responseBody = response.body?.string() ?: throw Exception("Empty response body")
                val jsonResponse = JSONObject(responseBody)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    if (content != null) {
                        val parts = content.optJSONArray("parts")
                        if (parts != null && parts.length() > 0) {
                            return@withContext parts.getJSONObject(0).optString("text", "")
                        }
                    }
                }
                return@withContext getMockScript(videoTitle, genre, tone)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing Gemini API call", e)
            return@withContext getMockScript(videoTitle, genre, tone)
        }
    }

    private fun getMockScript(title: String, genre: String, tone: String): String {
        return """
            [00:00] မင်္ဂလာပါ ရုပ်ရှင်ချစ်ပရိသတ်တို့ရေ... ဒီနေ့မှာတော့ " $title " ဆိုတဲ့ ဇာတ်ကားလေးရဲ့ စိတ်လှုပ်ရှားဖွယ် ဇာတ်လမ်းအကျဉ်းကို $genre သံစဉ်နဲ့ တင်ဆက်ပေးသွားမှာ ဖြစ်ပါတယ်။ တကယ့်ခံစားချက်အပြည့်နဲ့ နားဆင်ပေးကြပါဦး။
            [00:15] ဇာတ်လမ်းအစမှာပဲ ဇာတ်လိုက်ဟာ မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက်တစ်ခုကို စတင်တွေ့ရှိသွားပါတော့တယ်။ တစ်လောကလုံး သူ့ကို ရန်သူလို ဝိုင်းဝန်းအကွက်ဆင်တိုက်ခိုက်ဖို့ ကြိုးစားနေပုံက တကယ်ကို ရင်တမမ ဇာတ်ဝင်ခန်းတစ်ခုပါပဲ။
            [00:30] $tone တေးသွားအောက်မှာ သူဟာ အခက်အခဲပေါင်းမြောက်မြားစွာကို ကျော်ဖြတ်ပြီး၊ မိမိကိုယ်တိုင်နဲ့ ချစ်ရသူတွေအတွက် တရားမျှတမှု ရရှိအောင် နောက်ဆုံးတိုက်ပွဲကို ပြင်းပြင်းထန်ထန် ရင်ဆိုင်နေရပြီဖြစ်ပါတယ်။
            [00:45] နောက်ဆုံးမှာတော့ အနိုင်နဲ့အရှုံးဟာ ထင်မှတ်မထားတဲ့ နည်းလမ်းနဲ့ အဖြေထွက်ပေါ်လာပါတော့တယ်။ တကယ့်ကို ထိတ်လန့်တုန်လှုပ်ဖွယ် ကောင်းလွန်းတဲ့ ဇာတ်သိမ်းလေးဖြစ်တာမို့ မလွတ်တမ်းကြည့်ရှုသင့်တဲ့ ဇာတ်ကားကောင်းလေး ဖြစ်ပါကြောင်း ညွှန်းဆိုလိုက်ပါရစေ။
        """.trimIndent()
    }
}
