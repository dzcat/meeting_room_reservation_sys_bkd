#requires -Version 7.2
# 后端接口自动化测试（注册/登录、会议室、预定、审核、公告、时间线查询）
# 前置条件：后端已启动、本机有 mysql 命令行并连接到与后端相同的数据库
# 用法：pwsh -File scripts/api-test.ps1 -BaseUrl http://127.0.0.1:8080
# 测试会注册临时用户 apitest_admin / apitest_user，创建“接口测试-”前缀的房间、公告和预定，
# 结束时自动清理；不会删除既有业务数据。

param(
    [string]$BaseUrl = 'http://127.0.0.1:8080',
    [string]$DbUser = 'root',
    [string]$DbPassword = '22100',
    [string]$DbName = 'mrrs'
)

$ErrorActionPreference = 'Stop'
$base = $BaseUrl.TrimEnd('/')
$env:MYSQL_PWD = $DbPassword
$script:pass = 0
$script:fail = 0
$script:results = New-Object System.Collections.Generic.List[object]

function Sql($q) {
    & mysql --user=$DbUser --host=127.0.0.1 --port=3306 --default-character-set=utf8mb4 $DbName -N -B -e $q
}

function Cleanup {
    Sql "DELETE FROM meeting_book WHERE purpose LIKE '接口测试-%'; DELETE FROM notice WHERE title LIKE '接口测试-%'; DELETE FROM meeting_room WHERE room_name LIKE '接口测试-%'; DELETE FROM user_session WHERE user_id IN (SELECT id FROM user WHERE username IN ('apitest_admin','apitest_user')); DELETE FROM user WHERE username IN ('apitest_admin','apitest_user');" | Out-Null
}

function Send($method, $path, $body, $ws) {
    $params = @{ Method = $method; Uri = "$base$path"; SkipHttpErrorCheck = $true; TimeoutSec = 15 }
    if ($null -ne $body) {
        $params['Body'] = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Compress -Depth 6))
        $params['ContentType'] = 'application/json; charset=utf-8'
    }
    if ($null -ne $ws) { $params['WebSession'] = $ws }
    return Invoke-WebRequest @params
}

function Record($group, $name, $ok) {
    if ($ok) { $script:pass++ } else { $script:fail++ }
    $script:results.Add([pscustomobject]@{ Group = $group; Name = $name; Ok = $ok })
    $tag = if ($ok) { 'OK' } else { 'FAIL' }
    Write-Host ("[{0}] [{1}] {2}" -f $tag, $group, $name)
}

function Check($group, $name, $expectedStatus, $response) {
    $ok = ($response.StatusCode -eq $expectedStatus)
    Record $group $name $ok
    if (-not $ok) {
        Write-Host ("    期望 HTTP {0}，实际 {1}，响应: {2}" -f $expectedStatus, $response.StatusCode, $response.Content)
    }
}

function CheckTrue($group, $name, $condition) {
    Record $group $name ([bool]$condition)
}

# 1. 确认后端已启动并清理之前的测试残留
$ready = $false
for ($i = 0; $i -lt 60; $i++) {
    try {
        $probe = Invoke-WebRequest -Uri "$base/api/notices" -SkipHttpErrorCheck -TimeoutSec 2
        if ($probe.StatusCode -eq 200) { $ready = $true; break }
    } catch { }
    Start-Sleep -Milliseconds 500
}
if (-not $ready) { throw "后端未就绪: $base" }
Cleanup

$wsAdmin = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$wsUser = New-Object Microsoft.PowerShell.Commands.WebRequestSession

try {
    # 2. 准备两个临时用户，管理员用 SQL 提升角色
    $r = Send POST '/api/auth/register' @{ username = 'apitest_admin'; password = '123456'; realName = '接口测试管理员' } $null
    if ($r.StatusCode -ne 200) { throw "注册 apitest_admin 失败: $($r.StatusCode) $($r.Content)" }
    $r = Send POST '/api/auth/register' @{ username = 'apitest_user'; password = '123456'; realName = '接口测试用户' } $null
    if ($r.StatusCode -ne 200) { throw "注册 apitest_user 失败: $($r.StatusCode) $($r.Content)" }
    Sql "UPDATE user SET role=1 WHERE username='apitest_admin';" | Out-Null

    # 3. 认证与权限
    $r = Send POST '/api/auth/login' @{ username = 'apitest_admin'; password = '123456' } $wsAdmin
    Check '认证与权限' '管理员登录' 200 $r
    $adminId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send POST '/api/auth/login' @{ username = 'apitest_user'; password = '123456' } $wsUser
    Check '认证与权限' '普通用户登录' 200 $r
    $userId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send POST '/api/auth/register' @{ username = 'apitest_user'; password = '123456'; realName = '重复用户' } $null
    Check '认证与权限' '重复用户名注册被拒' 409 $r
    $r = Send GET '/api/booking/my' $null $null
    Check '认证与权限' '未登录访问受保护接口被拒' 401 $r
    $r = Send POST '/api/admin/rooms/save' @{ roomName = '接口测试-越权房间'; status = 1 } $wsUser
    Check '认证与权限' '普通用户访问管理员接口被拒' 403 $r
    $r = Send GET '/api/auth/me' $null $wsUser
    Check '认证与权限' '查询当前登录用户' 200 $r
    CheckTrue '认证与权限' '当前用户信息正确' (((($r.Content | ConvertFrom-Json).data.username) -eq 'apitest_user'))
    $r = Send PUT '/api/auth/profile' @{ realName = '接口测试用户改'; phone = '13800000000'; email = 'apitest@example.com' } $wsUser
    Check '认证与权限' '修改个人资料' 200 $r
    CheckTrue '认证与权限' '修改后的真实姓名正确' (((($r.Content | ConvertFrom-Json).data.realName) -eq '接口测试用户改'))

    # 4. 会议室管理
    $roomA = @{ roomName = '接口测试-房间A'; capacity = 10; location = '测试楼层'; equipment = '投影仪,麦克风'; status = 1; remark = '接口测试用' }
    $r = Send POST '/api/admin/rooms/save' $roomA $wsAdmin
    Check '会议室' '管理员新增房间A' 200 $r
    $roomAId = [long](($r.Content | ConvertFrom-Json).data.id)
    $roomB = @{ roomName = '接口测试-房间B'; capacity = 4; location = '测试楼层'; equipment = '白板'; status = 1; remark = '接口测试用' }
    $r = Send POST '/api/admin/rooms/save' $roomB $wsAdmin
    Check '会议室' '管理员新增房间B' 200 $r
    $roomBId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send POST '/api/admin/rooms/save' @{ id = $roomAId; roomName = '接口测试-房间A'; capacity = 12; location = '测试楼层'; equipment = '投影仪,麦克风'; status = 1; remark = '接口测试用' } $wsAdmin
    Check '会议室' '管理员编辑房间A' 200 $r
    CheckTrue '会议室' '编辑后容量为12' (((($r.Content | ConvertFrom-Json).data.capacity) -eq 12))
    $r = Send POST '/api/admin/rooms/save' @{ id = $roomBId; roomName = '接口测试-房间B'; capacity = 4; location = '测试楼层'; equipment = '白板'; status = 0; remark = '接口测试用' } $wsAdmin
    Check '会议室' '管理员停用房间B' 200 $r
    $r = Send GET "/api/rooms?roomName=$([uri]::EscapeDataString('接口测试-房间B'))&page=1&size=10" $null $wsUser
    Check '会议室' '普通用户查询会议室列表' 200 $r
    CheckTrue '会议室' '普通用户看不到停用会议室' (((($r.Content | ConvertFrom-Json).data.total) -eq 0))
    $r = Send DELETE "/api/admin/rooms/$roomBId" $null $wsUser
    Check '会议室' '普通用户删除会议室被拒' 403 $r
    $r = Send DELETE "/api/admin/rooms/$roomBId" $null $wsAdmin
    Check '会议室' '管理员删除无预定的房间B' 200 $r
    $r = Send DELETE '/api/admin/rooms/99999999' $null $wsAdmin
    Check '会议室' '删除不存在的会议室' 404 $r

    # 5. 预定申请
    $mainBody = @{ roomId = $roomAId; startTime = '2030-01-01 09:00:00'; endTime = '2030-01-01 10:00:00'; purpose = '接口测试-主预定'; participantNum = 5 }
    $r = Send POST '/api/booking' $mainBody $wsUser
    Check '预定申请' '普通用户提交预定' 200 $r
    $mainId = [long](($r.Content | ConvertFrom-Json).data.id)
    CheckTrue '预定申请' '新提交预定状态为待审核' (((($r.Content | ConvertFrom-Json).data.status) -eq 0))
    $r = Send POST '/api/booking' $mainBody $wsUser
    Check '预定申请' '同会议室同时段重复提交被拒' 409 $r
    $r = Send POST '/api/booking' @{ roomId = $roomAId; startTime = '2030-01-01 10:00:00'; endTime = '2030-01-01 11:00:00'; purpose = '接口测试-相邻时段'; participantNum = 3 } $wsUser
    Check '预定申请' '首尾相接的时段不算冲突' 200 $r
    $adjId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send POST "/api/booking/$adjId/cancel" $null $wsUser
    Check '预定申请' '取消尚未开始的本人预定' 200 $r
    $r = Send POST "/api/booking/$adjId/cancel" $null $wsUser
    Check '预定申请' '重复取消被拒' 409 $r
    $r = Send POST '/api/booking' @{ roomId = $roomAId; startTime = '2030-01-01 13:00:00'; endTime = '2030-01-01 12:00:00'; purpose = '接口测试-非法时间' } $wsUser
    Check '预定申请' '结束时间早于开始时间被拒' 400 $r
    $r = Send POST '/api/booking' @{ roomId = $roomAId; startTime = '2020-01-01 09:00:00'; endTime = '2020-01-01 10:00:00'; purpose = '接口测试-过去时间' } $wsUser
    Check '预定申请' '开始时间早于当前时间被拒' 400 $r
    $r = Send POST '/api/booking' @{ roomId = 99999999; startTime = '2030-01-01 14:00:00'; endTime = '2030-01-01 15:00:00'; purpose = '接口测试-无此房间' } $wsUser
    Check '预定申请' '会议室不存在被拒' 400 $r
    $r = Send GET '/api/booking/my?page=1&size=50' $null $wsUser
    Check '预定申请' '普通用户查询我的预定' 200 $r
    $myData = ($r.Content | ConvertFrom-Json).data
    $myIds = @($myData.list | ForEach-Object { [long]$_.id })
    CheckTrue '预定申请' '我的预定包含刚提交的记录' (@($myIds) -contains $mainId)
    $r = Send GET '/api/booking/my?page=1&size=5' $null $wsAdmin
    Check '预定申请' '管理员分页查询全部预定' 200 $r
    CheckTrue '预定申请' '管理员能查到全部预定' (((($r.Content | ConvertFrom-Json).data.total) -ge 1))
    $r = Send POST "/api/booking/$mainId/cancel" $null $wsAdmin
    Check '预定申请' '管理员取消他人预定被拒' 403 $r

    # 6. 预定审核
    $r = Send POST "/api/admin/booking/$mainId/audit" @{ status = 1; auditMsg = '同意' } $wsAdmin
    Check '预定审核' '管理员审核通过' 200 $r
    CheckTrue '预定审核' '通过后状态为1' (((($r.Content | ConvertFrom-Json).data.status) -eq 1))
    $r = Send POST "/api/admin/booking/$mainId/audit" @{ status = 1 } $wsAdmin
    Check '预定审核' '重复审核被拒' 409 $r
    $r = Send POST '/api/booking' @{ roomId = $roomAId; startTime = '2030-01-02 09:00:00'; endTime = '2030-01-02 10:00:00'; purpose = '接口测试-驳回'; participantNum = 3 } $wsUser
    Check '预定审核' '提交待驳回的预定' 200 $r
    $rejectId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send POST "/api/admin/booking/$rejectId/audit" @{ status = 2 } $wsAdmin
    Check '预定审核' '驳回不填理由被拒' 400 $r
    $r = Send POST "/api/admin/booking/$rejectId/audit" @{ status = 2; auditMsg = '时间安排不合适，请改约' } $wsAdmin
    Check '预定审核' '填写理由后驳回成功' 200 $r
    CheckTrue '预定审核' '驳回后状态为2' (((($r.Content | ConvertFrom-Json).data.status) -eq 2))
    Sql "INSERT INTO meeting_book (user_id,room_id,start_time,end_time,purpose,participant_num,status,audit_msg,audit_time,create_time,update_time) VALUES ($userId,$roomAId,'2026-12-20 09:00:00','2026-12-20 10:00:00','接口测试-已过期待审核',3,0,NULL,NULL,'2026-12-19 09:00:00','2026-12-19 09:00:00');" | Out-Null
    $expiredId = [long](Sql "SELECT id FROM meeting_book WHERE purpose='接口测试-已过期待审核' ORDER BY id DESC LIMIT 1;")
    $r = Send POST "/api/admin/booking/$expiredId/audit" @{ status = 1 } $wsAdmin
    Check '预定审核' '通过已结束的预定被拒' 409 $r
    Sql "INSERT INTO meeting_book (user_id,room_id,start_time,end_time,purpose,participant_num,status,audit_msg,audit_time,create_time,update_time) VALUES ($userId,$roomAId,'2030-01-01 09:30:00','2030-01-01 10:30:00','接口测试-冲突审核',3,0,NULL,NULL,'2026-12-27 20:00:00','2026-12-27 20:00:00');" | Out-Null
    $conflictId = [long](Sql "SELECT id FROM meeting_book WHERE purpose='接口测试-冲突审核' ORDER BY id DESC LIMIT 1;")
    $r = Send POST "/api/admin/booking/$conflictId/audit" @{ status = 1 } $wsAdmin
    Check '预定审核' '通过与有效预定冲突的申请被拒' 409 $r

    # 7. 时间线查询
    $schedulePath = "/api/booking/schedule?startTime=$([uri]::EscapeDataString('2030-01-01 00:00:00'))&endTime=$([uri]::EscapeDataString('2030-01-02 00:00:00'))"
    $r = Send GET $schedulePath $null $wsAdmin
    Check '时间线查询' '管理员查询时间范围预定' 200 $r
    $schedule = @((($r.Content | ConvertFrom-Json).data))
    $scheduleIds = @($schedule | ForEach-Object { [long]$_.id })
    CheckTrue '时间线查询' '返回已通过和待审核记录' ((@($scheduleIds) -contains $mainId) -and (@($scheduleIds) -contains $conflictId))
    CheckTrue '时间线查询' '不返回驳回和已取消记录' (@($schedule | Where-Object { $_.status -ne 0 -and $_.status -ne 1 -and $_.status -ne 4 }).Count -eq 0)
    $r = Send GET '/api/booking/schedule' $null $wsAdmin
    Check '时间线查询' '缺少起止时间被拒' 400 $r

    # 8. 公告与公共功能
    $r = Send POST '/api/admin/notices/save' @{ title = '接口测试-公告'; content = '接口测试公告内容'; status = 1 } $wsAdmin
    Check '公告' '管理员新增并发布公告' 200 $r
    $noticeId = [long](($r.Content | ConvertFrom-Json).data.id)
    $r = Send GET '/api/notices?page=1&size=100' $null $null
    Check '公告' '公开公告分页查询' 200 $r
    $publicTitles = @((($r.Content | ConvertFrom-Json).data.list) | ForEach-Object { $_.title })
    CheckTrue '公告' '公开列表包含刚发布的公告' (@($publicTitles) -contains '接口测试-公告')
    $r = Send GET '/api/admin/notices?status=1&page=1&size=100' $null $wsAdmin
    Check '公告' '管理员按状态分页查询' 200 $r
    $adminTitles = @((($r.Content | ConvertFrom-Json).data.list) | ForEach-Object { $_.title })
    CheckTrue '公告' '管理员列表包含已发布公告' (@($adminTitles) -contains '接口测试-公告')
    $r = Send POST '/api/admin/notices/save' @{ title = '接口测试-越权公告'; content = '越权内容'; status = 1 } $wsUser
    Check '公告' '普通用户新增公告被拒' 403 $r
    $r = Send POST '/api/admin/notices/save' @{ id = $noticeId; title = '接口测试-公告'; content = '接口测试公告内容'; status = 0 } $wsAdmin
    Check '公告' '管理员下架公告' 200 $r
    $r = Send GET '/api/notices?page=1&size=100' $null $null
    $publicTitles = @((($r.Content | ConvertFrom-Json).data.list) | ForEach-Object { $_.title })
    CheckTrue '公告' '下架后公开列表不再显示' (-not (@($publicTitles) -contains '接口测试-公告'))
    $r = Send DELETE "/api/admin/notices/$noticeId" $null $wsAdmin
    Check '公告' '管理员删除公告' 200 $r
    $r = Send DELETE "/api/admin/notices/$noticeId" $null $wsAdmin
    Check '公告' '重复删除公告被拒' 404 $r
    $r = Send POST '/api/admin/notices/save' @{ title = ''; content = '内容'; status = 1 } $wsAdmin
    Check '公告' '标题为空被拒' 400 $r

    # 9. 退出登录
    $r = Send POST '/api/auth/logout' $null $wsAdmin
    Check '认证与权限' '退出登录' 200 $r
    $r = Send GET '/api/auth/me' $null $wsAdmin
    Check '认证与权限' '退出后访问当前用户被拒' 401 $r
} finally {
    Cleanup
}

Write-Host ''
Write-Host '=== 分组统计 ==='
$script:results | Group-Object Group | ForEach-Object {
    $passed = @($_.Group | Where-Object { $_.Ok }).Count
    Write-Host ("{0}: 通过 {1} / 共 {2}" -f $_.Name, $passed, $_.Count)
}
Write-Host ("合计: 通过 {0} 项 / 共 {1} 项，失败 {2} 项" -f $script:pass, $script:results.Count, $script:fail)
if ($script:fail -gt 0) { exit 1 }
