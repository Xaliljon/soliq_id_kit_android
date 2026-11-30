# SoliqID (Android)

Prebuilt AAR for identity verification by face: looks the person up (PINFL or passport), opens a session, runs the YuzID face capture screen (with on-device liveness) and compares the face on the server. Native replacement for the `soliq_id` Flutter package. iOS counterpart: [soliq_id_kit](https://github.com/usmdroid/soliq_id_kit).

## Requirements
- `minSdk 21`, `compileSdk 34`
- A real device: the SDK refuses to run on an emulator, on a rooted device, or in a debuggable build (see *Security checks*)
- ABIs: `arm64-v8a`, `armeabi-v7a`, `x86_64` (32-bit `x86` is not supported)
- `CAMERA` and `INTERNET` permissions are merged from the library manifest; the camera permission is requested by the SDK

## Installation (Gradle)
`settings.gradle.kts`:
```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://raw.githubusercontent.com/Xaliljon/soliq_id_kit_android/main/maven") }
    }
}
```
`app/build.gradle.kts`:
```kotlin
dependencies {
    implementation("uz.soliqid:soliqid:1.0.0")
}
```
YuzID (`uz.yuzid:yuzid`), ML Kit, CameraX and the other dependencies come transitively through the POM.

## Usage
```kotlin
private val soliqId = registerForActivityResult(SoliqIDContract()) { result ->
    when (result) {
        is SoliqIDResult.Completed -> println(result.event.toMap())  // same keys as the Flutter onEvent map
        SoliqIDResult.Cancelled -> Unit                              // user left before finishing
        is SoliqIDResult.Failure -> println(result.error)            // AlreadyRunning, InvalidConfiguration, SecurityCheckFailed, Server
    }
}

soliqId.launch(
    SoliqIDConfig(
        infoType = SoliqIDInfoType.PINFL,      // or PASSPORT
        pinfl = "12345678901234",
        guid = token,                          // server token (Bearer)
        applicationGuid = "...",               // optional
        language = SoliqIDLanguage.UZ,         // UZ, UZ_CYRILLIC, RU, EN, KARAKALPAK
        showsResultScreen = true,
    )
)
```
For a passport: `infoType = SoliqIDInfoType.PASSPORT, passportSeries = "AA", passportNumber = "1234567", birthDate = "21.01.1999"`.

The selfie is in `event.imageJpeg` (JPEG bytes) or `event.imageBase64`. Only one flow can run at a time: a second launch returns `Failure(AlreadyRunning)`.

Java: `startActivityForResult(SoliqID.createIntent(context, config), REQUEST)` and `SoliqID.parseResult(resultCode, data)`.

Get the token from **your backend** before each check. Do not ship the `auth/get-token` login and password inside the app.

### Security checks
The SDK refuses to run on an emulator, on a rooted device, or when the host app is debuggable / a debugger is attached. For development use `allowDebugger = true` (debug builds) and `allowEmulator = true`; keep both `false` in production.

### Language
`KARAKALPAK` is used on the SoliqID screens; the camera screen falls back to Uzbek (Latin) until YuzID gets a Karakalpak translation.

## Example app
Open `example/` in Android Studio and run it on a real phone. Tap **Auth** (top right) to store a login and password for the test token, or enter a token in the `guid` field.

## License
Apache-2.0
