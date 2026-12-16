param([string]$WorkDirectory = (Join-Path $PSScriptRoot '..\..\magic-lib-26.4-work'))
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path $WorkDirectory).Path
$jar = Join-Path $root 'libs\geckolib-neoforge-26.4-5.6-alpha-1.jar'
if (!(Test-Path $jar)) { throw "Missing GeckoLib: $jar" }
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [IO.Compression.ZipFile]::OpenRead($jar)
try {
    $classes = @{}
    foreach ($entry in $zip.Entries) {
        if ($entry.FullName -match '^com/geckolib/.+\.class$' -and $entry.FullName -notmatch '\$') {
            $fqcn = $entry.FullName.Substring(0, $entry.FullName.Length - 6).Replace('/', '.')
            $name = ($fqcn -split '\.')[-1]
            if (!$classes.ContainsKey($name)) { $classes[$name] = @() }
            $classes[$name] += $fqcn
        }
    }
} finally { $zip.Dispose() }
$unresolved = New-Object 'System.Collections.Generic.HashSet[string]'
$encoding = New-Object System.Text.UTF8Encoding($false)
$count = 0
Get-ChildItem (Join-Path $root 'src\main\java') -Filter '*.java' -Recurse | ForEach-Object {
    $old = [IO.File]::ReadAllText($_.FullName)
    $new = [regex]::Replace($old, '(?m)(\bimport\s+(?:static\s+)?)(software\.bernie\.geckolib\.[\w.]+)(;)', {
        param($m)
        $parts = $m.Groups[2].Value.Split('.')
        for ($i = $parts.Length - 1; $i -ge 3; $i--) {
            $name = $parts[$i]
            if ($classes.ContainsKey($name) -and $classes[$name].Count -eq 1 -and $name -cmatch '^[A-Z]') {
                $suffix = ''
                if ($i -lt $parts.Length - 1) { $suffix = '.' + ($parts[($i+1)..($parts.Length-1)] -join '.') }
                return $m.Groups[1].Value + $classes[$name][0] + $suffix + ';'
            }
        }
        [void]$unresolved.Add($m.Groups[2].Value)
        return $m.Value
    })
    if ($new -cne $old) {
        [IO.File]::WriteAllText($_.FullName, $new, $encoding)
        $count++
        Write-Host "Updated $($_.Name)"
    }
}
Write-Host "Updated $count source files. Unresolved imports (manual API migration required):"
$unresolved | Sort-Object | Write-Output
Write-Host 'Package migration only; method signatures and behavior remain unverified.'
