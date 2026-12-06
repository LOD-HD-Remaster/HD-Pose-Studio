# Build HD Pose Studio (`v0.2-beta`) on Windows x64

The Studio `v0.2-beta` source projection corresponds to audited Studio projection `51132e62b33d38e1a6666681ccfb89cf44585206` (remediated `68e19c4194153770d7361cfb9defb1ed6c42908b` from qualified base `b2a03d6535051a0c2c6eccd7f95182bcee33db35`). See [SOURCE-README.md](SOURCE-README.md) and [SOURCE-PROJECTION.json](SOURCE-PROJECTION.json).

Use Windows x64 JDK 25 with `jpackage` and `jmods`, PowerShell 7 (for `Build-PoseStudioExe.ps1`), and Gradle 9.1.0. Set `JAVA_HOME` to the chosen JDK. [Gradle distributions](https://gradle.org/releases/) · [Corretto 25 downloads](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html) · [Studio dependency record](distribution-reference/STUDIO_DEPENDENCY_RECORD.json)

```powershell
gradle wrapper --gradle-version 9.1.0
.\gradlew.bat poseStudioJar poseStudioLibs --no-daemon
.\tools\posestudio\Build-PoseStudioExe.ps1 `
  -Jdk 'D:\Java\jdk-25' `
  -AcademyZip 'D:\Downloads\Academy-v25-Learner.zip' `
  -InterimManual '.\distribution-reference\docs\USER_MANUAL.md' `
  -OutputDir 'D:\Studio-Build-Output'
```

To use the exact qualified binaries, download `HD-Pose-Studio-v0.2-beta-win64.zip` and `HD-Pose-Studio-v0.2-beta-live-engine-win64.zip` from **[Releases](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.2-beta)**.
