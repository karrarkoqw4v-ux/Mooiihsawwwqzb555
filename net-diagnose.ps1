<#
  net-diagnose.ps1 - READ-ONLY network diagnostic for Windows + Wi-Fi.
  Changes NO settings. Only runs ping / tracert / DNS lookups / netsh show / a speed test.
  Usage (normal PowerShell, no admin needed):
     powershell -ExecutionPolicy Bypass -File .\net-diagnose.ps1
  Optional label to compare runs:  ... -File .\net-diagnose.ps1 -Label before
  Output: report-<Label>-<time>.txt next to the script (paste it back to me).
#>
param([string]$Label = "run")

$ErrorActionPreference = "SilentlyContinue"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$out = Join-Path $PSScriptRoot ("report-{0}-{1}.txt" -f $Label, (Get-Date -Format "yyyyMMdd-HHmmss"))
Start-Transcript -Path $out -Force | Out-Null

function Section($t) { Write-Host ""; Write-Host "===== $t =====" -ForegroundColor Cyan }

function Ping-Stats($target, $count = 40, $timeout = 1000) {
    $p = New-Object System.Net.NetworkInformation.Ping
    $rtts = @(); $lost = 0
    for ($i = 0; $i -lt $count; $i++) {
        try {
            $r = $p.Send($target, $timeout)
            if ($r.Status -eq "Success") { $rtts += $r.RoundtripTime } else { $lost++ }
        } catch { $lost++ }
        Start-Sleep -Milliseconds 200
    }
    if ($rtts.Count -gt 0) {
        $avg = ($rtts | Measure-Object -Average).Average
        $jit = 0
        if ($rtts.Count -gt 1) {
            $d = @(); for ($i = 1; $i -lt $rtts.Count; $i++) { $d += [math]::Abs($rtts[$i] - $rtts[$i-1]) }
            $jit = ($d | Measure-Object -Average).Average
        }
        $mn = ($rtts | Measure-Object -Minimum).Minimum; $mx = ($rtts | Measure-Object -Maximum).Maximum
        "{0,-22} sent={1} loss={2}% min={3}ms avg={4:N1}ms max={5}ms jitter={6:N1}ms" -f $target, $count, [math]::Round(100*$lost/$count,1), $mn, $avg, $mx, $jit
    } else { "{0,-22} sent={1} loss=100% (no reply)" -f $target, $count }
}

Section "System / time"
Get-Date; [Environment]::OSVersion.VersionString

Section "Active adapters and IP configuration"
Get-NetIPConfiguration | Where-Object { $_.NetAdapter.Status -eq "Up" } | ForEach-Object {
    "Adapter : $($_.InterfaceAlias)  ($($_.NetAdapter.InterfaceDescription))"
    "LinkSpeed: $($_.NetAdapter.LinkSpeed)"
    "IPv4    : $($_.IPv4Address.IPAddress)"
    "Gateway : $($_.IPv4DefaultGateway.NextHop)"
    "DNS     : $($_.DNSServer.ServerAddresses -join ', ')"
    ""
}
$gw = (Get-NetRoute -DestinationPrefix "0.0.0.0/0" | Sort-Object RouteMetric | Select-Object -First 1).NextHop
"Default gateway used: $gw"

Section "Wi-Fi: current connection"
netsh wlan show interfaces

Section "Wi-Fi: nearby networks / channels (interference)"
netsh wlan show networks mode=bssid | Select-String -Pattern "^SSID|Signal|Channel|Radio type|BSSID"

Section "Wi-Fi: driver"
netsh wlan show drivers | Select-String -Pattern "Driver|Version|Radio types|Date"

Section "Ping: router (local Wi-Fi quality)"
if ($gw) { Ping-Stats $gw 50 } else { "No gateway found" }

Section "Ping: internet (loss / jitter / latency)"
Ping-Stats "1.1.1.1" 50
Ping-Stats "8.8.8.8" 50
Ping-Stats "google.com" 30

Section "DNS lookup time (ms)"
$dnsServers = @()
$dnsServers += (Get-DnsClientServerAddress -AddressFamily IPv4 | Where-Object { $_.ServerAddresses } | Select-Object -First 1).ServerAddresses
$dnsServers += "1.1.1.1","8.8.8.8"
foreach ($s in ($dnsServers | Select-Object -Unique)) {
    $times = @()
    foreach ($n in "example.com","microsoft.com","wikipedia.org","amazon.com","github.com") {
        $sw = [Diagnostics.Stopwatch]::StartNew()
        $r = Resolve-DnsName -Name $n -Server $s -Type A -DnsOnly -QuickTimeout
        $sw.Stop()
        if ($r) { $times += $sw.ElapsedMilliseconds } else { $times += 9999 }
    }
    "{0,-18} avg={1:N0}ms  values={2}" -f $s, ($times | Measure-Object -Average).Average, ($times -join ",")
}

Section "Route to internet (tracert, 15 hops)"
tracert -d -h 15 -w 1000 1.1.1.1

Section "Speed test (Cloudflare) - download 25 MB, upload 10 MB"
try {
    $wc = New-Object System.Net.WebClient
    $sw = [Diagnostics.Stopwatch]::StartNew()
    $bytes = $wc.DownloadData("https://speed.cloudflare.com/__down?bytes=25000000")
    $sw.Stop()
    "Download: {0:N1} Mbps  ({1} bytes in {2:N1}s)" -f (($bytes.Length*8/1e6)/$sw.Elapsed.TotalSeconds), $bytes.Length, $sw.Elapsed.TotalSeconds
} catch { "Download test failed: $($_.Exception.Message)" }
try {
    $data = New-Object byte[] 10000000
    $sw = [Diagnostics.Stopwatch]::StartNew()
    $null = $wc.UploadData("https://speed.cloudflare.com/__up", "POST", $data)
    $sw.Stop()
    "Upload  : {0:N1} Mbps  ({1:N1}s)" -f (($data.Length*8/1e6)/$sw.Elapsed.TotalSeconds), $sw.Elapsed.TotalSeconds
} catch { "Upload test failed: $($_.Exception.Message)" }

Section "Traffic by process (10-second sample of adapter + connection count)"
$a = Get-NetAdapterStatistics | Where-Object { $_.ReceivedBytes -gt 0 }
Start-Sleep -Seconds 10
$b = Get-NetAdapterStatistics | Where-Object { $_.ReceivedBytes -gt 0 }
foreach ($x in $b) {
    $y = $a | Where-Object Name -eq $x.Name
    if ($y) { "{0,-20} down={1:N2} Mbps up={2:N2} Mbps (background load during sample)" -f $x.Name, (($x.ReceivedBytes-$y.ReceivedBytes)*8/1e7), (($x.SentBytes-$y.SentBytes)*8/1e7) }
}
""
"Top processes by established connections:"
Get-NetTCPConnection -State Established | Group-Object OwningProcess | Sort-Object Count -Descending |
    Select-Object -First 10 | ForEach-Object {
        $pn = (Get-Process -Id $_.Name).ProcessName
        "{0,-30} connections={1}" -f $pn, $_.Count
    }

Section "Adapter error counters"
Get-NetAdapterStatistics | Format-Table Name, ReceivedDiscardedPackets, ReceivedPacketErrors, OutboundDiscardedPackets, OutboundPacketErrors -AutoSize

Section "Power plan / Wi-Fi power saving (read only)"
powercfg /getactivescheme

Stop-Transcript | Out-Null
Write-Host ""
Write-Host "Done. Report saved to: $out" -ForegroundColor Green
