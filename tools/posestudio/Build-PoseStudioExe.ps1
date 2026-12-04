# Build the private Windows x64 Studio app image and ZIP from pinned Academy input.
param(
  [Parameter(Mandatory)][string]$Jdk,
  [Parameter(Mandatory)][string]$AcademyZip,
  [Parameter(Mandatory)][string]$InterimManual,
  [Parameter(Mandatory)][string]$OutputDir,
  [string]$RegressionRig
)
$ErrorActionPreference = 'Stop'
$jdkPath = (Resolve-Path -LiteralPath $Jdk).Path
$academy = (Resolve-Path -LiteralPath $AcademyZip).Path
$manual = (Resolve-Path -LiteralPath $InterimManual).Path
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
$output = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputDir)
$academyHash = 'bafade8859b08ffe2ac71eb699698c8a4fb7ddc409f6e5089c5b25c013c11692'
if((Get-FileHash -LiteralPath $academy).Hash -ne $academyHash) {
  throw 'Use the accepted Academy-v25-Learner.zip. Its SHA-256 must match the frozen learner distribution.'
}
if(Test-Path -LiteralPath $output) { throw "Output directory already exists. Choose a new path: $output" }
if(-not (Test-Path -LiteralPath (Join-Path $jdkPath 'bin/jpackage.exe') -PathType Leaf) -or
   -not (Select-String -LiteralPath (Join-Path $jdkPath 'release') -Pattern '^JAVA_VERSION="25(?:[."]|$)' -Quiet) -or
   -not (Select-String -LiteralPath (Join-Path $jdkPath 'release') -Pattern '^OS_ARCH="(?:amd64|x86_64)"' -Quiet)) {
  throw 'Specify a Windows x64 JDK 25 with jpackage and jmods.'
}

$tasks = @('poseStudioJar', 'poseStudioLibs', '--offline', '--no-daemon')
if($RegressionRig) {
  $rig = (Resolve-Path -LiteralPath $RegressionRig).Path
  $tasks += @('poseStudioTest', "-PposeStudioRig=$rig")
}
$previousJavaHome = $env:JAVA_HOME
Push-Location -LiteralPath $root
try {
  $env:JAVA_HOME = $jdkPath
  & .\gradlew.bat @tasks
  if($LASTEXITCODE -ne 0) { throw "Gradle failed (exit $LASTEXITCODE)." }
} finally {
  Pop-Location
  $env:JAVA_HOME = $previousJavaHome
}

New-Item -ItemType Directory -Path $output | Out-Null
$opts = @('-Xmx2g', '--enable-native-access=ALL-UNNAMED', '-Dposestudio.character=kongol',
  '-Dposestudio.home=$ROOTDIR', '-Dposestudio.library=$ROOTDIR/library', '-Duser.home=$ROOTDIR/state',
  '-Dposestudio.rig=$ROOTDIR/library/AI_Models/Kongol/Field/Derivatives/runtime-rig-v3',
  '-Dposestudio.saveDir=$ROOTDIR/state/poses/kongol')
$jargs = @('--type', 'app-image', '--name', 'HD Pose Studio', '--app-version', '0.2',
  '--input', (Join-Path $root 'build/posestudio-input'), '--main-jar', 'posestudio.jar',
  '--main-class', 'legend.game.posestudio.PoseStudioMain', '--dest', $output,
  '--add-modules', 'java.base,java.desktop,java.logging,java.xml,java.prefs,java.naming,jdk.unsupported',
  '--jlink-options', '--strip-debug --no-header-files --no-man-pages --compress zip-6')
foreach($option in $opts) { $jargs += @('--java-options', $option) }
& (Join-Path $jdkPath 'bin/jpackage.exe') @jargs
if($LASTEXITCODE -ne 0) { throw "jpackage failed (exit $LASTEXITCODE)." }

$app = Join-Path $output 'HD Pose Studio'
& (Join-Path $PSScriptRoot 'Set-LauncherUtf8.ps1') -Launcher (Join-Path $app 'HD Pose Studio.exe')
$docs = Join-Path $app 'docs'
New-Item -ItemType Directory -Path $docs | Out-Null
Copy-Item -LiteralPath $manual -Destination (Join-Path $docs 'USER_MANUAL.md')
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'HOW-TO-USE.txt') -Destination $app
Copy-Item -LiteralPath (Join-Path $root 'LICENSE') -Destination $app
[IO.Compression.ZipFile]::ExtractToDirectory($academy, (Join-Path $app 'academy'))
$zip = Join-Path $output 'M3-4B2_FINAL_HD_POSE_STUDIO_WIN64.zip'
[IO.Compression.ZipFile]::CreateFromDirectory($app, $zip, [IO.Compression.CompressionLevel]::Optimal, $true)
Get-Item -LiteralPath $zip | Select-Object FullName, Length
Get-FileHash -LiteralPath $zip -Algorithm SHA256
