param(
  [Parameter(Mandatory=$true)][string]$XmlPath,
  [string]$TextOut
)
# Parse a uiautomator dump XML (UTF-8) into an indented, readable tree.
$raw = [System.IO.File]::ReadAllText($XmlPath, [System.Text.Encoding]::UTF8)
$doc = New-Object System.Xml.XmlDocument
$doc.LoadXml($raw)

$pkgPrefix = 'com.dragon.read.oversea.gp:id/'
$lines = New-Object System.Collections.Generic.List[string]

function Emit([System.Xml.XmlNode]$n, [int]$depth) {
  $pad = ('  ' * $depth)
  $id = ($n.GetAttribute('resource-id')).Replace($pkgPrefix, '')
  $cls = ($n.GetAttribute('class')).Replace('android.widget.', '').Replace('android.view.', '').Replace('androidx.', '')
  $text = $n.GetAttribute('text'); if ($text.Length -gt 50) { $text = $text.Substring(0,50) + '…' }
  $desc = $n.GetAttribute('content-desc'); if ($desc.Length -gt 40) { $desc = $desc.Substring(0,40) + '…' }
  $flags = @()
  if ($n.GetAttribute('clickable') -eq 'true') { $flags += 'click' }
  if ($n.GetAttribute('scrollable') -eq 'true') { $flags += 'scroll' }
  if ($n.GetAttribute('long-clickable') -eq 'true') { $flags += 'longclick' }
  if ($n.GetAttribute('checkable') -eq 'true') { $flags += ('checked=' + $n.GetAttribute('checked')) }
  $line = "$pad$cls id=$id b=$($n.GetAttribute('bounds'))"
  if ($text) { $line += " text=`"$text`"" }
  if ($desc) { $line += " desc=`"$desc`"" }
  if ($flags.Count) { $line += ' {' + ($flags -join ',') + '}' }
  $lines.Add($line)
  foreach ($c in $n.ChildNodes) { if ($c.NodeType -eq 'Element') { Emit $c ($depth + 1) } }
}

Emit $doc.DocumentElement 0
if ($TextOut) { $lines -join "`n" | Out-File -Encoding utf8 $TextOut; "written $($lines.Count) nodes to $TextOut" }
else { $lines -join "`n" }
