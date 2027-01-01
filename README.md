# Puddle

Small animated pets that live on your Android home screen. They blink, sleep at night and react when you tap them.

[![License](https://img.shields.io/github/license/vansh-tandon/Puddle)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin 2.2](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)

<p align="center">
  <img src="screenshots/reactions.gif" width="420" alt="Puddle, Mint, Lava and Biscuit on a home screen, each reacting to a tap in turn">
</p>

## Screenshots

| Day | Night | Choose a pet | Meet Biscuit |
|:---:|:---:|:---:|:---:|
| <img src="screenshots/home-day.png" width="200" alt="Four pets awake on the home screen"> | <img src="screenshots/home-night.png" width="200" alt="The same four pets asleep"> | <img src="screenshots/setup-puddle.png" width="200" alt="The app showing Puddle with an Add to home screen button"> | <img src="screenshots/setup-biscuit.png" width="200" alt="The app showing Biscuit the poodle"> |

## Features

- **Four pets:** Puddle, Mint, Lava and Biscuit. Add as many as you like.
- **They react to taps.** The first tap of the day earns a treat. After that, each tap plays a bounce, a wobble or a spin.
- **They sleep** from 22:00 to 07:00. Wake one up and it gets grumpy.
- **Each kind of pet has its own memory.** Two Mints share one and react together.
- **Resizable**, from one cell up to about 4 × 4.
- **Private.** No internet access, ads, analytics or accounts.

## Install

Puddle isn't on Google Play yet. For now, [build it from source](#build).

Then open the app, swipe to a pet and tap **Add to home screen**. If your launcher doesn't support that button, add Puddle from the launcher's widget list. Only Puddle himself can be added that way.

## How it works

A widget is drawn by the launcher, which is a different app, so Puddle can't run its own animation code there. Instead it sends the launcher a layout containing a `ViewFlipper`, and the launcher flips through the frames itself. Puddle doesn't need to keep running.

```mermaid
flowchart LR
    Launcher -- "tap" --> Provider[PuddleWidgetProvider]
    Android -- "30-minute update,<br>clock change" --> Provider
    Provider --> Interactor[PetInteractor]
    Interactor --> Rules["PetRules<br>(shared Kotlin)"]
    Interactor --> Storage["PetStorage<br>(DataStore)"]
    Provider --> Renderer[PetRenderer]
    Renderer -- "RemoteViews" --> Launcher
```

When you tap a pet:

1. The launcher sends a broadcast to `PuddleWidgetProvider`.
2. `PetInteractor` loads the pet's memory and asks `PetRules` how to react.
3. `PetRenderer` builds the reaction's views and the launcher plays them.
4. The provider waits for the last frame, then sends the resting views again.

Android queues taps made during a reaction and delivers them when it ends. `TapGate` drops those, so quick tapping doesn't replay reactions one after another.

### Project layout

| Path | Contents |
|---|---|
| [`app/`](app) | The Android app: widget, setup screen, storage |
| [`shared/`](shared) | The pet's rules and config checks, in plain Kotlin Multiplatform with no Android code |
| [`pet_config.json`](app/src/main/assets/pet_config.json) | Sleep hours, reaction order and animation speeds |
| [`tools/make_pet_frames.py`](tools/make_pet_frames.py) | Draws the blob pets and writes their frames and layouts |

Built with Kotlin, Jetpack Compose, RemoteViews, Coroutines, DataStore, Koin, kotlinx.serialization and kotlinx-datetime.

## Build

You need JDK 17 or newer, the Android SDK with platform 37, and a version of Android Studio that supports the Android Gradle Plugin [used here](gradle/libs.versions.toml).

```bash
git clone https://github.com/vansh-tandon/Puddle.git
cd Puddle
./gradlew :app:installDebug
```

Run the unit tests:

```bash
./gradlew :shared:jvmTest :app:testDebugUnitTest
```

Run the device tests on an emulator. This uninstalls the app afterwards, which removes any pets you placed:

```bash
./gradlew :app:connectedDebugAndroidTest
```

## Known limits

- Pets can fall asleep or wake up to about 30 minutes late, because Android limits how often widgets update. A tap always uses the current time.
- Puddle has been tested on Android 16 and 17 emulators. It should run on Android 8.0 and newer, but older versions and real phones haven't been tested yet.
- Launchers differ. If a pet misbehaves, please include your phone model, launcher and Android version in the issue.

## Contributing

Bug reports and pull requests are welcome.

1. For anything bigger than a small fix, [open an issue](https://github.com/vansh-tandon/Puddle/issues) first so we can agree on the approach.
2. Fork the repo and create a branch from `main`.
3. Add or update tests, and run the unit tests above.
4. Open a pull request saying what changed and why. Add a screenshot if it changes how something looks.

Two names must never change once released: `PuddleWidgetProvider` and the entries in `Pet`. Android and saved data use them to find widgets people have already placed.

## Credits

Puddle, Mint and Lava are drawn by the script in this repo. Biscuit's art was made with ChatGPT, then edited and animated for this project.

## License

[Apache License 2.0](LICENSE)
