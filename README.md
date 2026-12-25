# MatePDF

MatePDF is a modern PDF reader for Android, built with Kotlin and Jetpack Compose. Its interface follows Google Material Design 3 and supports light, dark, and system themes, with Dynamic Color on supported devices.

## Features

- Open and import PDF files using Android's document picker.
- Browse documents available through folders the user has granted access to.
- Keep a persistent recent documents list and favorites.
- Search and sort documents by name, recent activity, modification time, and file size.
- Read PDFs with page navigation, pinch-to-zoom, page rotation, and a page thumbnail picker.
- Share PDFs and use provider-supported file actions such as rename and delete.
- Create a basic text-based PDF document.
- Use the app in English or Turkish.

PDF annotation/editing and camera-based document scanning are not currently implemented.

## Technology

- Kotlin
- Jetpack Compose
- Material 3
- Android framework `PdfRenderer`
- Storage Access Framework and `ContentResolver`
- Kotlin Coroutines

## Requirements

- Android 7.0 (API 24) or later
- Android Studio with a compatible Android SDK (the project is configured with compile SDK 37)

## Build

Open this project in Android Studio and allow Gradle sync to complete. To build the debug variant from a terminal:

```shell
./gradlew :app:assembleDebug
```

On Windows, use `gradlew.bat :app:assembleDebug`.

## License

MatePDF is distributed under the MIT License. See [LICENSE](LICENSE).
