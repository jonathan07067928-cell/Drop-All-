# Auto Anchor (Fabric, MC 26.1.2, client-side)

Hold a Respawn Anchor and right-click a block:
place anchor -> select Glowstone -> charge -> select hotbar slot 9 -> detonate.

Requirements: Glowstone in hotbar, slot 9 must NOT hold Glowstone. Overworld/End only
(anchors don't explode in the Nether).

Build: push to GitHub; the included Actions workflow (JDK 25, Gradle 9.2.1) builds the jar
and uploads it as an artifact. Or locally: `gradle build` -> build/libs/auto-anchor-1.0.0.jar
