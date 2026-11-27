# Camera (fork)

A fork of [fearmikey/Camera](https://github.com/fearmikey/Camera), a free and open-source Android camera app with computational photography that runs entirely on-device: no Google Play Services, no proprietary libraries, no analytics and no network access.

This fork adds an **Astro** mode for star trails, a **Scan** mode for documents, access to every rear lens, and fixes for Qualcomm camera drivers. It is developed and tested on a Xiaomi Redmi Note 13 Pro 5G running LineageOS.

## What this fork adds

### Astro (star trails)
Tripod interval shooting with every frame taken at exactly the same settings, so the frames stack cleanly.

- **Manual exposure**: ISO and shutter speed on photographic stops, up to the sensor's real maximum instead of the usual 1 s limit.
- **Long exposures on Qualcomm phones** (experimental): where the camera driver allows more than it reports to Android, the shutter goes up to that limit (55 s on the Redmi Note 13 Pro 5G). The session screen shows the exposure and ISO each frame actually got.
- **Focus locked at infinity**, with a fine dial from 1 m to infinity.
- **White balance in Kelvin** (2500–7500 K), computed from the sensor's own colour calibration where available, so it stays identical across frames.
- **OIS off** and no hidden digital gain.
- **Any lens**: ultra wide or main, including lenses the ROM hides from normal apps.
- **Frames**: a set number or until stopped, with an optional gap; the next exposure starts as soon as the previous one is read out.
- **Output**: each frame as JPEG plus optional DNG in its own `DCIM/Astro/<date_time>` folder, ready for stacking (for example with [astrotrails](https://github.com/theogatsios/astrotrails)).
- **During a session**: a dim red-on-black screen with the frame count, current exposure and free storage; it keeps the screen on at minimum brightness.

### Scan (documents)
- The document in view is outlined live.
- The shot comes out flattened (perspective corrected), with shadows and colour casts removed, white paper and crisp text, while pictures and highlights on the page keep their colours.
- Looks: Auto, Grayscale, B&W and Original.
- If needed, drag the corners into place, with a magnifier showing the page edge under your finger.
- Nothing is saved until you press Save.

### Lenses
- 0.6x / 1x / 2x buttons in photo and video: 0.6x opens the ultra-wide lens itself, not a crop.
- Video on lenses without recording profiles (such as this phone's ultra wide) records through Camera2.

### Fixes
- **HDR** no longer hangs on "merging" with Qualcomm drivers that fail the metering frames' metadata.
- **HDR merging** is about 3 times faster and always keeps a photo.
- **HDR alignment** keeps the full image size.

## Features

Everything the original app does, plus the additions above:


- **Photo**: GPU pixel binning for clean ~12 MP shots, or full sensor resolution.
- **Night**: long-exposure metering, then a burst of 8–20 hand-holdable manual exposures (up to 1/8 s each with OIS, 1/15 s without) that are aligned to sub-pixel precision and averaged, then brightened by up to 5 EV in linear light to a bright, contrasty night-mode look (measured black point, highlights rolled off in their own color, contrast curve), cleaned of chroma noise, sharpened and dithered from a 16-bit merge (no banding). **Auto Night** (flash setting) uses it automatically for Photo-mode shots in the dark.
- **HDR** (photo option): deterministic -2/0/+2 EV manual exposure bracket, aligned and merged with Mertens exposure fusion.
- **Long exposure**: handheld, ~2 s of back-to-back base-ISO frames (16–32) aligned and averaged in linear light for silky water, with bright light trails recovered from clipped highlights.
- **Time lapse**: speeds up 15x (one frame every half second, played at 30 fps).
- **Portrait**: starts at a flattering 2x on the rear camera (1x/2x, pinch 1–3x) and at the full selfie view on the front (.7x/1x), live face brackets and framing hints in the viewfinder, face-priority focus/exposure, and an adjustable blur (ƒ/1.4–ƒ/16). Every face seeds an OpenCV GrabCut segmentation, a guided filter snaps the cut-out to hair and edges, and the background gets a lens-style disc blur with glowing highlights and matched grain. Optionally keeps the unblurred original.
- **Panorama**: tap and sweep; image-tracked cylindrical capture with a live 360° preview strip and level guide, auto-stop at a full circle, and a native C++ stitcher (focal self-calibration, pairwise refinement, drift leveling, gain matching, min-cost seams, multi-band blending).
- **Video** with audio, pause/resume and snapshots. **QuickTake**: long-press the shutter in Photo mode.
- **Slow motion** on devices with constrained high-speed capture: 1/4x (120 fps) or 1/8x (240 fps) where supported, with a live viewfinder while recording; files play back in slow motion in any player.
- **Manual controls**: a tool row with exposure compensation, ISO and shutter (logarithmic dials), manual focus and white-balance presets; each tool opens a sliding tick dial above the shutter. Applied live without restarting the camera.
- **Brightness slider**: tap to focus, then drag the sun icon up or down.
- **Video options**: 1080p or 4K, stabilization, torch.
- **Macro focus** mode.
- **RAW + JPEG** (DNG) capture.
- **Palm timer**: hold up an open hand next to your face to start a 3-second countdown (no ML models).
- Lens and zoom buttons: every rear lens the phone offers to apps (e.g. 0.6x ultra wide) plus 1x and 2x on the main lens, with smooth glides; pinch for anything in between.
- Grid overlays (3×3, 4×4, golden ratio), horizon leveler (landscape) and top-down leveler, pinch to zoom with live zoom readout, double-tap to switch camera, volume-key shutter, one-tap flash Auto Night / Auto flash / On / Off.
- Controls rotate with the device in landscape.
- **Code scanner** (on-device): QR codes and EAN/UPC barcodes, several at once, outlined live in the viewfinder. Smart actions join Wi-Fi, add contacts or calendar events, write email/SMS, dial or open maps. Can also scan a code from an image.
- Low-light prompt to switch to Night (unless Auto Night is on, which handles it automatically).
- Volume keys as shutter, zoom or volume; video frame rate (30/60 fps) and audio toggle.
- Optional geotagging through the framework `LocationManager`.
- Works as the lock-screen camera.

## Architecture

Compose UI -> `CameraViewModel` (StateFlow) -> `HybridCaptureEngine`, which routes to:
- `CameraXProvider`: preview, standard/binned/portrait photos, video, panorama, Scan (live document outline and in-memory stills), palm-timer analysis.
- `Camera2Provider`: Night, HDR, RAW, slow motion, time lapse, video on lenses without recording profiles, and Astro sessions (`AstroCapture`). CameraX is released for these and restored afterwards.

Native code (`app/src/main/cpp`) uses OpenCV from the official Maven Central AAR via prefab.

## Building

The simplest way is Docker, with no Android Studio needed. The `Dockerfile` in this repository installs JDK 21, Android SDK 35, the NDK and CMake 3.22.1:

```
docker build -t camera-build .
docker run --rm -v "$PWD":/src -v gradle-cache:/root/.gradle camera-build ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the project in Android Studio (Ladybug or newer) with the NDK and CMake 3.22.1 installed. The app needs Android 12 (API 31) or higher.

The universal APK includes all four ABIs (OpenCV makes it large). To build a single-ABI APK:

```
./gradlew assembleRelease -PabiFilter=arm64-v8a   # n: armeabi-v7a=1, arm64-v8a=2, x86=3, x86_64=4
```

## Credits

Built on [fearmikey/Camera](https://github.com/fearmikey/Camera). All the original features, the architecture and the native processing are theirs; if you enjoy the app, please consider [supporting the original author](https://buymeacoffee.com/ximw7nxi1j). Issues with this fork's additions (Astro, Scan, lenses) belong in [this repository's issue tracker](https://github.com/theogatsios/Camera/issues).

## License

Copyright (C) 2026 the Camera contributors.

This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See [LICENSE](LICENSE).

## Dependencies & licenses

All runtime dependencies are free software:

| Dependency | License |
|---|---|
| AndroidX (Compose, CameraX, DataStore, Lifecycle) | Apache-2.0 |
| OpenCV 4.12 (`org.opencv:opencv`, Maven Central) | Apache-2.0 |
| Kotlin stdlib / coroutines | Apache-2.0 |
