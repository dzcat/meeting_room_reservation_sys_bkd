#requires -Version 7.2
# 并发安全测试：并发提交同一会议室同一时段、并发审核
# 前置条件：后端已启动、本机有 mysql 命令行并连到后端同一个数据库；本脚本使用现有会议室(id=15)
#           和现有普通用户(id=7、10)构造审核用例，并创建/清理 conc_ 临时用户与“并发测试-%”预定
# 用法：pwsh -File scripts/concurrency-test.ps1 -BaseUrl http://127.0.0.1:8080

param(
    [string]$BaseUrl = 'http://127.0.0.1:8080',
    [string]$DbUser = 'root',
    [string]$DbPassword = '22100',
    [string]$DbName = 'mrrs'
)

$ErrorActionPreference = 'Stop'
$base = $BaseUrl.TrimEnd('/')
$script:fail = 0
$env:MYSQL_PWD = $DbPassword

function Sql($q) { & mysql --user=$DbUser --host=127.0.0.1 --port=3306 --default-character-set=utf8mb4 $DbName -N -B -e $q }
function PostJson($path, $body, $token) {
    $params = @{ Method = 'POST'; Uri = "$base$path"; SkipHttpErrorCheck = $true; TimeoutSec = 20 }
    if ($null -ne $body) {
        $params['Body'] = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Compress -Depth 6))
        $params['ContentType'] = 'application/json; charset=utf-8'
    }
    if ($token) { $params['Headers'] = @{ Cookie = "session_token=$token" } }
    return Invoke-WebRequest @params
}
function Register($username, $realName) {
    $r = PostJson '/api/auth/register' @{ username = $username; password = '123456'; realName = $realName } $null
    if ($r.StatusCode -ne 200) { throw "register $username failed: $($r.StatusCode) $($r.Content)" }
}
function Login($username) {
    $body = @{ username = $username; password = '123456' } | ConvertTo-Json -Compress
    $ws = New-Object Microsoft.PowerShell.Commands.WebRequestSession
    $r = Invoke-WebRequest -Method POST -Uri "$base/api/auth/login" -Body ([Text.Encoding]::UTF8.GetBytes($body)) -ContentType 'application/json; charset=utf-8' -WebSession $ws -SkipHttpErrorCheck
    if ($r.StatusCode -ne 200) { throw "login $username failed: $($r.StatusCode) $($r.Content)" }
    $cookie = $ws.Cookies.GetCookies($base) | Where-Object { $_.Name -eq 'session_token' } | Select-Object -First 1
    if (-not $cookie) { throw "no session cookie for $username" }
    return $cookie.Value
}

$handler = [System.Net.Http.HttpClientHandler]::new()
$client = [System.Net.Http.HttpClient]::new($handler)
$client.Timeout = [TimeSpan]::FromSeconds(60)

function NewHttpRequest([string]$method, [string]$path, $body, [string]$token) {
    $req = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::new($method), "$base$path")
    if ($token) { $req.Headers.TryAddWithoutValidation('Cookie', "session_token=$token") | Out-Null }
    if ($null -ne $body) {
        $json = $body | ConvertTo-Json -Compress -Depth 6
        $req.Content = [System.Net.Http.StringContent]::new($json, [System.Text.Encoding]::UTF8, 'application/json')
    }
    return $req
}

function SendPair($req1, $req2) {
    $t1 = $client.SendAsync($req1)
    $t2 = $client.SendAsync($req2)
    $t1.Wait()
    $t2.Wait()
    $r1 = $t1.Result
    $r2 = $t2.Result
    $s1 = [int]$r1.StatusCode
    $s2 = [int]$r2.StatusCode
    $c1 = $r1.Content.ReadAsStringAsync().Result
    $c2 = $r2.Content.ReadAsStringAsync().Result
    $r1.Dispose()
    $r2.Dispose()
    return @{ Statuses = @($s1, $s2); Bodies = @($c1, $c2) }
}

function CheckStatuses($name, $res, $expected) {
    $actual = @($res.Statuses | Sort-Object)
    $exp = @($expected | Sort-Object)
    $ok = (($actual -join ',') -eq ($exp -join ','))
    if (-not $ok) { $script:fail++ }
    $tag = if ($ok) { 'OK' } else { 'FAIL' }
    Write-Host ("[{0}] {1}: 状态={2} 期望={3}" -f $tag, $name, ($res.Statuses -join ','), ($exp -join ','))
    foreach ($b in $res.Bodies) {
        $short = if ($b.Length -gt 160) { $b.Substring(0, 160) + '...' } else { $b }
        Write-Host ("    " + $short)
    }
}

$ready = $false
for ($i = 0; $i -lt 120; $i++) {
    try {
        $probe = Invoke-WebRequest -Uri "$base/api/notices" -SkipHttpErrorCheck -TimeoutSec 2
        if ($probe.StatusCode -eq 200) { $ready = $true; break }
    } catch { }
    Start-Sleep -Milliseconds 500
}
if (-not $ready) { Write-Host 'backend not ready'; exit 1 }

try {
Sql "DELETE FROM meeting_book WHERE purpose LIKE '并发测试-%'; DELETE FROM user_session WHERE user_id IN (SELECT id FROM user WHERE username IN ('conc_user','conc_admin')); DELETE FROM user WHERE username IN ('conc_user','conc_admin');" | Out-Null
Register 'conc_user' '并发普通用户'
Register 'conc_admin' '并发管理员'
Sql "UPDATE user SET role=1 WHERE username='conc_admin';" | Out-Null
$userToken = Login 'conc_user'
$adminToken = Login 'conc_admin'
Write-Host 'temp users ready'

# 1) 两个并发提交同一会议室同一时段，只能成功一个
$roundPlan = @(
    @{ Start = '2027-01-15 09:00:00'; End = '2027-01-15 10:00:00' },
    @{ Start = '2027-01-15 10:00:00'; End = '2027-01-15 11:00:00' },
    @{ Start = '2027-01-15 11:00:00'; End = '2027-01-15 12:00:00' },
    @{ Start = '2027-01-15 13:00:00'; End = '2027-01-15 14:00:00' },
    @{ Start = '2027-01-15 14:00:00'; End = '2027-01-15 15:00:00' }
)
$round = 0
foreach ($p in $roundPlan) {
    $round++
    $body = @{ roomId = 15; startTime = $p.Start; endTime = $p.End; purpose = '并发测试-提交' }
    $res = SendPair (NewHttpRequest 'POST' '/api/booking' $body $userToken) (NewHttpRequest 'POST' '/api/booking' $body $userToken)
    CheckStatuses "并发提交第 $round 轮" $res @(200, 409)
    $cnt = [int](Sql "SELECT COUNT(*) FROM meeting_book WHERE purpose='并发测试-提交' AND room_id=15 AND start_time='$($p.Start)' AND end_time='$($p.End)';")
    Write-Host ("    该时段实际入库条数: $cnt (期望 1)")
    if ($cnt -ne 1) { $script:fail++ }
}

# 2) 两条时段冲突的待审核预定同时审核通过，只能通过一条
Sql "INSERT INTO meeting_book (user_id,room_id,start_time,end_time,purpose,participant_num,status,audit_msg,audit_time,create_time,update_time) VALUES (7,15,'2027-02-01 10:00:00','2027-02-01 11:00:00','并发测试-审核A',3,0,NULL,NULL,'2026-12-27 16:30:00','2026-12-27 16:30:00'), (10,15,'2027-02-01 10:00:00','2027-02-01 11:00:00','并发测试-审核B',3,0,NULL,NULL,'2026-12-27 16:30:00','2026-12-27 16:30:00');" | Out-Null
$idA = [long](Sql "SELECT id FROM meeting_book WHERE purpose='并发测试-审核A' ORDER BY id DESC LIMIT 1;")
$idB = [long](Sql "SELECT id FROM meeting_book WHERE purpose='并发测试-审核B' ORDER BY id DESC LIMIT 1;")
$res = SendPair (NewHttpRequest 'POST' "/api/admin/booking/$idA/audit" @{ status = 1 } $adminToken) (NewHttpRequest 'POST' "/api/admin/booking/$idB/audit" @{ status = 1 } $adminToken)
CheckStatuses '并发审核两条冲突预定（均被拒绝）' $res @(409, 409)
$passCnt = [int](Sql "SELECT COUNT(*) FROM meeting_book WHERE id IN ($idA,$idB) AND status=1;")
$pendCnt = [int](Sql "SELECT COUNT(*) FROM meeting_book WHERE id IN ($idA,$idB) AND status=0;")
Write-Host ("    审核结果: 通过 $passCnt 条, 仍待审核 $pendCnt 条 (期望 0 / 2，冲突的待审核预定不能被通过)")
if ($passCnt -ne 0 -or $pendCnt -ne 2) { $script:fail++ }

# 3) 同一条待审核预定被两个管理员同时审核通过，只能成功一次
Sql "INSERT INTO meeting_book (user_id,room_id,start_time,end_time,purpose,participant_num,status,audit_msg,audit_time,create_time,update_time) VALUES (7,15,'2027-02-02 10:00:00','2027-02-02 11:00:00','并发测试-同单',3,0,NULL,NULL,'2026-12-27 16:30:00','2026-12-27 16:30:00');" | Out-Null
$idSame = [long](Sql "SELECT id FROM meeting_book WHERE purpose='并发测试-同单' ORDER BY id DESC LIMIT 1;")
$res = SendPair (NewHttpRequest 'POST' "/api/admin/booking/$idSame/audit" @{ status = 1 } $adminToken) (NewHttpRequest 'POST' "/api/admin/booking/$idSame/audit" @{ status = 1 } $adminToken)
CheckStatuses '并发审核同一条预定' $res @(200, 409)
$sameStatus = [int](Sql "SELECT status FROM meeting_book WHERE id=$idSame;")
Write-Host ("    最终状态: $sameStatus (期望 1)")
if ($sameStatus -ne 1) { $script:fail++ }

# 4) 两条不冲突的待审核预定同时审核通过，应都成功
Sql "INSERT INTO meeting_book (user_id,room_id,start_time,end_time,purpose,participant_num,status,audit_msg,audit_time,create_time,update_time) VALUES (7,15,'2027-02-03 09:00:00','2027-02-03 10:00:00','并发测试-不冲突A',3,0,NULL,NULL,'2026-12-27 16:30:00','2026-12-27 16:30:00'), (10,15,'2027-02-03 10:00:00','2027-02-03 11:00:00','并发测试-不冲突B',3,0,NULL,NULL,'2026-12-27 16:30:00','2026-12-27 16:30:00');" | Out-Null
$idC = [long](Sql "SELECT id FROM meeting_book WHERE purpose='并发测试-不冲突A' ORDER BY id DESC LIMIT 1;")
$idD = [long](Sql "SELECT id FROM meeting_book WHERE purpose='并发测试-不冲突B' ORDER BY id DESC LIMIT 1;")
$res = SendPair (NewHttpRequest 'POST' "/api/admin/booking/$idC/audit" @{ status = 1 } $adminToken) (NewHttpRequest 'POST' "/api/admin/booking/$idD/audit" @{ status = 1 } $adminToken)
CheckStatuses '并发审核两条不冲突预定' $res @(200, 200)
$bothPass = [int](Sql "SELECT COUNT(*) FROM meeting_book WHERE id IN ($idC,$idD) AND status=1;")
Write-Host ("    审核结果: 两条均通过=$bothPass (期望 2)")
if ($bothPass -ne 2) { $script:fail++ }

} finally {
    Sql "DELETE FROM meeting_book WHERE purpose LIKE '并发测试-%'; DELETE FROM user_session WHERE user_id IN (SELECT id FROM user WHERE username IN ('conc_user','conc_admin')); DELETE FROM user WHERE username IN ('conc_user','conc_admin');" | Out-Null
}
$left = [int](Sql "SELECT COUNT(*) FROM meeting_book WHERE purpose LIKE '并发测试-%';")
Write-Host ("清理后残留测试预定: $left")
if ($left -ne 0) { $script:fail++ }
Write-Host ("失败数: " + $script:fail)
$client.Dispose()
