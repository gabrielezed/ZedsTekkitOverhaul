& (Join-Path $PSScriptRoot 'check-wiki.ps1')
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$checked = 0
$missing = @()
$files = @(Get-ChildItem -LiteralPath (Join-Path $root 'docs') -Filter '*.md' -Recurse -File)
$files += @(Get-ChildItem -LiteralPath $root -Filter '*.md' -File)
foreach ($file in $files) {
    $markdown = [IO.File]::ReadAllText($file.FullName)
    foreach ($match in [regex]::Matches($markdown, '\]\((?<target>[^\s)]+)\)')) {
        $target = $match.Groups['target'].Value
        if ($target -match '^(?:[a-z][a-z0-9+.-]*:|#)') { continue }
        $relative = [Uri]::UnescapeDataString(($target -split '#', 2)[0])
        if (!$relative) { continue }
        $checked++
        if (!(Test-Path -LiteralPath (Join-Path $file.DirectoryName $relative))) {
            $missing += "$($file.FullName.Substring($root.Length + 1)) -> $target"
        }
    }
}
if ($missing.Count -gt 0) { throw "Broken repository links:`n$($missing -join "`n")" }
Write-Output "Checked $checked relative documentation links."

# Backticked repository paths in tracked documentation trees must resolve.
$problems = @()
$paths = 0
foreach ($file in $files) {
    $markdown = [IO.File]::ReadAllText($file.FullName)
    $name = $file.FullName.Substring($root.Length + 1).Replace('\', '/')
    if ($name -notmatch '^(AGENTS\.md|README\.md|PROJECT_VISION\.md|docs/|artwork/)') { continue }
    foreach ($match in [regex]::Matches($markdown, '`(?<path>(?:docs|zto-tools|src/minecraft/zed|artwork)/[^`\s]+)`')) {
        $path = $match.Groups['path'].Value
        if ($path -match '^(?<p>.+?):\d+(?:,\d+)*$') { $path = $Matches['p'] }
        $path = $path.TrimEnd('/')
        # The owner draft and generated preview directory stay local and untracked by design.
        if ($path -eq 'docs/agents/survival-051-specs.md' -or $path -eq 'artwork/previews') { continue }
        if ($path -match '[\*<>\{\}\|]' -or $path -match '\.\.\.') { continue }
        $paths++
        if (!(Test-Path -LiteralPath (Join-Path $root $path))) {
            $problems += "$name names missing path $path"
        }
    }
}

$budgets = [ordered]@{
    'AGENTS.md' = 1000
    'docs/agents/current-state.md' = 550
    'docs/agents/handoff.md' = 350
    'docs/roadmap/active-milestone.md' = 300
}
foreach ($entry in $budgets.GetEnumerator()) {
    $markdown = [IO.File]::ReadAllText((Join-Path $root $entry.Key))
    $words = ($markdown -split '\s+' | Where-Object { $_ }).Count
    if ($words -gt $entry.Value) {
        $problems += "$($entry.Key) has $words words, over its budget of $($entry.Value). Move history to git or docs/archive."
    }
    if ($markdown -match '\]\([^)]*archive/') { $problems += "$($entry.Key) links into docs/archive" }
}
if ($problems.Count -gt 0) { throw "Stale documentation:`n$($problems -join "`n")" }
Write-Output "Checked $paths repository paths and reading-path budgets."
