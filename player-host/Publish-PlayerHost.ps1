param(
    [string]$Configuration = "Release",
    [string]$Runtime = "win-x64"
)

$ErrorActionPreference = "Stop"
$Project = Join-Path $PSScriptRoot "SkuaCraft.PlayerHost.csproj"
$Output = Join-Path $PSScriptRoot "publish\$Runtime"

$ProjectRoot = Split-Path -Parent $PSScriptRoot
$MvsSource = Join-Path $ProjectRoot "vendor\MVS\src"
if (-not (Test-Path $MvsSource)) {
    throw "MVS source is missing. Run: git submodule update --init --recursive"
}

$DotNetVersion = (& dotnet --version 2>&1 | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or [string]::IsNullOrWhiteSpace($DotNetVersion)) {
    throw "Could not determine the installed .NET SDK version."
}

$PlayerHostCommit = (& git -C $ProjectRoot log -1 --format=%H -- player-host 2>$null | Out-String).Trim()
$MvsCommit = (& git -C (Join-Path $ProjectRoot "vendor\MVS") rev-parse HEAD 2>$null | Out-String).Trim()
if ([string]::IsNullOrWhiteSpace($PlayerHostCommit) -or [string]::IsNullOrWhiteSpace($MvsCommit)) {
    throw "Could not determine the PlayerHost or MVS source revision for incremental publishing."
}

$ExpectedStamp = "$Configuration|$Runtime|$DotNetVersion|$PlayerHostCommit|$MvsCommit"
$StampPath = Join-Path $Output ".skuacraft-publish-stamp"
$ExpectedOutputs = @(
    (Join-Path $Output "SkuaCraft.PlayerHost.exe"),
    (Join-Path $Output "AdvancedSkills.json"),
    (Join-Path $Output "QuestData.json")
)
$OutputsExist = @($ExpectedOutputs | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf }).Count -eq $ExpectedOutputs.Count
$ExistingStamp = if (Test-Path -LiteralPath $StampPath -PathType Leaf) {
    (Get-Content -LiteralPath $StampPath -Raw).Trim()
}
else {
    $null
}

if ($OutputsExist -and $ExistingStamp -eq $ExpectedStamp) {
    Write-Host "[SKIP] PlayerHost sources and .NET SDK are unchanged; reusing the previous publish." -ForegroundColor Green
    Write-Host "Player host publish output: $Output" -ForegroundColor DarkGray
    return
}

dotnet publish $Project -c $Configuration -r $Runtime --self-contained true -p:PublishSingleFile=true -p:PublishTrimmed=false -o $Output
if ($LASTEXITCODE -ne 0) {
    throw "SkuaCraft Player Host publish failed with exit code $LASTEXITCODE."
}

# Skua resolves these files from AppContext.BaseDirectory at runtime. Keep
# them beside the single-file host instead of relying on bundle content rules.
$SkuaDataDirectory = Join-Path $MvsSource "Skua.App.Avalonia"
foreach ($DataFile in @("AdvancedSkills.json", "QuestData.json")) {
    $SourceFile = Join-Path $SkuaDataDirectory $DataFile
    $DestinationFile = Join-Path $Output $DataFile

    if (-not (Test-Path -LiteralPath $SourceFile -PathType Leaf)) {
        throw "Required Skua data file is missing from the pinned MVS source: $SourceFile"
    }

    Copy-Item -LiteralPath $SourceFile -Destination $DestinationFile -Force

    if (-not (Test-Path -LiteralPath $DestinationFile -PathType Leaf)) {
        throw "Could not publish the required Skua data file: $DestinationFile"
    }

    Write-Host "[OK] Published Skua data file: $DataFile" -ForegroundColor Green
}

[IO.File]::WriteAllText($StampPath, $ExpectedStamp)

Write-Host ""
Write-Host "Player host published to: $Output" -ForegroundColor Green
Write-Host "Copy the published files to: <Minecraft instance>\config\skuacraft\player-host\"
