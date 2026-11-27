package com.fearmikey.camera.data.engine

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import com.fearmikey.camera.data.engine.analysis.CodeScanFrame
import com.fearmikey.camera.data.engine.analysis.PortraitFaceFrame
import com.fearmikey.camera.data.engine.gesture.GestureResult
import androidx.camera.core.MeteringPoint
import com.fearmikey.camera.domain.model.AstroCapabilities
import com.fearmikey.camera.domain.model.AstroConfig
import com.fearmikey.camera.domain.model.AstroEvent
import com.fearmikey.camera.domain.model.AstroLens
import com.fearmikey.camera.domain.model.CameraMode
import com.fearmikey.camera.domain.model.ProConfig
import com.fearmikey.camera.domain.model.CameraHardwareCapabilities
import com.fearmikey.camera.domain.model.UserPreferences
import com.fearmikey.camera.domain.model.FlashMode
import com.fearmikey.camera.domain.model.PanoramaProgress

/**
 * Maps a normalized (0..1) viewfinder position to a metering point whose `size` is a fraction
 * of the frame. Returns null while the viewfinder is not laid out yet.
 */
typealias MeteringPointProvider = (x: Float, y: Float, size: Float) -> MeteringPoint?

interface CaptureEngine {
    fun bindToLifecycle(
        lifecycleOwner: LifecycleOwner,
        surfaceProvider: Preview.SurfaceProvider,
        cameraSelector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
        meteringPointProvider: MeteringPointProvider = { _, _, _ -> null }
    )
    fun setMode(mode: CameraMode)
    fun applySettings(prefs: UserPreferences)
    fun capturePhoto(onSuccess: (String) -> Unit, onError: (Exception) -> Unit)
    fun startPanorama(onSuccess: () -> Unit, onError: (Exception) -> Unit)
    fun stopPanorama(onSuccess: (String) -> Unit, onError: (Exception) -> Unit)
    fun startSlowMoVideo(onSuccess: () -> Unit, onError: (Exception) -> Unit)
    /** Stops the recording; exactly one of [onSuccess] (saved URI) or [onError] is called. */
    fun stopSlowMoVideo(onSuccess: (String) -> Unit, onError: (Exception) -> Unit)

    /**
     * Live view for Camera2 recordings (Slow motion, Time lapse), or null when the UI has none.
     * Picked up when the next recording starts. CameraX ignores it (its PreviewView keeps working).
     */
    fun setRecordingPreview(target: RecordingPreviewTarget?)

    /**
     * Slow-motion capture rates (fps, ascending) of the selected camera's facing; empty when it
     * has no constrained high-speed video. The recording uses SlowMotion.resolveFps of
     * UserPreferences.slowMotionFps against this list.
     */
    fun getSlowMotionFrameRates(): List<Int>
    fun pauseVideo()
    fun resumeVideo()
    fun captureVideoSnapshot(onSuccess: (String) -> Unit, onError: (Exception) -> Unit)
    fun updateManualConfig(config: ProConfig)
    fun getCapabilities(): CameraHardwareCapabilities?
    fun setProMode(enabled: Boolean)
    fun setZoom(ratio: Float)
    /**
     * Tap-to-focus/meter at a normalized (0..1) viewfinder position. The lock holds until
     * [cancelFocus], another tap, or a rebind.
     */
    fun focusAt(x: Float, y: Float, onComplete: (Boolean) -> Unit = {})

    /** Drops a tap-focus lock and returns to continuous autofocus. */
    fun cancelFocus()

    /**
     * Width / height of the visible viewfinder (portrait UI). Photos are cropped to what it
     * shows (the full-screen ratio crops the 4:3 stream) and Camera2 maps taps through it.
     */
    fun setViewfinderAspectRatio(widthOverHeight: Float)
    fun setFlashMode(flashMode: FlashMode)
    fun setTorchEnabled(enabled: Boolean)
    fun playShutterSound()
    fun playTimerTickSound()
    fun playStartRecordingSound()
    fun playStopRecordingSound()
    fun setGestureTriggerEnabled(enabled: Boolean)
    fun setOnGestureListener(listener: (GestureResult) -> Unit)

    /** Live sweep progress (main thread) between startPanorama and stopPanorama. */
    fun setOnPanoramaProgressListener(listener: (PanoramaProgress) -> Unit)

    /**
     * Device rotation as a [android.view.Surface] ROTATION_* constant. The UI is
     * portrait-locked, so this is what makes landscape photos/videos upright.
     */
    fun setTargetRotation(rotation: Int)

    /** Invoked on the main thread whenever a camera finishes binding (capabilities are then valid). */
    fun setOnCameraReadyListener(listener: () -> Unit)

    /** Exposure compensation in device steps (see CameraHardwareCapabilities.exposureRange). */
    fun setExposureCompensation(index: Int)

    /** Called (main thread) when the scene becomes dark enough to suggest Night mode, and when it brightens again. */
    fun setOnLowLightListener(listener: (Boolean) -> Unit)

    /**
     * Progress (main thread, 0..1, non-decreasing per capture) of slow multi-frame captures
     * (Night / Auto Night, Long exposure, HDR): metering, frames received, merge, save.
     * Single-frame captures report nothing.
     */
    fun setOnCaptureProgressListener(listener: (Float) -> Unit)

    /**
     * Live QR/barcode scanning updates (main thread) while scanning is active (PHOTO mode and
     * prefs.scanQrCodes); [CodeScanFrame.EMPTY] when scanning stops.
     */
    fun setOnCodeScanListener(listener: (CodeScanFrame) -> Unit)

    /**
     * Live face boxes (main thread) while in PORTRAIT mode, for the viewfinder overlay;
     * [PortraitFaceFrame.EMPTY] whenever the camera rebinds.
     */
    fun setOnPortraitFacesListener(listener: (PortraitFaceFrame) -> Unit)

    /**
     * Live document outline (main thread) while in SCAN mode, for the viewfinder overlay;
     * [com.fearmikey.camera.data.engine.analysis.DocumentFrame.EMPTY] whenever the camera rebinds.
     */
    fun setOnDocumentListener(listener: (com.fearmikey.camera.data.engine.analysis.DocumentFrame) -> Unit) = Unit

    /**
     * Scan mode: takes a photo into memory (upright, cropped to the viewfinder) and looks for the
     * document in it. [onCaptured] (main thread) gets the photo and the outline (DocumentQuad
     * layout), null when none was found. Nothing is saved yet.
     */
    fun captureDocument(onCaptured: (android.graphics.Bitmap, FloatArray?) -> Unit, onError: (Exception) -> Unit) {
        onError(UnsupportedOperationException("Scanning isn't available"))
    }

    /** Saves a finished scan as a JPEG; [onSuccess] (main thread) gets its URI. */
    fun saveDocument(page: android.graphics.Bitmap, onSuccess: (String) -> Unit, onError: (Exception) -> Unit) {
        onError(UnsupportedOperationException("Scanning isn't available"))
    }

    /**
     * What Astro mode can do on the selected lens (manual sensor, real exposure range, RAW,
     * exact Kelvin), or null when unknown. Reads camera characteristics: call off the main thread.
     */
    fun getAstroCapabilities(lensId: String? = null): AstroCapabilities?

    /**
     * Every physical lens facing the selected way that Astro can open (ultra wide, main,
     * telephoto, macro), sorted by [AstroLens.zoom]. Reads characteristics: off the main thread.
     */
    fun getAstroLenses(): List<AstroLens>

    /**
     * Starts an Astro interval session (star trails) with [config]. Events arrive on the main
     * thread; exactly one [AstroEvent.Finished] ends every session, including failed starts.
     */
    fun startAstro(config: AstroConfig, onEvent: (AstroEvent) -> Unit)

    /**
     * Video on the bound lens is recorded through Camera2 (CameraX has no recorder profiles for
     * it), so the UI shows the Camera2 recording preview. Known once the camera is ready.
     */
    val videoNeedsCamera2: Boolean get() = false

    /** Ends the running Astro session (keeps the frames already taken). */
    fun stopAstro()

    fun unbind()
}
