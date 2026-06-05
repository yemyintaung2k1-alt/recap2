package com.example.model

data class VideoTemplate(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val videoUrl: String,
    val durationSeconds: Int,
    val originalLanguage: String
)

object TemplateDataProvider {
    val templates = listOf(
        VideoTemplate(
            id = "sintel",
            title = "Sci-Fi Odyssey (Sintel)",
            description = "A massive giant bird captures her young pet, prompting a dangerous quest across fantasy domains.",
            category = "Sci-Fi & Fantasy",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
            durationSeconds = 52,
            originalLanguage = "English"
        ),
        VideoTemplate(
            id = "tears",
            title = "Quantum Chase (Tears of Steel)",
            description = "A dynamic sci-fi cinematic showdown set in a futuristic dystopian Amsterdam landscape.",
            category = "Sci-Fi Action",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
            durationSeconds = 60,
            originalLanguage = "English"
        ),
        VideoTemplate(
            id = "bunny",
            title = "Forest Pursuit (Big Buck Bunny)",
            description = "A giant giant bunny takes humorous revenge on mischievous forest intruders.",
            category = "Animated Comedy",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
            durationSeconds = 60,
            originalLanguage = "English"
        ),
        VideoTemplate(
            id = "elephants",
            title = "Mechanical Dream (Elephants Dream)",
            description = "A surreal, deep voyage into a mechanical world of massive scale and steam machinery.",
            category = "Mystery & Drama",
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
            durationSeconds = 60,
            originalLanguage = "English"
        )
    )
}
