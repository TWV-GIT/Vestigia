# Android and iOS architecture

Vestigia should be one product in one repository. Day to day, open the repository in Android Studio and run `verifyAndroid`. A Mac is only needed when testing or releasing iOS.

## Where code goes

- **`app/` owns Android:** the existing Compose screens, Room database, photo files and EXIF, osmdroid maps, location service, and permissions. Keep `MainActivity` responsible for navigation and app-wide coordination. Put screen state near the screen that owns it and move existing state out of the activity when working on that feature. Start with ordinary Kotlin state holders; add platform-specific ViewModels only where the lifecycle calls for them.
- **`shared/` owns rules both apps can use:** crop coordinates and find-status transitions are the first two rules. Android already calls this code and the tests run from the shared module. Add code here when it has a concrete second consumer and can be tested without device APIs. Keep database entities, platform permissions, UI framework types, and file access out of the shared rules. Share user-visible behavior and backup/export formats rather than requiring iOS to reproduce Room's internal schema.

## The first shared screen

The local `codex/cross-platform-parity` branch preserves a SwiftUI photo-draft prototype and reusable iOS adapters. Its Android history diverges from the current release history, so port useful pieces selectively onto the current code. Start with `CameraCapturePicker.swift` and `ImageMediaStorageStore.swift` as references for device integrations, and `FindPhotoSaveUseCase.kt` for the shared save contract. Keep the temporary SwiftUI screens as a reference.

Pilot a **Compose Multiplatform photo-review screen** that can review an imported photo, save a find locally, and reopen it after relaunch on both platforms. Reuse Android's existing save path and the iOS prototype's native photo and storage experience where it fits. Camera, photo picker, permissions, and file access remain platform integrations. The pilot succeeds when both apps use the same screen and rules, cancellation creates no draft, and existing Android data still opens unchanged. Use a Mac with Xcode to verify on an iOS simulator and a phone; keep Windows Android checks independent.

Before sharing the rest of the UI, test whether the same zone editor can use native map views on both platforms, including the regional layers that matter to users. Verify screen-locked tracking separately on each operating system. There is no need to migrate every screen or match every platform capability to ship a useful first iOS release.

## Check the shared Kotlin on a Mac

From the repository root on Apple Silicon with Xcode and an iOS simulator installed:

```bash
./gradlew :shared:iosSimulatorArm64Test :shared:assembleSharedReleaseXCFramework
```

This verifies the Kotlin tests and builds the device/simulator framework. It does not run an iOS app; the shared screen pilot is the next integration step.
