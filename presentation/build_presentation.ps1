param(
  [string]$OutputPath = (Join-Path $PSScriptRoot '拾光校园课堂演示.pptx'),
  [string]$PreviewDir = (Join-Path $PSScriptRoot '.preview')
)
$ErrorActionPreference = 'Stop'
$ppt = New-Object -ComObject PowerPoint.Application
$ppt.Visible = -1
$deck = $ppt.Presentations.Add()
$deck.PageSetup.SlideWidth = 960
$deck.PageSetup.SlideHeight = 540

function Rgb([int]$r,[int]$g,[int]$b) { return $r + 256*$g + 65536*$b }
$green=Rgb 22 92 71; $orange=Rgb 242 140 82; $cream=Rgb 245 242 233; $ink=Rgb 31 41 37; $muted=Rgb 104 116 110; $white=Rgb 255 255 255; $pale=Rgb 231 239 234
function Add-Text($slide,[string]$text,[double]$x,[double]$y,[double]$w,[double]$h,[double]$size=20,[int]$color=$ink,[bool]$bold=$false,[int]$align=1) {
  $shape=$slide.Shapes.AddTextbox(1,$x,$y,$w,$h); $shape.TextFrame.TextRange.Text=$text
  $shape.TextFrame.TextRange.Font.NameFarEast='Microsoft YaHei'; $shape.TextFrame.TextRange.Font.Name='Microsoft YaHei'
  $shape.TextFrame.TextRange.Font.Size=$size; $shape.TextFrame.TextRange.Font.Color.RGB=$color
  $shape.TextFrame.TextRange.Font.Bold=if($bold){-1}else{0}; $shape.TextFrame.TextRange.ParagraphFormat.Alignment=$align
  $shape.TextFrame.MarginLeft=0; $shape.TextFrame.MarginRight=0; $shape.TextFrame.MarginTop=0; $shape.TextFrame.MarginBottom=0
  return $shape
}
function Add-Box($slide,[double]$x,[double]$y,[double]$w,[double]$h,[int]$fill,[int]$type=1) {
  $shape=$slide.Shapes.AddShape($type,$x,$y,$w,$h); $shape.Fill.ForeColor.RGB=$fill; $shape.Line.Visible=0; return $shape
}
function New-Slide([int]$bg) { $s=$deck.Slides.Add($deck.Slides.Count+1,12); $s.Background.Fill.ForeColor.RGB=$bg; return $s }
function Add-Header($s,[string]$title,[string]$subtitle,[int]$n) {
  Add-Text $s $title 54 38 820 42 27 $ink $true | Out-Null
  if($subtitle){Add-Text $s $subtitle 55 82 800 24 13 $muted $false | Out-Null}
  Add-Box $s 54 116 65 4 $orange | Out-Null
  Add-Text $s ($n.ToString('00')) 890 495 26 18 10 $muted $true 3 | Out-Null
}

$s=New-Slide $cream; Add-Box $s 0 0 18 540 $green | Out-Null
Add-Text $s '拾光校园' 58 72 430 58 40 $green $true | Out-Null
Add-Text $s '校园活动发现与个人计划平台' 60 135 500 42 22 $ink $true | Out-Null
Add-Text $s 'JavaEE 课程大项目课堂演示' 61 198 400 28 15 $muted | Out-Null
Add-Box $s 600 68 255 315 $green 5 | Out-Null
@('发现','报名','计划','持久化') | ForEach-Object -Begin {$i=0} -Process { Add-Text $s $_ 630 (103+$i*65) 195 40 23 $(if($i%2){Rgb 245 189 117}else{$white}) $true 2 | Out-Null; $i++ }
Add-Text $s '成员：请替换为真实姓名与分工' 60 458 500 22 12 $muted | Out-Null; Add-Text $s '01' 890 495 26 18 10 $muted $true 3 | Out-Null

$s=New-Slide $white; Add-Header $s '项目目标与用户流程' '解决活动信息分散和个人计划难管理的问题' 2
$steps=@(@('1','发现活动','搜索、筛选和排序'),@('2','查看详情','时间、地点、主办方'),@('3','加入计划','报名与取消报名'),@('4','持续管理','资料、最近浏览、日历'))
for($i=0;$i -lt 4;$i++){ $x=54+$i*220; Add-Text $s $steps[$i][0] $x 168 38 40 21 $orange $true 2|Out-Null;Add-Text $s $steps[$i][1] $x 222 180 30 18 $ink $true|Out-Null;Add-Text $s $steps[$i][2] $x 260 180 50 13 $muted|Out-Null;if($i -lt 3){Add-Text $s '→' ($x+183) 214 30 35 20 $green $true 2|Out-Null}}
Add-Text $s '验收重点' 54 370 150 30 18 $green $true|Out-Null;Add-Text $s '主要操作能够实际运行，报名和资料在刷新页面、重启后端后仍可查询。' 54 408 800 48 16 $ink|Out-Null

$s=New-Slide $cream; Add-Header $s '系统功能' '最低要求与扩展功能均纳入演示闭环' 3
$items=@(@('活动发现','关键词搜索、类别和状态筛选、热门排序'),@('报名管理','报名、取消、名额校验、跨页面同步'),@('个人中心','资料编辑、最近浏览、个人统计'),@('扩展功能','月历视图、热门统计、兴趣推荐'))
for($i=0;$i -lt 4;$i++){$y=155+$i*74;Add-Text $s (($i+1).ToString('00')) 62 $y 44 30 15 $orange $true|Out-Null;Add-Text $s $items[$i][0] 122 $y 170 30 18 $green $true|Out-Null;Add-Text $s $items[$i][1] 300 $y 570 30 15 $ink|Out-Null}

$s=New-Slide $white; Add-Header $s '技术架构' 'Vue 通过 REST API 调用 Spring Boot，业务数据保存到 MySQL' 4
$nodes=@(@('Vue 3','页面与组件'),@('Axios','HTTP JSON'),@('Spring Boot','控制器与服务'),@('MySQL','持久化数据'))
for($i=0;$i -lt 4;$i++){$x=60+$i*220;$fill=if($i%2){$pale}else{$green};$tc=if($i%2){$green}else{$white};Add-Box $s $x 188 165 100 $fill 5|Out-Null;Add-Text $s $nodes[$i][0] ($x+8) 204 149 30 18 $tc $true 2|Out-Null;Add-Text $s $nodes[$i][1] ($x+8) 242 149 25 12 $(if($i%2){$muted}else{Rgb 221 234 229}) $false 2|Out-Null;if($i -lt 3){Add-Text $s '→' ($x+173) 220 38 32 20 $orange $true 2|Out-Null}}
Add-Text $s 'Vue Router 管理页面导航' 60 350 270 28 14 $ink|Out-Null;Add-Text $s 'Spring Data JPA 管理数据访问' 350 350 300 28 14 $ink|Out-Null;Add-Text $s 'BCrypt 保存密码哈希' 690 350 220 28 14 $ink|Out-Null
Add-Text $s '开发与测试' 60 425 140 26 15 $green $true|Out-Null;Add-Text $s 'Vite 生产构建通过，Spring Boot 集成测试通过。' 210 425 600 26 15 $ink|Out-Null

$s=New-Slide $cream; Add-Header $s '数据库设计' '主外键与唯一约束保证关系完整和避免重复报名' 5
$cols=@(@('users','账号与个人资料',"id  username`npassword_hash"),@('activities','活动基础信息',"id  title  category`nstart_time"),@('user_activity','用户报名关系',"user_id  activity_id`njoined_at"),@('recent_views','最近浏览记录',"user_id  activity_id`nviewed_at"))
for($i=0;$i -lt 4;$i++){$x=54+$i*225;Add-Text $s $cols[$i][0] $x 170 190 30 18 $green $true|Out-Null;Add-Box $s $x 207 188 3 $orange|Out-Null;Add-Text $s $cols[$i][1] $x 225 190 28 14 $ink $true|Out-Null;Add-Text $s $cols[$i][2] $x 264 190 62 12 $muted|Out-Null}
Add-Text $s '约束' 54 385 80 28 16 $green $true|Out-Null;Add-Text $s '关系表对 user_id + activity_id 建立唯一约束，外键删除采用级联策略。' 135 385 720 44 15 $ink|Out-Null

$s=New-Slide $white; Add-Header $s '核心交互实现' '操作结果由后端响应驱动，前端同步更新状态' 6
$flow=@(@('用户点击报名','POST /activities/{id}/join'),@('服务层校验','登录、状态、名额、重复报名'),@('写入关系表','保存 user_activity'),@('页面刷新','首页、详情、我的活动一致'))
for($i=0;$i -lt 4;$i++){$y=150+$i*72;Add-Box $s 62 $y 10 42 $(if($i -eq 2){$orange}else{$green})|Out-Null;Add-Text $s $flow[$i][0] 90 $y 220 40 17 $ink $true|Out-Null;Add-Text $s $flow[$i][1] 330 $y 520 40 14 $muted|Out-Null}
Add-Text $s '异常处理' 62 454 100 24 14 $green $true|Out-Null;Add-Text $s '统一返回明确消息，页面展示加载、成功、失败和空状态。' 170 454 650 24 14 $ink|Out-Null

$s=New-Slide $cream; Add-Header $s '扩展功能' '推荐逻辑优先匹配用户报名较多的活动类别' 7
$ext=@(@('最近浏览','查看详情时更新时间，个人中心展示最近六条。'),@('兴趣推荐','优先推荐同类且尚未报名的近期活动。'),@('活动日历','按月份和日期展示活动分布。'),@('热门排序','按报名人数动态排序。'))
for($i=0;$i -lt 4;$i++){$x=55+$i*225;Add-Text $s $ext[$i][0] $x 185 195 34 20 $green $true|Out-Null;Add-Text $s $ext[$i][1] $x 235 190 88 14 $muted|Out-Null}
Add-Box $s 55 376 850 3 $orange|Out-Null;Add-Text $s '这些扩展沿用现有 API 和数据模型，不影响基础功能的清晰度。' 55 406 800 36 16 $ink|Out-Null

$s=New-Slide $white; Add-Box $s 0 0 960 540 $green|Out-Null; Add-Text $s '演示顺序' 54 42 400 45 28 $white $true|Out-Null;Add-Box $s 54 100 65 4 $orange|Out-Null
$demo=@('登录 demo / 123456','首页搜索与筛选','详情页报名','我的活动取消报名','个人资料保存后刷新','最近浏览、推荐与日历')
for($i=0;$i -lt 6;$i++){$col=[math]::Floor($i/3);$row=$i%3;$x=62+$col*430;$y=150+$row*76;Add-Text $s (($i+1).ToString()) $x $y 34 34 16 (Rgb 245 189 117) $true 2|Out-Null;Add-Text $s $demo[$i] ($x+48) $y 350 34 17 $white $true|Out-Null}
Add-Text $s '请在提交前替换成员信息，并确保现场 MySQL、后端和前端均已启动。' 62 455 780 35 14 (Rgb 221 234 229)|Out-Null;Add-Text $s '08' 890 495 26 18 10 (Rgb 221 234 229) $true 3|Out-Null

if(Test-Path -LiteralPath $OutputPath){Remove-Item -LiteralPath $OutputPath -Force}
$deck.SaveAs($OutputPath,24)
if(Test-Path -LiteralPath $PreviewDir){Remove-Item -LiteralPath $PreviewDir -Recurse -Force}
New-Item -ItemType Directory -Path $PreviewDir | Out-Null
$deck.Export($PreviewDir,'PNG',1280,720)
try {$deck.Close()} catch {}
try {$ppt.Quit()} catch {}
try {[void][System.Runtime.InteropServices.Marshal]::FinalReleaseComObject($deck)} catch {}
try {[void][System.Runtime.InteropServices.Marshal]::FinalReleaseComObject($ppt)} catch {}
Write-Output $OutputPath
