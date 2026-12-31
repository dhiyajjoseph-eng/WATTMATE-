$ErrorActionPreference='Stop'
. "$PSScriptRoot/sync-start.ps1"
$env:JAVA_HOME="$env:ProgramFiles/Android/Android Studio/jbr"
if (!$env:ANDROID_HOME) { $env:ANDROID_HOME="$env:LOCALAPPDATA/Android/Sdk" }
& .\gradlew.bat testDebugUnitTest assembleDebug
if ($LASTEXITCODE) { throw 'Check SDK 37, JDK and Gradle output' }
