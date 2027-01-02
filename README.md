# 经纬 Atlas · 多站点广告精准投放生态圈

用户在原野商店浏览相机后，为什么会在两家媒体看到摄影广告？本项目用四个独立站点演示从浏览、兴趣匹配、广告竞价到曝光与点击结算的全过程。

## 在线演示

| 网站 | 功能 |
| --- | --- |
| [原野商店](https://47.250.198.240/atlas/shop/) | 浏览商品、管理商品、提交广告 |
| [经纬广告](https://47.250.198.240/atlas/platform/) | 审核广告、管理会员与兴趣档案、查询结算 |
| [航线日报](https://47.250.198.240/atlas/news/) | 新闻阅读与广告展示 |
| [小岛社区](https://47.250.198.240/atlas/feed/) | 图文互动与信息流广告 |

在同一浏览器打开商店，先看相机，再进入日报，展开“为什么看到这条广告？”。回到商店浏览耳机，再进入社区，对比两次推荐。点击“换访客”可体验没有历史记录时的推荐。后台密码不在公共仓库分发。

## 项目结构

仓库已包含数据库、后端和四站前端，可在本地构建运行。

| 模块 | 职责 | 本次发布 |
| --- | --- | --- |
| [db/](db/) | PostgreSQL 建库、权限隔离、示例数据、向量检索与对账查询 | 已包含 |
| [backend/advertise-recommendation/](backend/advertise-recommendation/) | Java 17、Spring Boot、JWT、推荐与计费服务 | 已包含 |
| [frontend/](frontend/) | Vue 3、Vite，分别构建四个站点 | 已包含 |
| tests/、deploy/ | 集成测试、Linux 部署与验收 | 后续公开 |

## 数据库设计

每个站点使用独立数据库和登录角色。站点之间通过 HTTP 交换数据。两个媒体复用表结构定义，各自保存内容和回执。

| 数据库 | 定义 | 主要数据 |
| --- | --- | --- |
| atlas_shop | [shop.sql](db/shop.sql) | 商品、浏览历史 |
| atlas_platform | [platform.sql](db/platform.sql) | 会员、兴趣向量、广告、广告位、投放单、费用流水 |
| atlas_news | [media.sql](db/media.sql)、[news.sql](db/news.sql) | 新闻、互动、回执 |
| atlas_feed | [media.sql](db/media.sql)、[feed.sql](db/feed.sql) | 帖子、互动、回执 |

平台用 pgvector 的六维向量表示摄影、音频、运动、咖啡、户外和腕表兴趣。先用余弦相似度筛选相关广告，再按预期千次展示收益（eCPM）排序。[inspect.sql](db/inspect.sql) 提供只读的竞价复算和账本核对查询。

## 本地初始化

1. 准备 Python 3.9+、PostgreSQL 和 psql，确保服务器已安装匹配版本的 vector 与 pgcrypto 扩展文件。将 psql 加入 PATH。
2. 在仓库根目录运行 `python db/init.py`，按提示输入本机数据库管理员密码。默认连接 127.0.0.1 的 5432 端口，管理员为 postgres。可通过 PGPORT、PGUSER 调整。
3. 脚本会创建四个数据库及专用角色，读取 [catalog.json](db/catalog.json) 初始化商品与广告，并生成本地凭据文件 `.local/config.json`。请妥善保管，不要提交。
4. 在 pgAdmin 连接 atlas_platform，执行 inspect.sql。全新库没有访客历史时，竞价复算结果为空。对账查询正常时返回零行。

## 前端结构与本地启动

[前端源码](frontend/src/)中，`App.vue` 是根组件，`router/index.js` 配置路由，`layouts/` 定义页面布局，`views/` 存放业务页面，`api/request.js` 封装接口请求。静态资源位于 [public/](frontend/public/)，图片来源见 [PHOTOS.md](frontend/PHOTOS.md)。

数据库初始化完成后，在仓库根目录执行以下命令。需要 JDK 17、Maven 3.9 和 Node.js 22（含 npm）。

```sh
cd frontend
npm ci
npm run build
cd ..
mvn -f backend/advertise-recommendation/pom.xml clean install
python run.py
```

启动器为四个 Java 进程分别注入数据库连接参数与站点身份。9410 为广告平台，9411 为商店，9412 为日报，9413 为社区。可用下面的只读请求检查商店 API。

```sh
curl -X POST http://127.0.0.1:9411/api/list -H "Content-Type: application/json" -d "{}"
```

[Java 源码](backend/advertise-recommendation/src/main/java/cn/atlas/)中，Api 负责请求路由和站点间调用，Platform 负责身份验证、会员权限与广告审核，Interests 将文本特征映射到六维向量，Auction 负责余弦筛选、竞价排序与事务计费。详见[算法说明](算法与答辩.md)。

## 体验反馈与处理

**2026-12-31 · 站点辨识与登录**

试用时发现，顶部并排的四个页签容易让人把四个站点当作一个应用中的四个页面，访客切换和会员登录也不易区分。

线上版本现仅在顶部显示本站名称。页脚提供 ATLAS 标识与其余三个产品的链接，点击会在新标签页打开。右上角保留换访客，并新增登录入口，商家进入商店管理，媒体进入对应的广告位提供者登录页。普通访客不需要登录。

验证覆盖四站链接数量、新标签页、原页保留、登录账号预填和 390 像素宽度布局。

**页脚辨识度**

原来的深色横条过窄，产品链接容易被忽略。加高页脚后，左侧保留 ATLAS 标识，右侧在“其他产品”下纵向列出另外三个站点，方便逐项查看。

## 发布记录

- 2027-01-02 · 第三批公开四站 Vue 前端、静态素材与构建配置，补充本地启动步骤。

- 2026-12-31 · 公开 Spring Boot 后端、四站启动脚本和算法说明，记录导航与登录体验反馈。

- 2026-12-30 · 首批公开四站数据模型、初始化脚本、演示数据和只读核验查询。
