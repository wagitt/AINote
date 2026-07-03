# ========================================
# Local Notes — Windows 开机自启安装
# 管理员权限运行此脚本
# ========================================

$ErrorActionPreference = "Stop"

$TaskName = "LocalNotes"
$JarPath = "$env:USERPROFILE\.local-notes\local-notes.jar"

Write-Host "╔══════════════════════════════════════╗"
Write-Host "║  Local Notes — Auto-Start Installer ║"
Write-Host "╚══════════════════════════════════════╝"
Write-Host ""

# Check if JAR exists
if (-not (Test-Path $JarPath)) {
    Write-Host "[ERROR] JAR not found: $JarPath"
    Write-Host "  Build first: ./gradlew shadowJar"
    Write-Host "  Then copy:   cp build/libs/local-notes.jar $JarPath"
    exit 1
}

# Remove existing task if any
$existing = Get-ScheduledTask -TaskName $TaskName -ErrorAction SilentlyContinue
if ($existing) {
    Write-Host "[INFO] Removing existing scheduled task..."
    Unregister-ScheduledTask -TaskName $TaskName -Confirm:$false
}

# Create scheduled task action
$Action = New-ScheduledTaskAction `
    -Execute "javaw" `
    -Argument "-jar `"$JarPath`""

# Trigger: at user logon
$Trigger = New-ScheduledTaskTrigger -AtLogOn

# Settings
$Settings = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries `
    -StartWhenAvailable `
    -RestartCount 3 `
    -RestartInterval (New-TimeSpan -Minutes 1)

# Register the task
Register-ScheduledTask `
    -TaskName $TaskName `
    -Action $Action `
    -Trigger $Trigger `
    -Settings $Settings `
    -Description "Local Notes Service — 本地笔记服务开机自启" `
    -RunLevel Limited `
    -Force

Write-Host ""
Write-Host "[OK] Scheduled task '$TaskName' created!"
Write-Host "  The service will auto-start when you log in."
Write-Host "  To start now: Start-ScheduledTask -TaskName '$TaskName'"
Write-Host "  To remove:     Unregister-ScheduledTask -TaskName '$TaskName' -Confirm:`$false"
Write-Host ""
Write-Host "View in browser: http://localhost:8088"
