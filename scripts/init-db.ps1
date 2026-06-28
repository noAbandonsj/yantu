<#
.SYNOPSIS
Initializes the MySQL database for the Yantu Spring Boot + Vue 3 project.

.DESCRIPTION
Creates the yantu_assistant_v2 database from backend/src/main/resources/db/schema.sql.
By default, the script refuses to run when the target database already contains tables.
Use -Reset only after backing up data that should be kept.

.PARAMETER Seed
Imports backend/src/main/resources/db/seed-dev.sql after creating the schema.

.PARAMETER Reset
Drops and recreates the target database before importing the schema.

.PARAMETER CreateAppUser
Creates or updates a least-privilege MySQL user and grants access to the target database.

.EXAMPLE
.\scripts\init-db.ps1 -RootUser root -Seed

Creates the default database and imports development seed data. The script prompts for
the MySQL root password.

.EXAMPLE
.\scripts\init-db.ps1 -RootUser root -RootPassword 123456 -Seed -Reset

Rebuilds the default database and imports development seed data.

.EXAMPLE
.\scripts\init-db.ps1 -RootUser root -Seed -CreateAppUser -AppUser yantu

Creates the database, imports seed data, and prompts for a password for the yantu
application user.
#>
param(
  [string]$Mysql = "mysql",
  [string]$HostName = "localhost",
  [int]$Port = 3306,
  [string]$RootUser = "root",
  [string]$RootPassword,
  [string]$Database = "yantu_assistant_v2",
  [switch]$Seed,
  [switch]$Reset,
  [switch]$CreateAppUser,
  [string]$AppUser = "yantu",
  [string]$AppPassword,
  [string]$AppHost = "localhost"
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
    [string]$InputFile,
    [string]$InputText
  )

  $mysqlArguments = @("--default-character-set=utf8mb4") + $Arguments
  $previousPassword = [Environment]::GetEnvironmentVariable("MYSQL_PWD", "Process")
  try {
    [Environment]::SetEnvironmentVariable("MYSQL_PWD", $RootPassword, "Process")

    if ($InputFile) {
      Get-Content -Raw -Encoding UTF8 $InputFile | & $Mysql @mysqlArguments
    } elseif ($InputText) {
      $InputText | & $Mysql @mysqlArguments
    } else {
      & $Mysql @mysqlArguments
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
    "--default-character-set=utf8mb4",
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

function Quote-MysqlString {
  param([string]$Value)
  return "'" + ($Value -replace "\\", "\\\\" -replace "'", "''") + "'"
}

Assert-SafeIdentifier -Value $Database -Name "Database"
Assert-SafeIdentifier -Value $AppUser -Name "AppUser"

if (-not $RootPassword) {
  $securePassword = Read-Host "MySQL root password" -AsSecureString
  $RootPassword = ConvertTo-PlainText -SecureValue $securePassword
}

if ($CreateAppUser -and -not $AppPassword) {
  $secureAppPassword = Read-Host "Password for MySQL app user '$AppUser'" -AsSecureString
  $AppPassword = ConvertTo-PlainText -SecureValue $secureAppPassword
}

$projectRoot = Resolve-ProjectRoot
$schemaPath = Join-Path $projectRoot "backend/src/main/resources/db/schema.sql"
$seedPath = Join-Path $projectRoot "backend/src/main/resources/db/seed-dev.sql"

if (-not (Test-Path $schemaPath)) {
  throw "Schema file not found: $schemaPath"
}

if ($Seed -and -not (Test-Path $seedPath)) {
  throw "Seed file not found: $seedPath"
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

$schemaSql = Get-Content -Raw -Encoding UTF8 $schemaPath
if ($Database -ne "yantu_assistant_v2") {
  $schemaSql = $schemaSql.Replace("yantu_assistant_v2", $Database)
}

Write-Host "Creating schema '$Database' ..."
Invoke-Mysql -Arguments @("--protocol=tcp", "-h", $HostName, "-P", "$Port", "-u", $RootUser) `
  -InputText $schemaSql

if ($Seed) {
  $seedSql = Get-Content -Raw -Encoding UTF8 $seedPath
  if ($Database -ne "yantu_assistant_v2") {
    $seedSql = $seedSql.Replace("yantu_assistant_v2", $Database)
  }

  Write-Host "Importing development seed data ..."
  Invoke-Mysql -Arguments @("--protocol=tcp", "-h", $HostName, "-P", "$Port", "-u", $RootUser) `
    -InputText $seedSql
}

if ($CreateAppUser) {
  $quotedPassword = Quote-MysqlString -Value $AppPassword
  $quotedAppHost = Quote-MysqlString -Value $AppHost
  $grantSql = @"
CREATE USER IF NOT EXISTS '$AppUser'@$quotedAppHost IDENTIFIED BY $quotedPassword;
ALTER USER '$AppUser'@$quotedAppHost IDENTIFIED BY $quotedPassword;
GRANT SELECT, INSERT, UPDATE, DELETE ON ``$Database``.* TO '$AppUser'@$quotedAppHost;
FLUSH PRIVILEGES;
"@

  Write-Host "Creating or updating MySQL app user '$AppUser'@'$AppHost' ..."
  Invoke-Mysql -Arguments @("--protocol=tcp", "-h", $HostName, "-P", "$Port", "-u", $RootUser) `
    -InputText $grantSql
}

Write-Host ""
Write-Host "Database initialization completed."
Write-Host "Database: $Database"
if ($Seed) {
  Write-Host "Seed accounts: admin/Admin12345, student/Student12345"
}
Write-Host ""
Write-Host "Backend datasource override example:"
Write-Host "`$env:DB_HOST='$HostName'; `$env:DB_PORT='$Port'; `$env:DB_NAME='$Database'"
if ($CreateAppUser) {
  Write-Host "`$env:DB_USERNAME='$AppUser'; `$env:DB_PASSWORD='<app-user-password>'"
} else {
  Write-Host "`$env:DB_USERNAME='$RootUser'; `$env:DB_PASSWORD='<mysql-password>'"
}
