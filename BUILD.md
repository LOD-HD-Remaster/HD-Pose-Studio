# Build LOD Character Studio (`v0.3.2-beta`) on Windows x64

Use Windows x64 JDK 25 with `jpackage` and `jmods`, PowerShell 7 and Gradle 9.1.0. See [SOURCE-README.md](SOURCE-README.md).

```powershell
gradle wrapper --gradle-version 9.1.0
.\gradlew.bat poseStudioJar poseStudioLibs --no-daemon
.\tools\posestudio\Build-PoseStudioExe.ps1 -Jdk 'D:\Java\jdk-25' -AcademyZip 'D:\Downloads\LOD-Character-Studio-v0.3.2-beta-academy-v26.1-learner.zip' -OutputDir 'D:\Studio-Build-Output'
```

The Academy archive is attached to the [release](https://github.com/LOD-HD-Remaster/HD-Pose-Studio/releases/tag/v0.3.2-beta). The build runs Gradle itself, so run it where the wrapper above was generated. To use the released binaries, download them from the release.
