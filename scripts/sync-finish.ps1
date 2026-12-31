param([Parameter(Mandatory)][string]$Message)
. "$PSScriptRoot/sync-start.ps1"
if (Test-Path "$env:ProgramFiles/Android/Android Studio/jbr") { $env:JAVA_HOME="$env:ProgramFiles/Android/Android Studio/jbr" }
& .\gradlew.bat testDebugUnitTest assembleDebug
if ($LASTEXITCODE) { throw 'Build failed' }
Invoke-CheckedGit add -- .gitignore AGENTS.md SETUP.md PROGRESS.md scripts app/.gitignore app/src app/build.gradle.kts gradle gradlew gradlew.bat settings.gradle.kts build.gradle.kts gradle.properties
$names=Invoke-CheckedGit diff --cached --name-only
if ($names -match '(?i)(secrets|local.properties|\.env|\.jks|\.keystore|\.pem|google-services.json|\.p12)') { throw 'Sensitive path' }
git grep --cached -IlE '(BEGIN .*PRIVATE KEY|gh[pousr]_[[:alnum:]]{20}|AIza[[:alnum:]_-]{30}|(password|token|api_key)[[:space:]]*=[[:space:]]*["''][^"'']{8})' -- . ':!scripts/sync-finish.ps1'
if ($LASTEXITCODE -ne 1) { throw 'Secret check failed' }
Invoke-CheckedGit diff --cached --stat
Invoke-CheckedGit commit -m $Message
Invoke-CheckedGit push -u origin main


