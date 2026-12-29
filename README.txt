GET THE JAR WITHOUT INSTALLING ANYTHING (GitHub)
  1. Make a free GitHub account, create a new repository, upload everything in this folder
     (including the hidden .github folder).
  2. Open the Actions tab -> "Build mod" -> wait ~3 minutes.
  3. Open the finished run, download the "schemprinter-jar" artifact, unzip it. That's your .jar.

OR BUILD LOCALLY: install JDK 21 + Gradle, run `gradle build`, jar is in build/libs.

INSTALL
  Fabric Loader 0.16.5+, Fabric API 0.105.0+1.21.1, jar in the mods folder, Minecraft 1.21.1.

USE
  In game press B. Drag a .schem file onto the window (or put it in .minecraft/schematics),
  click it, stand at the build's bottom north-west corner, press BUILD.
  Walk around the area; it places blocks from your inventory. Bottom layers first.
  Orientation (stairs/logs/doors) is not preserved. Many servers ban this kind of mod.
