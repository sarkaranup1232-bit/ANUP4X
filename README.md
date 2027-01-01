# Deepx (DeepX Jarvis Ultimate v4.8.0)

Native Android Kotlin and Jetpack Compose AI companion, voice assistant, and screen-control application (`ai.skydive.agent`).

## Key Features
- **Live Voice & Conversational AI**: Continuous duplex voice session with barge-in VAD, local wake-phrase gating (`WakePhraseDetector`), Gemini Live WebSocket client, Cartesia TTS, and on-device LiteRT-LM (`0.19.0`) inference.
- **First-Screen Quick Control Center**: Real-time `QuickStatusRail` and `QuickControlSheet` aggregating live status for Microphone, Screen Control, Floating Overlay, Default Assistant (`ROLE_ASSISTANT`), AI Engine, Network Connectivity, and Notifications.
- **Default Android Assistant Integration**: `JarvisVoiceInteractionService` and `JarvisVoiceInteractionSessionService` routing system assistant invocations through `MainActivity` consent and permission gates.
- **Screen Control & Floating Overlay HUD**: `SkydiveAccessibilityService` and `OverlayService` with visual guidance markers, cursor, and 1-tap takeover stop controls, plus animated `PremiumBorderGlow` framing.
- **Local Loopback MCP Bridge**: Streamable HTTP MCP server (`127.0.0.1:8789`) hosted in `McpService` with Quick Settings tile (`DeepDiveQuickTileService`) and SQLite WAL memory (`JarvisBrainMemoryDb`).

## Build Configuration
- **Language / UI**: Kotlin, Jetpack Compose, Material Design 3
- **SDK**: `minSdk = 31` (Android 12+), `compileSdk = 36`, `targetSdk = 36`
- **Build System**: Gradle 9.3.1 (Kotlin DSL), AGP 9.1.1, single unified build (`ENABLE_SCREEN_CONTROL = true`, bundled `liblitertlm_jni.so` with `ALLOW_DYNAMIC_SO_DOWNLOAD = false`)
- **Tests**: `./gradlew :app:testDebugUnitTest` (JUnit + Robolectric)
