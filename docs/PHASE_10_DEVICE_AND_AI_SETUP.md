# Phase 10 — Device and AI setup experience

## Goal

Give PHANTOM GHOST a dedicated, discoverable interface for selecting a target
device family and understanding which platform client, AI runtime and modules
are available. This is a shared product concept, not a single universal binary.

## Device choices

- Phone
- Tablet
- Laptop
- Desktop PC
- Other supported device

The selected profile is stored locally. It is a user-selected target profile,
not a substitute for operating-system or hardware detection. The Android client
continues to report its actual Android hardware capabilities independently.

## Interface rules

1. Keep device selection in a dedicated Device & AI Setup screen, reachable
   from Settings.
2. Explain that each platform has its own client and compatible modules.
3. Never imply that an Android APK can install Windows, macOS or Linux software.
4. Show the detected device label, RAM and free storage separately from the
   selected target profile.
5. Clearly distinguish available, installed, planned and unsupported modules.
6. Do not recommend models until runtime compatibility and hardware thresholds
   have been benchmarked on real devices.
7. Preserve the user's current profile, conversations and settings when they
   move to another supported client; cloud synchronization will require a
   separately secured account and explicit memory-sync controls.

## Current implementation in this branch

- Added a dedicated Device & AI Setup screen.
- Added Phone, Tablet, Laptop, Desktop PC and Other device profile choices.
- Persisted the selected profile in app-private SharedPreferences.
- Displayed detected Android hardware separately from the selected profile.
- Added transparent messaging for desktop choices because native desktop
  installers are not part of the current Android client.
- Linked the new screen from Settings without replacing existing navigation.
- Added this branch to the Android CI push trigger.

## Not yet implemented

- Native Windows, macOS and Linux clients/installers.
- Automatic OS/device classification for every platform.
- Downloadable module packages, dependency resolution, signatures and rollback.
- A production multi-model catalogue and benchmark-backed recommendations.
- Cross-device account and encrypted memory synchronization.

## Acceptance checks

- The screen is reachable from Settings and does not break Chat/Memory/Tools/
  Activity/Settings navigation.
- Selecting a device persists after leaving and reopening the screen.
- The detected Android hardware is not overwritten by the selected target.
- Desktop selections do not claim that desktop software has been installed.
- The Android debug build succeeds and the screen is checked on a phone and a
  tablet before the feature is considered accepted.
