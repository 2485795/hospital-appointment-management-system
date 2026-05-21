# Kills every Java process that the launcher started.
# Use with care — also kills any other Java apps you have running.
Get-Process -Name java -ErrorAction SilentlyContinue | Stop-Process -Force
Write-Host "Stopped all Java processes." -ForegroundColor Yellow
