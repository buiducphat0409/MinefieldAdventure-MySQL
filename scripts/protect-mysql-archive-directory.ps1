param(
    [Parameter(Mandatory = $true)]
    [string]$Directory
)
$ErrorActionPreference = 'Stop'

# Run with Windows PowerShell under the Windows account that will run the game.
if ($PSVersionTable.PSEdition -ne 'Desktop' -or $env:OS -ne 'Windows_NT') {
    throw 'Run this script with Windows PowerShell 5.1 (powershell.exe).'
}
if (![IO.Path]::IsPathRooted($Directory)) {
    throw 'Supply an absolute local directory.'
}
$path = [IO.Path]::GetFullPath($Directory)
if ($path -notmatch '^[A-Za-z]:\\' -or [IO.Path]::GetPathRoot($path) -eq $path) {
    throw 'Choose a dedicated local directory below a drive root.'
}
if (!(Test-Path -LiteralPath (Split-Path -Parent $path) -PathType Container)) {
    throw 'Create the parent directory first.'
}

$owner = [Security.Principal.WindowsIdentity]::GetCurrent().User
if (Test-Path -LiteralPath $path) {
    $item = Get-Item -LiteralPath $path -Force
    if (!$item.PSIsContainer -or ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw 'The requested path must be a normal directory.'
    }
    if (Get-ChildItem -LiteralPath $path -Force | Select-Object -First 1) {
        throw 'Use a new or empty archive directory. Existing archive ACLs require a separate review.'
    }
    $current = Get-Acl -LiteralPath $path
    if ($current.GetOwner([Security.Principal.SecurityIdentifier]) -ne $owner) {
        throw 'Use the account that owns the directory.'
    }
}

$security = [Security.AccessControl.DirectorySecurity]::new()
$security.SetOwner($owner)
$security.SetAccessRuleProtection($true, $false)
$inherit = [Security.AccessControl.InheritanceFlags]::ContainerInherit -bor [Security.AccessControl.InheritanceFlags]::ObjectInherit
$rule = [Security.AccessControl.FileSystemAccessRule]::new(
    $owner, 'FullControl', $inherit, 'None', 'Allow')
$security.AddAccessRule($rule)
if (Test-Path -LiteralPath $path) {
    Set-Acl -LiteralPath $path -AclObject $security
} else {
    [void][IO.Directory]::CreateDirectory($path, $security)
}

$actual = Get-Acl -LiteralPath $path
$rules = @($actual.GetAccessRules($true, $true, [Security.Principal.SecurityIdentifier]))
if (!$actual.AreAccessRulesProtected -or
    $actual.GetOwner([Security.Principal.SecurityIdentifier]) -ne $owner -or
    $rules.Count -ne 1 -or $rules[0].IdentityReference -ne $owner -or $rules[0].IsInherited -or
    $rules[0].AccessControlType -ne 'Allow' -or $rules[0].InheritanceFlags -ne $inherit) {
    throw 'The resulting directory ACL does not match the owner-only policy.'
}
Write-Output "MYSQL_ARCHIVE_ACL_OK $path"
