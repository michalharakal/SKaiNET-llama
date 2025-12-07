package sk.ainet.vision.app.llama.llama

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform