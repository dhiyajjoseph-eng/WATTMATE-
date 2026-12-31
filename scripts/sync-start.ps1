$ErrorActionPreference='Stop'
Set-Location "$PSScriptRoot/.."
function Invoke-CheckedGit { & git @args; if ($LASTEXITCODE) { throw "Git failed. Inspect status and resolve before continuing." } }
$remote='https://github.com/dhiyajjoseph-eng/WATTMATE-.git'
if ((git remote get-url origin) -ne $remote -or (git remote get-url --push origin) -ne $remote -or (git branch --show-current) -ne 'main') { throw 'Unexpected origin or branch' }
Invoke-CheckedGit status -sb
Invoke-CheckedGit fetch origin
$heads=Invoke-CheckedGit ls-remote --heads origin
if ($heads) {
 if (!($heads -match 'refs/heads/main$')) { throw 'Remote main missing' }
 Invoke-CheckedGit pull --ff-only origin main
}
