# 山海相连 · 东西部资源对接系统

基于课堂提供的用户管理工程改造，供软件工程实训和本机演示使用。前端在同级的 vue-ai，后端在 boot-ai。支持供需发布、关键词匹配、对接意向、沟通、项目跟踪、机构名录与站内通知。没有接入 AI 服务。

## 运行

使用 JDK 17、Maven 3.9、Node.js 22.12 以上和 MySQL 8.0。在本机准备独立空数据库 shanhai（utf8mb4），依次导入 sql/accounts.sql 和 sql/business.sql。为应用创建本地数据库用户并授予该库的 SELECT、INSERT、UPDATE、DELETE 权限。

从仓库根目录在 PowerShell 中执行以下命令。将端口和用户改为自己的 MySQL 配置，密码只在终端输入。

```powershell
cd vue-ai
npm.cmd ci
npm.cmd run build
cd ../boot-ai
$env:DB_PORT='3306'
$env:DB_USER='shanhai'
$env:DB_PASSWORD=[Net.NetworkCredential]::new('',(Read-Host 'MySQL password' -AsSecureString)).Password
mvn.cmd clean package
java -jar target/boot.jar
```

浏览器打开 http://127.0.0.1:8096/ 。开发时可在 vue-ai 目录另行运行 npm run dev，通过 5186 端口访问。后端运行目录的 uploads 保存上传图片。

## 演示

初始化数据均为虚构示例。管理员 admin、资源提供方 supply01、资源需求方 demand01 的本地演示密码均为 Demo@2026。仅限本机使用，勿用于公网部署。

用两个独立浏览器会话分别登录需求方和供应方。需求方在供需匹配中选择“华东门店采购红富士苹果”，向“阿克苏冰糖心苹果”发起申请。双方可以在对接意向中记录沟通，由接收人审批。同意后项目自动进入项目跟踪，双方可以更新进度、确认完成并查看消息。机构名录按已有发布的账号汇总，点选条目可回看供需详情。

匹配得分由同类 50 分、需求关键词覆盖比例乘以 30 后四舍五入、地区相同 20 分组成。数量及交付条件由双方自行核实。
