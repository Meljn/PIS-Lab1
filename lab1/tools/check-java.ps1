param([switch]$Format)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$cache = Join-Path $PSScriptRoot '.jars'

function Get-ToolJar([string]$Name, [string]$Url, [string]$Sha256) {
    $jar = Join-Path $cache $Name
    if ((Test-Path -LiteralPath $jar -PathType Leaf) -and
            ((Get-FileHash -LiteralPath $jar -Algorithm SHA256).Hash -eq $Sha256)) {
        return $jar
    }

    New-Item -ItemType Directory -Path $cache -Force | Out-Null
    $download = Join-Path $cache ("$Name." + [guid]::NewGuid().ToString('N') + '.download')
    try {
        Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 120 -OutFile $download
        if ((Get-FileHash -LiteralPath $download -Algorithm SHA256).Hash -ne $Sha256) {
            throw "Unexpected SHA-256 for $Name."
        }
        Move-Item -LiteralPath $download -Destination $jar -Force
    } finally {
        if (Test-Path -LiteralPath $download -PathType Leaf) {
            Remove-Item -LiteralPath $download
        }
    }
    return $jar
}

$projectJdk = Join-Path ([Environment]::GetFolderPath('UserProfile')) '.jdks/openjdk-27'
if ($env:JAVA_HOME -and (Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin/javac.exe'))) {
    $java = Join-Path $env:JAVA_HOME 'bin/java.exe'
} elseif (Test-Path -LiteralPath (Join-Path $projectJdk 'bin/javac.exe')) {
    $java = Join-Path $projectJdk 'bin/java.exe'
} else {
    $java = (Get-Command java.exe -ErrorAction Stop).Source
}
$javac = Join-Path (Split-Path -Parent $java) 'javac.exe'
if (-not (Test-Path -LiteralPath $javac -PathType Leaf)) {
    throw 'Set JAVA_HOME to a JDK (Java 21 or later).'
}

$formatter = Get-ToolJar 'google-java-format-2.0.0-all-deps.jar' `
    'https://repo.maven.apache.org/maven2/com/google/googlejavaformat/google-java-format/2.0.0/google-java-format-2.0.0-all-deps.jar' `
    'C78FEB48C549FA7114B7EA11DB3B456808F7B371FFE84E6643A44DD2F9588639'
$checkstyle = Get-ToolJar 'checkstyle-14.5.0-all.jar' `
    'https://github.com/checkstyle/checkstyle/releases/download/checkstyle-14.5.0/checkstyle-14.5.0-all.jar' `
    '7C0244E749B5265B0EE0C5AF17B9EEDFE89CB67224B7B25403953D0FA98F2B01'

$sourceRoots = @((Join-Path $projectRoot 'src'), (Join-Path $projectRoot 'tests'))
$sources = @(Get-ChildItem -LiteralPath $sourceRoots -Filter '*.java' -File -Recurse |
    Select-Object -ExpandProperty FullName)
$formatterOptions = @('--style=aosp', '--skip-reflowing-long-strings')
if ($Format) {
    $formatterOptions += '--replace'
} else {
    $formatterOptions += @('--dry-run', '--set-exit-if-changed')
}
& $java '-Dfile.encoding=UTF-8' -jar $formatter @formatterOptions @sources
if ($LASTEXITCODE -ne 0) {
    throw 'Java formatting check failed. Run tools/check-java.ps1 -Format to apply formatting.'
}

& $java '-Dfile.encoding=UTF-8' -jar $checkstyle -c (Join-Path $PSScriptRoot 'checkstyle.xml') @sourceRoots
if ($LASTEXITCODE -ne 0) {
    throw 'Checkstyle reported violations.'
}

$tempRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath())
$output = Join-Path $tempRoot ('lab2-java-check-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $output | Out-Null
try {
    & $javac -encoding UTF-8 '-Xlint:all' -Werror -cp (Join-Path $projectRoot 'lib/*') -d $output @sources
    if ($LASTEXITCODE -ne 0) {
        throw 'javac reported warnings or errors.'
    }
} finally {
    $resolvedOutput = (Resolve-Path -LiteralPath $output).Path
    if ($resolvedOutput -eq $output -and $resolvedOutput.StartsWith($tempRoot, [StringComparison]::OrdinalIgnoreCase)) {
        Remove-Item -LiteralPath $resolvedOutput -Recurse
    }
}

Write-Output 'Java formatting, Checkstyle and javac checks passed.'
