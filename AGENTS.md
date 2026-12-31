Start with git status, git fetch origin and git pull --ff-only origin main (skip pull while empty). Preserve working files. Stop and explain any divergence or conflict.
Finish each phase by updating PROGRESS.md and running gradlew.bat testDebugUnitTest assembleDebug. Only after success review the staged changes and check for secrets, then commit and push to origin main. Use scripts/sync-finish.ps1.
Never force push, delete branches, discard changes, publish secrets or change origin. Keep reference documents local.
