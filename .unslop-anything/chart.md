# Chart

Stack: Kotlin 2.0.21 + Jetpack Compose (BOM 2024.11.00) + Material 3 + OpenGL ES 2.0 (skinview)
Platforms: Android (landscape phone/tablet/foldable, minSdk 24, targetSdk 35)
Visits: on

## Top tasks
1. Launch a configured Minecraft: Java Edition instance (`PLAY` CTA and quick-switch drawer on Home).
2. Add, select, reorder, or remove Minecraft instances (`Instances` rail tab).
3. Sign in with Microsoft or add offline accounts and manage 3D skins and capes (`Account` rail tab).
4. Configure background, accent color, renderer/Vulkan driver, and Java runtime/memory (`Settings` rail tab).

## Users and context
Android players launching Minecraft: Java Edition in landscape on phones, tablets, and foldables via touch or attached controller/keyboard.

## Brand
- Color: User-configurable accent (default `#38BDF8` sky cyan) over deep night-sky surface tokens (`#0B1220` / `#0E1729`) in `Color.kt`, `Theme.kt`, and `colors.xml`.
- Type: System sans-serif hierarchy (`MaterialTheme.typography`) with `tnum` tabular figures on progress/slider readouts.
- Keep: Real-time frosted-glass translucent chrome over live pixel night-sky / custom media backdrop, left navigation rail, and bottom-right 3D `SkinViewer` + `PLAY` cluster.
- Style: none

## Accepted
- Frosted translucent glassmorphic panels & borders: core product aesthetic kept intentionally over opaque Material cards (2026-12-02).

## Off limits
- Core layout silhouette (left navigation rail + right Play/3D skin stage) and game/renderer internals (`game-engine`, `skinview` rendering).
