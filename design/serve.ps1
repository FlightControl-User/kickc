# Run the design guide with the same Java classes and dependencies as the guide tests.
param(
    [ValidateRange(1, 65535)]
    [int]$Port = 8765,
    [switch]$NoBuild
)

$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
try {
    if (-not $NoBuild) {
        & mvn -pl ':KickC-Compiler' -am '-Dsurefire.failIfNoSpecifiedTests=false' '-Dtest=TestFragmentDesign,TestFragmentDesignServer' '-Dkickc.design=update' '-Djacoco.skip=true' test
        if ($LASTEXITCODE -ne 0) { throw 'The design guide build failed.' }
    }

    Set-Location -LiteralPath 'compiler'
    $report = 'target/surefire-reports/TEST-kickc.fragment.synthesis.graph.TestFragmentDesign.xml'
    if (-not (Test-Path -LiteralPath $report)) { throw 'Run this script without -NoBuild first.' }
    $classpath = (Select-Xml -LiteralPath $report -XPath '//property[@name="surefire.test.class.path"]').Node.value
    if (-not $classpath) { throw 'The Maven test report is missing its Java classpath.' }
    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java' } else { 'java' }
    & $java -cp $classpath kickc.fragment.synthesis.graph.FragmentDesignServer $Port
    if ($LASTEXITCODE -ne 0) { throw 'The local Java server exited with an error.' }
} finally {
    Pop-Location
}
