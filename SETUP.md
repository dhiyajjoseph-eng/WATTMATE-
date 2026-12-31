# College setup
Install Git for Windows with Credential Manager, Android Studio and SDK 37. Use a private Windows account. Preserve any old college project separately and check it for unpushed work first.
Run in PowerShell in a new parent directory:

    git credential-manager github login --browser
    git clone https://github.com/dhiyajjoseph-eng/WATTMATE-.git WattMateFresh
    cd WattMateFresh
    .\scripts\setup-college.ps1

Open WattMateFresh in Studio and sync. Configure your local Git author and GitHub no-reply email. Copy your reference PDFs into Docs locally. Run scripts/sync-start.ps1 before work. Review changes and run scripts/sync-finish.ps1 -Message "Describe the change" to test, commit and push. These are manual scripts. Sign out of shared computers.
If local scripts are disabled and your computer permits it, run powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\scripts\setup-college.ps1 for that process only.
