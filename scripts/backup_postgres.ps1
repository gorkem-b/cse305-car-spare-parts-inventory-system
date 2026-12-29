# Student: Görkem Bozkaya | Student ID: 251805044 | Course: CSE305 Software Engineering - Sprint #3
# Author: Görkem Bozkaya - 251805044
# File: backup_postgres.ps1 - Automated & scheduled PostgreSQL 15 database backup utility (EN-01 / TSK-307)

param(
    [string]$ContainerName = "spareparts_postgres",
    [string]$DatabaseName = "spareparts_db",
    [string]$DatabaseUser = "postgres",
    [string]$BackupDirectory = "",
    [int]$RetentionDays = 14,
    [switch]$RegisterDailyTask
)

$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($BackupDirectory)) {
    $BackupDirectory = Join-Path $RepoRoot "backups"
}

if (-not (Test-Path $BackupDirectory)) {
    New-Item -ItemType Directory -Path $BackupDirectory -Force | Out-Null
}

if ($RegisterDailyTask) {
    $TaskName = "CSE305_SparePartsInventory_DailyPgBackup"
    $Action = New-ScheduledTaskAction -Execute "powershell.exe" `
        -Argument "-NoProfile -ExecutionPolicy Bypass -File `"$PSCommandPath`""
    $Trigger = New-ScheduledTaskTrigger -Daily -At "02:00AM"
    Register-ScheduledTask -TaskName $TaskName -Action $Action -Trigger $Trigger `
        -Description "Daily automated PostgreSQL 15 backup for Car Spare Parts Inventory Control System (EN-01)" `
        -Force | Out-Null
    Write-Host "REGISTERED_SCHEDULED_TASK=$TaskName (Daily at 02:00 AM)"
}

$Timestamp = Get-Date -Format "yyyyMMdd_HHmmss"
$SqlDumpPath = Join-Path $BackupDirectory "${DatabaseName}_backup_${Timestamp}.sql"
$ZipArchivePath = "${SqlDumpPath}.zip"

$DumpOutput = docker exec $ContainerName pg_dump -U $DatabaseUser -d $DatabaseName --clean --if-exists --no-owner
if ($LASTEXITCODE -ne 0 -or -not $DumpOutput) {
    throw "pg_dump failed for container '$ContainerName' and database '$DatabaseName'."
}

[System.IO.File]::WriteAllLines($SqlDumpPath, $DumpOutput, (New-Object System.Text.UTF8Encoding($false)))
Compress-Archive -Path $SqlDumpPath -DestinationPath $ZipArchivePath -CompressionLevel Optimal -Force
Remove-Item $SqlDumpPath -Force

# Prune backups older than RetentionDays
$Cutoff = (Get-Date).AddDays(-$RetentionDays)
Get-ChildItem -Path $BackupDirectory -Filter "*.sql.zip" |
    Where-Object { $_.LastWriteTime -lt $Cutoff } |
    Remove-Item -Force

$SizeKb = [Math]::Round(((Get-Item $ZipArchivePath).Length / 1KB), 2)
Write-Host "BACKUP_CREATED=$ZipArchivePath (${SizeKb} KB)"
