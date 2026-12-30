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

线上演示已运行。仓库按模块分批公开，当前版本包含数据库层，尚不能从本仓库独立启动整套网站。

| 模块 | 职责 | 本次发布 |
| --- | --- | --- |
| [db/](db/) | PostgreSQL 建库、权限隔离、示例数据、向量检索与对账查询 | 已包含 |
| backend/advertise-recommendation/ | Java 17、Spring Boot、JWT、推荐与计费服务 | 后续公开 |
| frontend/ | Vue 3、Vite，分别构建四个站点 | 后续公开 |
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

## 发布记录

- 2026-12-30 · 首批公开四站数据模型、初始化脚本、演示数据和只读核验查询。
