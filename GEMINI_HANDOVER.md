# PsychoPad handover for Gemini

## Project
PsychoPad is an offline Android SF6 training-room prototype using geometric fighters. Current release is 3.5 S4 Hotfix 1. The signed APK is in apk/.

## Layout
- android/ contains the Java UI, stage, HUD, controller handling and bundled assets.
- native/ contains the C++ simulation and JNI bridge (android.cpp).
- android/assets/ contains 32 version-55 character data files.
- android/res/ contains Android resources.

## Current features
Character selection for both sides, controller rebinding, input history, frame meters, drive gauge and burnout, visual and sound feedback, dummy recording and playback, reversal settings and character presets. WorldCues.java draws Arjun pillar formation and persistence, and Bison mine countdown, warning and burst. Native cue data is emitted by android.cpp.

## Build
The local build used Android SDK platform 35, build tools with aapt2, d8, zipalign and apksigner, JDK 17 and Android NDK r27d. Native libraries were compiled for arm64-v8a and x86_64. The original local build scripts use machine-specific paths and are not included in this snapshot. Recreate a portable build pipeline from the source and dependencies. Use your own signing key for development. The release signing key and passwords are deliberately excluded. Updates to an installed APK require the original signing key.

## Validation
The 3.5 APK was signed and verified with APK v2 and v3 signatures. Emulator tests covered both sides, OD pillar, pillar expiry and state restore, mine planting, blocking, countdown and timed detonation. Early mine detonation through a follow-up remains unverified. No physical-device performance guarantee has been established.

## Suggested next work
1. Reproduce the Android build from this snapshot and document exact dependencies.
2. Verify early mine detonation with the correct follow-up and add regression tests.
3. Test on physical Android hardware with a controller, measuring frame pacing and input latency.
4. Keep runtime assets bundled for offline use. Review redistribution rights for third-party data before further publication.
