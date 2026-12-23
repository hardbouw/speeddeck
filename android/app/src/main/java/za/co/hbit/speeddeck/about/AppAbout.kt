package za.co.hbit.speeddeck.about

import za.co.hbit.about.AboutApp
import za.co.hbit.about.LicenceGroup
import za.co.hbit.about.LicenceLink
import za.co.hbit.about.Library
import za.co.hbit.about.Release
import za.co.hbit.speeddeck.R

/**
 * SpeedDeck's part of the shared About page. The page itself, and everything that is the same in
 * every app, is in the AboutKit project (../AboutKit); change it there, not here.
 */
val AppAbout = AboutApp(
    name = "SpeedDeck",
    glyph = "◔",
    supportLine = "If SpeedDeck kept you on the right side of the limit, a small gift keeps these apps free.",
    // Newest first. Add a Release at the top with every version bump.
    changelog = listOf(
        Release(
            "1.0.1", "December 2026", "Hardus Bouwer",
            listOf("A new About page, with links to my other free apps and their source code on GitHub"),
        ),
        Release(
            "1.0", "December 2026", "Hardus Bouwer",
            listOf(
                "A big GPS speedometer in km/h, mph or knots, with accuracy and satellites",
                "A dash layout for landscape and a mirrored HUD mode for the windscreen",
                "Drag up or down on the speed to set the screen brightness",
                "An over-speed warning: red digits and a beep over your music",
                "Trips record with the screen off: distance, times, top speed and a speed chart",
                "Save or share a trip as a GPX route or a CSV file",
                "English and Afrikaans",
            ),
        ),
    ),
    licencesSummary = "Libraries in this app and their licences",
    // Every library in the release build, grouped by licence. Check with
    // `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`.
    licences = listOf(
        LicenceGroup(
            "It's built on these libraries. These are open source under the Apache License 2.0:",
            listOf(
                Library("Jetpack Compose UI and Foundation", "Google (AndroidX)", "1.12.1"),
                Library("Compose Material 3", "Google (AndroidX)", "1.4.0"),
                Library("AndroidX AppCompat", "Google (AndroidX)", "1.8.0"),
                Library("AndroidX Core", "Google (AndroidX)", "1.19.1"),
                Library("AndroidX Activity", "Google (AndroidX)", "1.13.0"),
                Library("AndroidX Lifecycle and ViewModel", "Google (AndroidX)", "2.11.0"),
                Library("AndroidX Room", "Google (AndroidX)", "2.8.5"),
                Library("AndroidX SQLite", "Google (AndroidX)", "2.6.2"),
                Library("AndroidX DataStore", "Google (AndroidX)", "1.3.0"),
                Library("AndroidX SavedState, Emoji2, Window and other AndroidX support libraries", "Google (AndroidX)", "BOM 2026.09.00"),
                Library("Kotlin standard library", "JetBrains", "2.4.21"),
                Library("Kotlin coroutines", "JetBrains", "1.9.0"),
                Library("Kotlin serialization core", "JetBrains", "1.7.3"),
                Library("Kotlin atomicfu", "JetBrains", "0.28.0"),
                Library("JetBrains Java annotations", "JetBrains", "23.0.0"),
                Library("JSpecify annotations", "JSpecify", "1.0.0"),
                Library("Okio", "Square", "3.17.0"),
                Library("Guava ListenableFuture", "Google", "1.0"),
            ),
            listOf(LicenceLink.APACHE),
        ),
        LicenceGroup(
            "Open source under the BSD 3-Clause License:",
            listOf(Library("Protocol Buffers (inside AndroidX DataStore)", "Google", "1.3.0")),
            listOf(LicenceLink("Read the BSD 3-Clause License", text = R.raw.bsd_3_protobuf, title = "BSD 3-Clause License")),
        ),
        LicenceGroup(
            "Google Play services is not open source. It is used under Google's Android Software Development Kit License:",
            listOf(
                Library("Google Play services Location", "Google", "21.4.0"),
                Library("Google Play services Base and Basement", "Google", "18.9.0"),
                Library("Google Play services Tasks", "Google", "18.4.0"),
            ),
            listOf(LicenceLink("Android SDK License →", url = "https://developer.android.com/studio/terms")),
        ),
    ),
)
