<#
.SYNOPSIS
Exports a portable Yantu data package from the current computer.

.DESCRIPTION
The package contains a full MySQL dump, uploaded files from the backend upload root,
and frontend public audio assets. Copy the generated zip to another computer and
restore it with scripts/import-data-package.ps1.

.EXAMPLE
.\scripts\export-data-package.ps1 -RootUser root

Prompts for the MySQL root password and writes a zip under transfer/.

.EXAMPLE
.\scripts\export-data-package.ps1 -RootUser root -RootPassword 123456

Exports without prompting for the root password.
#>
param(
  [string]$Mysqldump = "mysqldump",
  [string]$HostName = "localhost",
  [int]$Port = 3306,
  [string]$RootUser = "root",
  [string]$RootPassword,
  [string]$Database = "yantu_assistant_v2",
  [string]$UploadRoot,
  [string]$AudioRoot,
  [string]$OutputDir
)

$ErrorActionPreference = "Stop"

function Resolve-ProjectRoot {
  return (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
}

function Assert-SafeIdentifier {
  param(
    [string]$Value,
    [string]$Name
  )

  if ($Value -notmatch "^[A-Za-z0-9_]+$") {
    throw "$Name can only contain letters, digits, and underscores: $Value"
  }
}

function ConvertTo-PlainText {
  param([securestring]$SecureValue)

  $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($SecureValue)
  try {
    return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
  } finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
  }
}

function Get-DirectorySummary {
  param([string]$Path)

  if (-not (Test-Path $Path)) {
    return [ordered]@{ included = $false; fileCount = 0; totalBytes = 0; source = $Path }
  }

  $summary = Get-ChildItem -LiteralPath $Path -Recurse -File -ErrorAction SilentlyContinue |
    Measure-Object -Property Length -Sum
  $totalBytes = 0
  if ($null -ne $summary.Sum) {
    $totalBytes = [int64]$summary.Sum
  }

  return [ordered]@{
    included = $true
    fileCount = [int]$summary.Count
    totalBytes = $totalBytes
    source = (Resolve-Path $Path).Path
  }
}

function Invoke-Mysqldump {
  param([string]$DumpPath)

  $previousPassword = [Environment]::GetEnvironmentVariable("MYSQL_PWD", "Process")
  try {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $RootPassword, "Process")
    & $Mysqldump `
      "--protocol=tcp" `
      "-h" $HostName `
      "-P" "$Port" `
      "-u" $RootUser `
      "--single-transaction" `
      "--routines" `
      "--triggers" `
      "--events" `
      "--default-character-set=utf8mb4" `
      "--hex-blob" `
      "--result-file=$DumpPath" `
      $Database

    if ($LASTEXITCODE -ne 0) {
      throw "mysqldump exited with code $LASTEXITCODE"
    }
  } finally {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $previousPassword, "Process")
  }
}

function Remove-StagingDirectory {
  param(
    [string]$StagingPath,
    [string]$ParentPath
  )

  if (-not (Test-Path $StagingPath)) {
    return
  }

  $resolvedStaging = [IO.Path]::GetFullPath((Resolve-Path $StagingPath).Path)
  $resolvedParent = [IO.Path]::GetFullPath((Resolve-Path $ParentPath).Path)
  if (-not $resolvedStaging.StartsWith($resolvedParent, [StringComparison]::OrdinalIgnoreCase)) {
    throw "Refusing to remove staging directory outside output directory: $resolvedStaging"
  }

  Remove-Item -LiteralPath $resolvedStaging -Recurse -Force
}

Assert-SafeIdentifier -Value $Database -Name "Database"

$projectRoot = Resolve-ProjectRoot
if (-not $UploadRoot) {
  $UploadRoot = Join-Path $projectRoot "uploads"
}
if (-not $AudioRoot) {
  $AudioRoot = Join-Path $projectRoot "frontend/public/audio"
}
if (-not $OutputDir) {
  $OutputDir = Join-Path $projectRoot "transfer"
}

if (-not $RootPassword) {
  $securePassword = Read-Host "MySQL root password" -AsSecureString
  $RootPassword = ConvertTo-PlainText -SecureValue $securePassword
}

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$staging = Join-Path $OutputDir ".staging-$timestamp"
$packagePath = Join-Path $OutputDir "yantu-data-$timestamp.zip"

try {
  New-Item -ItemType Directory -Force -Path (Join-Path $staging "database") | Out-Null
  $dumpPath = Join-Path $staging "database/$Database.sql"

  Write-Host "Exporting MySQL database '$Database' from $HostName`:$Port ..."
  Invoke-Mysqldump -DumpPath $dumpPath

  $uploadSummary = Get-DirectorySummary -Path $UploadRoot
  if ($uploadSummary.included) {
    Write-Host "Copying uploaded files from $UploadRoot ..."
    Copy-Item -LiteralPath $UploadRoot -Destination (Join-Path $staging "uploads") -Recurse -Force
  } else {
    Write-Host "Upload root not found, skipping: $UploadRoot"
  }

  $audioSummary = Get-DirectorySummary -Path $AudioRoot
  if ($audioSummary.included) {
    Write-Host "Copying frontend audio files from $AudioRoot ..."
    Copy-Item -LiteralPath $AudioRoot -Destination (Join-Path $staging "frontend-public-audio") -Recurse -Force
  } else {
    Write-Host "Audio root not found, skipping: $AudioRoot"
  }

  $manifest = [ordered]@{
    project = "yantu"
    generatedAt = (Get-Date).ToString("o")
    database = $Database
    dump = "database/$Database.sql"
    uploads = $uploadSummary
    audio = $audioSummary
  }
  $manifest | ConvertTo-Json -Depth 5 | Set-Content -Path (Join-Path $staging "manifest.json") -Encoding UTF8

  $items = Get-ChildItem -LiteralPath $staging -Force | Select-Object -ExpandProperty FullName
  Compress-Archive -LiteralPath $items -DestinationPath $packagePath -Force

  Write-Host ""
  Write-Host "Export completed: $packagePath"
  Write-Host "Copy this zip to the other computer, then run:"
  Write-Host ".\scripts\import-data-package.ps1 -PackagePath '$packagePath' -RootUser root -Reset"
} finally {
  Remove-StagingDirectory -StagingPath $staging -ParentPath $OutputDir
}
