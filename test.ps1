param([string]$JdkHome = $env:JAVA_HOME)

$ErrorActionPreference = 'Stop'
$javac = 'javac'
$java = 'java'
if ($JdkHome) {
    $javac = Join-Path $JdkHome 'bin/javac.exe'
    $java = Join-Path $JdkHome 'bin/java.exe'
}

Push-Location $PSScriptRoot
try {
    $domainFolders = @(
        'src/main/java/estantevirtual/model'
        'src/main/java/estantevirtual/repository'
        'src/main/java/estantevirtual/strategy'
        'src/main/java/estantevirtual/service'
    )
    $sources = @(Get-ChildItem -Path $domainFolders -Recurse -Filter '*.java' -File |
        Select-Object -ExpandProperty FullName)
    $tests = @(Get-ChildItem -Path 'src/test/java' -Recurse -Filter '*.java' -File |
        Select-Object -ExpandProperty FullName)

    $output = 'out/test'
    $gson = 'lib/gson-2.15.0.jar'
    if (-not (Test-Path -LiteralPath $gson -PathType Leaf)) {
        throw 'Gson ausente. Consulte as instruções de instalação no README.'
    }
    New-Item -ItemType Directory -Force -Path $output | Out-Null
    & $javac -encoding UTF-8 -cp $gson -d $output @sources @tests
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }

    & $java -ea -cp "$output;$gson" estantevirtual.TestSuite
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
