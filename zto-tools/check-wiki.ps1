$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$wiki = Join-Path $root 'docs/wiki'
$index = [IO.File]::ReadAllText((Join-Path $wiki 'README.md'))
$pages = @(Get-ChildItem -LiteralPath $wiki -Filter '*.md' -File | Where-Object { $_.BaseName -cnotin 'README', 'log' })
$ids = @{}
$titles = @{}
foreach ($file in $pages) {
    $body = [IO.File]::ReadAllText($file.FullName)
    $title = [regex]::Matches($body, '(?m)^# (.+?)\r?$')
    if ($title.Count -ne 1 -or $titles.ContainsKey($title[0].Groups[1].Value)) {
        throw "$($file.Name) missing or duplicate title"
    }
    $titles[$title[0].Groups[1].Value] = $true
    $fields = @{}
    foreach ($key in 'ID', 'Category', 'Scope', 'Reviewed', 'Implementation', 'Evidence', 'Sources', 'Related', 'Limits', 'Open', 'Currency') {
        $rows = [regex]::Matches($body, "(?m)^- " + $key + ': (\S[^\r\n]*)')
        if ($rows.Count -ne 1) { throw "$($file.Name) requires one $key" }
        $fields[$key] = $rows[0].Groups[1].Value
    }
    $id = $fields.ID
    if ($id -cnotmatch '^[a-z][a-z0-9]*(-[a-z0-9]+)*$' -or $ids.ContainsKey($id) -or $file.BaseName -cne $id) {
        throw "$($file.Name) invalid or duplicate ID $id"
    }
    $ids[$id] = $true
    if (!$index.Contains("]($id.md)")) { throw "$($file.Name) missing from wiki index" }
    if ($fields.Category -cnotin 'product', 'system', 'review' -or
        $fields.Implementation -cnotin 'planned', 'partial', 'implemented', 'unknown' -or
        $fields.Reviewed -cnotmatch '^[a-f0-9]{40}$' -or
        $fields.Currency -cnotmatch '^(current|(stale|superseded) .+)$') { throw "$($file.Name) invalid metadata" }
    if ($fields.Sources -notmatch '\]\(\.\./' -or
        $fields.Related -notmatch '\]\([a-z0-9-]+\.md\)' -or
        ($fields.Evidence -notmatch '\]\(\.\./' -and $fields.Evidence -notmatch '^(NOT RUN|BLOCKED)')) {
        throw "$($file.Name) missing provenance, evidence or relation"
    }
    if ($fields.Currency -ne 'current') { Write-Warning "$id $($fields.Currency)" }
}
if (!$pages.Count) { throw 'Empty wiki' }

Write-Output "Checked $($pages.Count) wiki pages."
