param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)
$count = 0
Get-ChildItem (Join-Path $root 'src\main\java') -Filter '*.java' -Recurse | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = $old
    if ($new -match 'MethodsReturnNonnullByDefault|ParametersAreNonnullByDefault') {
        # JSpecify marks reference types non-null by default, including type uses.
        # Preserve existing explicit Nullable annotations for later review.
        $new = [regex]::Replace($new,'(?m)^[ \t]*import\s+(?:net\.minecraft\.MethodsReturnNonnullByDefault|javax\.annotation\.ParametersAreNonnullByDefault);[ \t]*\r?\n','')
        $new = [regex]::Replace($new,'@(?:net\.minecraft\.)?MethodsReturnNonnullByDefault\b','@org.jspecify.annotations.NullMarked')
        if ($new.Contains('@org.jspecify.annotations.NullMarked')) {
            $new = [regex]::Replace($new,'(?m)^[ \t]*@(?:javax\.annotation\.)?ParametersAreNonnullByDefault[ \t]*\r?\n','')
        } else {
            $new = [regex]::Replace($new,'@(?:javax\.annotation\.)?ParametersAreNonnullByDefault\b','@org.jspecify.annotations.NullMarked')
        }
    }
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName,$new,$utf8)
        $count++
    }
}
Write-Host "Updated $count Java files."
Write-Host 'NullMarked is broader than legacy annotations; review nullable fields and generic type uses.'
$sig = Join-Path $root 'port-api-signatures.txt'
if (Test-Path $sig) {
    Write-Host "API signatures: $sig"
    Write-Host "Size: $((Get-Item $sig).Length) bytes"
} else {
    Write-Warning 'API signatures missing. Run migrate-api-round7.ps1 and inspect javap errors.'
}
