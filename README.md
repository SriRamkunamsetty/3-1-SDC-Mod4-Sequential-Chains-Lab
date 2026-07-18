# Sequential Chains Lab (Chains Lab)

Sequential Chains Lab is an interactive development playground built for Android using Kotlin and Jetpack Compose. It allows users to design, test, and execute multi-step LLM reasoning chains (pipelines) where the output of a previous step is dynamically fed into subsequent steps.

## 🚀 Key Features

*   **Sleek Interface Design Theme**: A premium visual design utilizing dark **Midnight Slate** backgrounds paired with vibrant **Electric Violet** and **Royal Indigo** accents. Consists of card-based master-detail screens, clean vertical visual guides, and rounded glassmorphism-style borders.
*   **Mac-Style Consolidated Terminal Log**: Real-time terminal simulator with native macOS window elements displaying unified logs across steps.
*   **Pipeline Workspace**: Run prebuilt and custom chains with an interactive, beautiful vertical execution stepper.
*   **Dynamic UI Generation**: Form input text fields are automatically generated based on the dynamic variables defined in the chain.
*   **Custom Chain Builder**: An intuitive form wizard to create, edit, and delete custom chains. Add unlimited steps, customize system instructions/personas, and tune model temperature.
*   **Persistent Runs & Logs (Room Database)**: Local sqlite storage persists your custom pipelines and the full execution history (inputs used, prompt sent, raw outputs, and execution results).
*   **Dual-Model Support**: Easily toggle between `Gemini 3.5 Flash` (for high-speed throughput) and `Gemini 3.1 Pro` (for heavy-duty logical reasoning).
*   **Visual Polish**: Fully compliant with **Material Design 3**, utilizing edge-to-edge screens, fluid typography, surface elevation, and elegant transitions.

---

## 🛠️ Setup Instructions

### 1. API Key Configuration (Crucial)
This application utilizes the **Secrets Gradle Plugin** to avoid hardcoding sensitive API keys in the source code.

1.  Open the **Secrets panel** in the Google AI Studio user interface.
2.  Add a new secret key named `GEMINI_API_KEY`.
3.  Set the value of this secret key to your official Gemini API Key.
4.  At build time, the platform automatically generates a `.env` file containing the key, which is compiled into `BuildConfig.GEMINI_API_KEY`.

> ⚠️ **Security Warning**: Android APKs can be decompiled, and keys stored inside them can be extracted. If you share your generated APK file publicly, ensure that no sensitive or production keys are embedded. For production, always route requests through a secure backend proxy.

### 2. Build and Run
No manual gradle wrapper downloads are required. The project relies on Kotlin DSL gradle scripts:
*   Use the **compile_applet** tool in the developer workspace to verify your build.
*   The streaming Android Emulator in the browser will automatically refresh and run the compiled APK.

---

## 🔌 API Integration Steps

The app makes direct REST calls to the **Google Gemini API** (`v1beta` endpoint) using **Retrofit** and **Moshi**.

### 1. Endpoint Configuration
The endpoint is dynamic, enabling runtime toggling of different models:
```
POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={API_KEY}
```

### 2. Retrofit API Client
To guarantee robust operations (especially when processing long creative texts or code blocks), the standard OkHttp client is configured with generous **60-second timeouts**:
```kotlin
val okHttpClient = OkHttpClient.Builder()
    .connectTimeout(60, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(60, TimeUnit.SECONDS)
    .build()
```

### 3. Data Flow Architecture (The Sequential Engine)
The app implements a reactive state-machine `ChainExecutionState` to stream step-by-step updates back to the Compose UI:
1.  **Input Collection**: Takes user inputs (e.g., `{"product_name": "Antigravity"}`).
2.  **Prompt Variable Replacement**: Replaces prompt placeholders like `{product_name}` with entered values.
3.  **Step Execution**: Calls Gemini API with the formatted prompt.
4.  **Pipeline Accumulation**: Saves the step's result (e.g. `step1_output`) into the local state map.
5.  **Subsequent Interpolation**: Passes intermediate variables like `{step1_output}` as input parameters to Step 2.
6.  **Database Persistence**: Saves the run log to the local SQLite database.

---

## 📖 Clear Usage Examples

Here are two detailed walkthroughs of how to leverage the Sequential Chains Lab.

### Example 1: Running the "Marketing Copy Blueprint" Pipeline (Prebuilt)
This chain showcases how to go from a high-level product idea to social media posts and launch emails.

1.  **Select Pipeline**: Go to the **Workspace** tab and select the prebuilt template **Marketing Copy Blueprint** from the left list.
2.  **Enter Inputs**:
    *   **PRODUCT_NAME**: `EcoBottle`
    *   **TARGET_AUDIENCE**: `Outdoor enthusiasts and eco-conscious travelers`
3.  **Execute**: Click **Run Sequential Chain**.
4.  **Vertical Stepping Visualizer**:
    *   **Step 1 (Brand Positioning)**: Gemini takes `EcoBottle` and `Outdoor enthusiasts...` and writes a complete positioning statement.
    *   **Step 2 (Social Media Campaign)**: The prompt template references `{step1_output}`. The engine inserts the brand statement from Step 1 and generates 3 Twitter posts and 2 Instagram captions.
    *   **Step 3 (Email Launch Newsletter)**: The newsletter prompt combines `{step1_output}` and `{step2_output}` to draft an high-impact product-launch email.
5.  **Review & Copy**: The final screen presents the results in a monospace code container. Click the **Copy** icon next to any step to save it to your device clipboard.

### Example 2: Creating a Custom "Critique & Refine" Pipeline (Builder)
This demonstrates how to build your own custom chain from scratch.

1.  **Go to Builder**: Open the **Builder** tab.
2.  **Declare Pipeline Metadata**:
    *   **Chain Title**: `Poetry and Critique`
    *   **Chain Description**: `Writes a short poem and refines it based on critical feedback.`
    *   **Inputs**: `topic, style`
3.  **Add Step 1 (The Writer)**:
    *   **Step Name**: `Generate Poem`
    *   **System Instruction**: `You are a talented poetic artist.`
    *   **Prompt Template**: `Write a short 4-line poem about {topic} in a {style} style.`
    *   **Temperature**: `0.8` (higher creativity)
4.  **Add Step 2 (The Critic)**:
    *   **Step Name**: `Analyze Poem`
    *   **System Instruction**: `You are a rigorous literary critic.`
    *   **Prompt Template**: `Critique the following poem: {step1_output}. Identify its metaphor usage and suggest one structural improvement.`
    *   **Temperature**: `0.4` (more analytical)
5.  **Save & Run**: Click **Save Sequential Chain**. The app automatically redirects you to the Workspace tab where your new chain is selected and ready to execute!
