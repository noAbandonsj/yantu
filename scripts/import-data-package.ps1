<#
.SYNOPSIS
Imports a Yantu data package on another computer.

.DESCRIPTION
Restores a database dump exported by scripts/export-data-package.ps1, then copies
uploaded files and frontend public audio assets into the current project.
The script refuses to import into a non-empty database unless -Reset is provided.

.EXAMPLE
.\scripts\import-data-package.ps1 -PackagePath .\transfer\yantu-data-20260628-001122.zip -RootUser root -Reset

Prompts for the MySQL root password, rebuilds the database, and restores files.

.EXAMPLE
.\scripts\import-data-package.ps1 -PackagePath D:\temp\yantu-data.zip -RootUser root -RootPassword 123456 -Reset

Restores without prompting for the root password.
#>
param(
  [Parameter(Mandatory = $true)]
  [string]$PackagePath,
  [string]$Mysql = "mysql",
  [string]$HostName = "localhost",
  [int]$Port = 3306,
  [string]$RootUser = "root",
  [string]$RootPassword,
  [string]$Database,
  [string]$UploadRoot,
  [string]$AudioRoot,
  [switch]$Reset,
  [switch]$SkipDatabase,
  [switch]$SkipUploads,
  [switch]$SkipAudio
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

function Invoke-Mysql {
  param(
    [string[]]$Arguments,
    [string]$InputText
  )

  $previousPassword = [Environment]::GetEnvironmentVariable("MYSQL_PWD", "Process")
  try {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $RootPassword, "Process")
    if ($InputText) {
      $InputText | & $Mysql @Arguments
    } else {
      & $Mysql @Arguments
    }

    if ($LASTEXITCODE -ne 0) {
      throw "mysql exited with code $LASTEXITCODE"
    }
  } finally {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $previousPassword, "Process")
  }
}

function Invoke-MysqlScalar {
  param([string]$Sql)

  $args = @(
    "--batch",
    "--skip-column-names",
    "--protocol=tcp",
    "-h", $HostName,
    "-P", "$Port",
    "-u", $RootUser,
    "-e", $Sql
  )

  $previousPassword = [Environment]::GetEnvironmentVariable("MYSQL_PWD", "Process")
  try {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $RootPassword, "Process")
    $output = & $Mysql @args
    if ($LASTEXITCODE -ne 0) {
      throw "mysql exited with code $LASTEXITCODE"
    }
    return ($output | Select-Object -First 1)
  } finally {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $previousPassword, "Process")
  }
}

function Import-MysqlDump {
  param([string]$DumpPath)

  $args = @(
    "--protocol=tcp",
    "-h", $HostName,
    "-P", "$Port",
    "-u", $RootUser,
    "--default-character-set=utf8mb4",
    $Database
  )

  $previousPassword = [Environment]::GetEnvironmentVariable("MYSQL_PWD", "Process")
  try {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $RootPassword, "Process")
    $process = Start-Process -FilePath $Mysql -ArgumentList $args -RedirectStandardInput $DumpPath -NoNewWindow -Wait -PassThru
    if ($process.ExitCode -ne 0) {
      throw "mysql import exited with code $($process.ExitCode)"
    }
  } finally {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $previousPassword, "Process")
  }
}

function Copy-DirectoryContents {
  param(
    [string]$Source,
    [string]$Destination
  )

  if (-not (Test-Path $Source)) {
    return
  }

  New-Item -ItemType Directory -Force -Path $Destination | Out-Null
  Get-ChildItem -LiteralPath $Source -Force | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination $Destination -Recurse -Force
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
    throw "Refusing to remove staging directory outside transfer directory: $resolvedStaging"
  }

  Remove-Item -LiteralPath $resolvedStaging -Recurse -Force
}

$projectRoot = Resolve-ProjectRoot
if (-not $UploadRoot) {
  $UploadRoot = Join-Path $projectRoot "uploads"
}
if (-not $AudioRoot) {
  $AudioRoot = Join-Path $projectRoot "frontend/public/audio"
}
if (-not $Database) {
  $Database = "yantu_assistant_v2"
}

Assert-SafeIdentifier -Value $Database -Name "Database"

$resolvedPackage = (Resolve-Path $PackagePath).Path
if (-not $RootPassword -and -not $SkipDatabase) {
  $securePassword = Read-Host "MySQL root password" -AsSecureString
  $RootPassword = ConvertTo-PlainText -SecureValue $securePassword
}

$transferDir = Join-Path $projectRoot "transfer"
New-Item -ItemType Directory -Force -Path $transferDir | Out-Null
$staging = Join-Path $transferDir (".import-" + [Guid]::NewGuid().ToString("N"))

try {
  Expand-Archive -LiteralPath $resolvedPackage -DestinationPath $staging -Force

  $manifestPath = Join-Path $staging "manifest.json"
  $manifest = $null
  if (Test-Path $manifestPath) {
    $manifest = Get-Content -Raw -Encoding UTF8 $manifestPath | ConvertFrom-Json
  }

  $dumpPath = $null
  if ($manifest -and $manifest.dump) {
    $dumpPath = Join-Path $staging ($manifest.dump -replace "/", [IO.Path]::DirectorySeparatorChar)
  } else {
    $dumpPath = Get-ChildItem -LiteralPath $staging -Recurse -Filter "*.sql" | Select-Object -First 1 -ExpandProperty FullName
  }

  if (-not $SkipDatabase) {
    if (-not $dumpPath -or -not (Test-Path $dumpPath)) {
      throw "Database dump not found in package."
    }

    Write-Host "Checking MySQL connection on $HostName`:$Port as $RootUser ..."
    Invoke-MysqlScalar -Sql "SELECT VERSION();" | Out-Null

    if ($Reset) {
      Write-Host "Dropping database '$Database' because -Reset was provided ..."
      Invoke-Mysql -Arguments @("--protocol=tcp", "-h", $HostName, "-P", "$Port", "-u", $RootUser) `
        -InputText "DROP DATABASE IF EXISTS ``$Database``;"
    } else {
      $tableCount = Invoke-MysqlScalar -Sql "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$Database';"
      if ([int]$tableCount -gt 0) {
        throw "Database '$Database' already has $tableCount tables. Re-run with -Reset to rebuild it, or back it up first."
      }
    }

    Write-Host "Creating database '$Database' ..."
    Invoke-Mysql -Arguments @("--protocol=tcp", "-h", $HostName, "-P", "$Port", "-u", $RootUser) `
      -InputText "CREATE DATABASE IF NOT EXISTS ``$Database`` DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_0900_ai_ci;"

    Write-Host "Importing database dump into '$Database' ..."
    Import-MysqlDump -DumpPath $dumpPath
  }

  if (-not $SkipUploads) {
    $uploadsSource = Join-Path $staging "uploads"
    if (Test-Path $uploadsSource) {
      Write-Host "Restoring uploaded files to $UploadRoot ..."
      Copy-DirectoryContents -Source $uploadsSource -Destination $UploadRoot
    } else {
      Write-Host "No uploaded files found in package."
    }
  }

  if (-not $SkipAudio) {
    $audioSource = Join-Path $staging "frontend-public-audio"
    if (Test-Path $audioSource) {
      Write-Host "Restoring frontend audio files to $AudioRoot ..."
      Copy-DirectoryContents -Source $audioSource -Destination $AudioRoot
    } else {
      Write-Host "No audio files found in package."
    }
  }

  Write-Host ""
  Write-Host "Import completed."
  Write-Host "If the frontend is already built for production, run 'npm run build' again so frontend/public/audio is copied into dist/audio."
  Write-Host "Backend datasource override example:"
  Write-Host "`$env:DB_HOST='$HostName'; `$env:DB_PORT='$Port'; `$env:DB_NAME='$Database'"
  Write-Host "`$env:DB_USERNAME='$RootUser'; `$env:DB_PASSWORD='<mysql-password>'"
  Write-Host "`$env:YANTU_UPLOAD_ROOT='$UploadRoot'"
} finally {
  Remove-StagingDirectory -StagingPath $staging -ParentPath $transferDir
}
