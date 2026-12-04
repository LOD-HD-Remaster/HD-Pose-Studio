# Build HD Pose Studio on Windows x64

Use a Windows x64 JDK 25 with `jpackage` and `jmods`, PowerShell 7, and Gradle 9.1.0. Set `JAVA_HOME` to the chosen JDK. The release reference records the exact runtime metadata and component identities. [Gradle distributions](https://gradle.org/releases/) · [Corretto 25 downloads](https://docs.aws.amazon.com/corretto/latest/corretto-25-ug/downloads-list.html) · [Studio dependency record](distribution-reference/STUDIO_DEPENDENCY_RECORD.json)

At the source root, generate the standard wrapper using your verified Gradle installation. Run `poseStudioJar` and `poseStudioLibs` once with dependency access to populate your local Gradle cache. The accepted packaging script subsequently runs Gradle offline and checks the frozen Academy ZIP before packaging.

```powershell
gradle wrapper --gradle-version 9.1.0
.\gradlew.bat poseStudioJar poseStudioLibs --no-daemon
.\tools\posestudio\Build-PoseStudioExe.ps1 `
  -Jdk 'D:\Java\jdk-25' `
  -AcademyZip 'D:\Downloads\Academy-v25-Learner.zip' `
  -InterimManual '.\distribution-reference\docs\USER_MANUAL.md' `
  -OutputDir 'D:\Studio-Build-Output'
```

Choose a new output directory. The application image uses the starter asset layout documented in the [Studio first steps](https://github.com/LOD-HD-Remaster/LOD-HD-Documentation/blob/main/STUDIO_FIRST_STEPS.md). Use the accepted Windows ZIP when you need the exact locally qualified binary. This source handover was verified statically and clean-system build reproduction remains unverified.
