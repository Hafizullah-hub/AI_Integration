# Magic Auto-Extractor 🤖🔥

A modern Android application built with **Jetpack Compose** that leverages Google's **Gemini AI** to automatically parse, categorize, and structure messy natural language text into dynamic JSON data and store it directly in **Firebase Firestore**.

## 🌟 Features

- **🧠 Intelligent Routing & Extraction:** Instead of rigid form fields, users can type or paste any rambling text (notes, receipts, reviews, leads). Gemini automatically identifies the category (e.g., `expenses`, `sales_leads`, `recipes`) and extracts the relevant fields.
- **🔒 Strict JSON Enforcement:** Configured with `responseMimeType = "application/json"` at the API level, ensuring the AI *always* outputs valid, parseable JSON without conversational filler.
- **🔥 Dynamic Firebase Firestore Integration:** Automatically routes and pushes structured objects into their respective Firestore collections on the fly.
- **⚡ High Performance:** Powered by lightweight Gemini flash models for rapid data processing.
- **🎨 Modern UI:** Clean, responsive design built entirely using Jetpack Compose and Material 3.

---

## 🛠️ Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3)
- **AI SDK:** Google Generative AI (`com.google.ai.client.generativeai`)
- **Database:** Firebase Cloud Firestore
- **Concurrency:** Kotlin Coroutines & Flow

---

## 🚀 Getting Started

### Prerequisites
- Android Studio
- A Gemini API Key from [Google AI Studio](https://aistudio.google.com/)
- A Firebase Project with Cloud Firestore enabled

### Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/Hafizullah-hub/AI_Integration.git
   ```

2. **Open in Android Studio:**
   Open the project folder as an existing Android project.

3. **Configure your Gemini API Key:**
   Open [`MainActivity.kt`](app/src/main/java/com/example/aiintegration/MainActivity.kt) and insert your API key:
   ```kotlin
   private const val API_KEY = "YOUR_API_KEY_HERE"
   ```

4. **Connect Firebase:**
   - Go to **Tools > Firebase** in Android Studio.
   - Select **Cloud Firestore** and follow the prompts to connect your app and place your `google-services.json` file into the `app/` directory.

5. **Firestore Security Rules:**
   For development/testing, set your Firestore security rules to allow read/write:
   ```javascript
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /{document=**} {
         allow read, write: if true;
       }
     }
   }
   ```

6. **Run the App:**
   Build and run the project on an emulator or physical device!

---

## 💡 Example Inputs to Try

- **Expense:** *"Took the team to Chipotle yesterday, total was $45.20 including tax, paid with Amex."*
- **Sales Lead:** *"Spoke with John from TechNova Corp, they want 500 units next week, budget is $50k."*
- **Product Review:** *"Bought this vacuum last week. Suction is surprisingly powerful, but battery dies too fast."*
