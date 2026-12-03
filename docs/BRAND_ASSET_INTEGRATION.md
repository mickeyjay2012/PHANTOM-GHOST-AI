# Brand asset integration status

## Implemented in Android resources

- Central Compose theme: `ui/theme/Theme.kt`.
- Native Android palette: `res/values/colors.xml`.
- Native window theme: `res/values/styles.xml`.
- MainActivity now applies `PhantomGhostTheme`.
- Manifest uses the branded app label and native theme.
- UI colors are centralized around obsidian, electric cyan/blue, restrained purple, and muted text.

## Original logo asset

The exact user-approved logo image is not currently present as a binary file in this repository or in the files available to this implementation session. It must not be redrawn or replaced with an approximate icon and then described as the original.

When the original transparent PNG or SVG is supplied, integrate it into:
- `res/drawable-nodpi/phantom_ghost_logo.png` (in-app emblem / splash artwork).
- Adaptive launcher icon foreground and background resources under `res/mipmap-anydpi-v26/` and `res/drawable/`.
- Density-specific fallback launcher resources if required by the supported Android launchers.

The launcher icon should use the original emblem without wordmark text, preserve its silhouette and proportions, and use an obsidian background. Optimize raster exports for Android while keeping a high-resolution source asset.

## Validation status

The files have been committed, but no Gradle build or device installation has yet confirmed compilation or rendering. The GitHub Actions workflow now installs Android SDK 36 before running the debug build. Treat this milestone as implemented-but-unverified until CI passes and the app is checked on the target phone/tablet.
