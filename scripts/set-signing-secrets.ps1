# One-time: copy the local release signing key into the repo's encrypted GitHub Actions secrets.
# Reads values from the maintainer's machine; prints nothing secret.
$ErrorActionPreference = "Stop"
$repo = "aumohsin99/bayan"
$jks  = "$env:USERPROFILE\.bayan-signing\bayan-release.jks"
$props = Get-Content "$env:USERPROFILE\.gradle\gradle.properties"
function Get-Prop($name) { (($props | Where-Object { $_ -like "$name=*" }) -split '=', 2)[1] }

[Convert]::ToBase64String([IO.File]::ReadAllBytes($jks)) | gh secret set BAYAN_KEYSTORE_BASE64 --repo $repo
Get-Prop "BAYAN_KEYSTORE_PASSWORD" | gh secret set BAYAN_KEYSTORE_PASSWORD --repo $repo
Get-Prop "BAYAN_KEY_PASSWORD"      | gh secret set BAYAN_KEY_PASSWORD      --repo $repo
Get-Prop "BAYAN_KEY_ALIAS"         | gh secret set BAYAN_KEY_ALIAS         --repo $repo
gh secret list --repo $repo
