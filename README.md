# Lino Lab · 林屿实验室

自托管的个人博客与知识空间，保留米白、鼠尾草绿、自然光摄影的品牌视觉。V1.0 重点是日常内容运营，而非仅仅展示界面。

## 快速启动（Docker Compose）

需要安装 Docker 与 Docker Compose v2。Windows PowerShell:

```powershell
git clone https://github.com/jack-oliver-123/lino-tab.git
cd lino-tab
Copy-Item .env.example .env
notepad .env
docker compose up -d --build
docker compose ps
```

Linux/macOS 使用 `cp .env.example .env` 后编辑。将所有 CHANGE_ME 值替换为自己生成的长随机密码，管理员密码至少 16 字符。**不要提交 .env。** 默认本机地址：

- 前台：http://localhost:8080
- 管理后台：http://localhost:8080/admin
- 健康检查：http://localhost:8080/api/health

进入后台使用 .env 中设置的账号与密码。新建文章或导入 Markdown 文件，填写标题、可唯一识别的英文 slug、分类、摘要和标签。上传封面或正文图片，分屏预览，点击保存草稿或发布。发布成功后无需重新部署，页面、搜索、RSS、Sitemap 即时读取数据库。可设置将来发布时间，文章仅在到期后由查询显示，无需定时任务。编辑已有文章并保存草稿会撤下原发布版本；如需保留原文章，先在本地编辑 Markdown 再发布更新。归档支持重新编辑及发布。

默认没有虚构文章或商品，预置四个内容分类。后台可维护知识库、项目、资源导航、产品展示、分类、关于页；产品中心只支持展示和外链，没有订单或支付。Markdown 导入支持基本单行 front matter，不自动打包 Obsidian 本地附件，需通过媒体库补传。

## 架构

| 模块 | 技术 |
|---|---|
| 公开站点 | Astro 5 SSR + TypeScript |
| 管理后台 | Vue 3 + Markdown 编辑、分屏预览（Marked、DOMPurify） |
| 后端 | Java 21 / Spring Boot 3.5 / JdbcTemplate |
| 数据库 | PostgreSQL 16 / Flyway 迁移 |
| 媒体 | MinIO S3 兼容存储，私有桶，服务端读取 |
| 反向代理 | Caddy 2，生产支持 HTTPS |
| 交付 | Docker Compose、持久化命名卷 |

公开页面使用独立 URL 与服务端 HTML，支持标题/摘要/标签筛选、RSS、Sitemap、canonical、响应式与深浅色。收藏仅保存在访问者浏览器。登录使用 12 小时 HttpOnly / SameSite=Strict 的随机会话 Cookie，数据库存储 token 哈希；所有后台写入需要同源自定义请求头，默认没有 CORS，后端对 Slug、状态及图片签名验证。文章编辑使用版本字段避免并发覆盖；Markdown 输出清理危险 HTML。

## 本地开发（不使用容器的代码开发）

JDK 21（完整 JDK）、Maven 3.9+、Node.js 22+、PostgreSQL 和 MinIO。使用 Compose 启动数据库/对象存储时默认仅内部网络，若从宿主机直接运行后端，需要自行配置本地开发端口，勿暴露生产端口。

```sh
cd backend
mvn test
mvn spring-boot:run
# 另开终端，设置 API_BASE=http://localhost:8080
cd frontend
npm ci
npm run dev
npm run check
npm run build
```

后端环境变量见 application.yml 与 compose.yaml。开发环境让 SECURE_COOKIE=false；生产必须使用 true。

## 正式上线

1. 购买域名、准备 Linux Docker 主机。将 DNS 指向服务器，并确保 80/443 能到达 Caddy；设置 HTTP_PORT=80、HTTPS_PORT=443、SITE_ADDRESS=你的域名、SITE_URL=https://你的域名、SECURE_COOKIE=true。
2. 使用唯一强密码，限制服务器 SSH/管理入口，不对公网开放 PostgreSQL 和 MinIO。当前单管理员账号从环境变量读入；若要多人编辑、账号找回、细粒度权限，应另行开发。反代的登录限速基于连接地址的进程内窗口，生产建议接入边缘限速。
3. 定期备份 PostgreSQL（`docker compose exec -T db pg_dump -U lino lino > backup.sql`）以及 media_data 中的对象文件，并在隔离环境演练恢复。不要运行 `docker compose down -v`，它会删除持久卷。
4. 运营前进行实际 HTTPS、数据库、媒体上传、移动端与备份恢复验收；部署不自动完成商业运营所需的备案、税务或支付配置。

## 目录

- backend: REST API、Flyway SQL、后端集成测试
- frontend: SSR 博客、Vue 管理后台、生成的首图素材
- deploy: Caddy 配置
- compose.yaml: 整体部署

## 版本边界

本版本提供文章、媒体与内容管理的核心闭环。支付、购物车、订单交付、多用户会员、评论、邮件订阅、分析统计与全文正文搜索不在本版本范围。建议正式运营后按实际需求迭代。
