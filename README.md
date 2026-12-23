# OpenCode Studio

An obsidian-dark **Jetpack Compose** Android developer console for running local OpenCode CLI/shell workflows, managing offline `.md` / `.json` / `.yaml` skills, and discovering & installing community skills directly from GitHub — built with a physics-based 120Hz motion graphics system.

## Highlights

- **Physics & Motion Graphics System**
  - Custom spring constants (`DampingRatioLowBouncy`, `StiffnessMediumLow`) in `MotionSpecs.kt`.
  - Drifting **Cyber Ambient Backdrop** with perspective micro-grid, aurora glow orbs, constellation-linked rising particles, and diagonal scan beam (`MotionGraphicsCanvas.kt`).
  - Clean static hairline card borders for calm, distraction-free readability.
  - Multi-layer **Agent Pulse Orb** with expanding sonar ripples, perimeter ticks, counter-rotating telemetry arcs, orbiting node, and equalizer core.
  - Live **Signal Waveform Strip** reacting to `IDLE`, `THINKING`, `STREAMING`, `EXECUTING`, and `ERROR` states.
  - **Elastic Floating Dock** with sliding, stretching pill indicator and bouncy icon scaling.
  - **Shared-Bounds Transitions** (`SharedTransitionLayout` + `AnimatedContent`) morphing GitHub store cards into raw `SKILL.md` previews.
  - **Morphing Install Button** (`Download` → circular progress → pulsing `Installed` checkmark) + haptic feedback.
  - **`120Hz` / `Saver` Motion Toggle** in the top bar for smooth performance on all devices.

- **Voice Narration & Direct Utility Strip**
  - On-device **Text-to-Speech** narration across actions, navigation, and responses.
  - **Autopilot Mode** button directly below the input bar that speaks activation, narrates actions/files, and announces completion when auto-disabling.
  - **OpenCode Direct (No API Key):** Connects directly to `http://127.0.0.1:4096` native session API (`/global/health`, `/session`, `/session/:id/message`) with auto health-check and CLI commands.
  - **Online / Offline Mode Toggle & Model Picker:** Switch between online endpoints and local offline models (Ollama, llama.cpp, LM Studio).
  - **Termux Localhost & 9Router Sheets:** Quick commands, port checks, and 9Router API key setup.

- **3 Integrated Tabs**
  1. **Console (OpenCode Workspace):** Real local Android shell execution (`ProcessBuilder`, auto-detects Termux PATH), native OpenCode direct sessions (`:4096`, no API key required), and OpenAI-compatible SSE streaming with active skill context injection, parsed fenced code blocks with one-tap copy, and session export.
  2. **Skills (Local Manager):** Reads/writes/parses `.md`, `.json`, and `.yaml` files inside `context.filesDir/opencode_skills/`, persists active toggles via Jetpack DataStore, and supports pasting, creating, editing, or importing local files via the zero-permission document picker.
  3. **Store (Online GitHub Skills):** Live Retrofit/OkHttp/Moshi search against `api.github.com/search/repositories`, animated category pills (`All`, `Android`, `Python`, `Termux`, `Debugging`, `UI/UX`), and direct raw `SKILL.md` / `AGENTS.md` / `README.md` downloads from `raw.githubusercontent.com`.

## Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3 (Dark Obsidian / Cyber Emerald `#00E59B` / Studio Gold `#F5C451`)
- **Typography:** Locally bundled `Space Grotesk`, `Inter`, and `JetBrains Mono`
- **Networking:** Retrofit 2, OkHttp 4 (SSE streaming), Moshi (KSP codegen)
- **Persistence:** Local filesystem (`opencode_skills/`) + Jetpack DataStore Preferences
- **Concurrency:** Kotlin Coroutines & `StateFlow`

## Build & Universal APK

The APK uses `minSdk = 24` with no ABI splits, so a single universal build works on **Realme 7i (Android 10/11)** and virtually any **Android 7.0+** device.

```bash
./gradlew :app:assembleDebug
```

Once pushed to GitHub, the included workflow (`.github/workflows/build-apk.yml`) automatically builds and uploads `OpenCode-Studio-universal.apk` to both **GitHub Releases (`latest`)** and **Actions Artifacts**.
