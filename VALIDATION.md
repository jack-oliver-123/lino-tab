# V1.0 验证记录

- Astro production build：通过。
- Astro 静态类型检查：通过（0 error / 0 warning）。
- Java 21 + Maven Spring Boot 打包：通过。
- Spring Boot / H2 PostgreSQL 兼容模式：通过登录、后台权限、草稿保存、发布、查询、乐观锁、归档和退出的集成测试。
- 独立真实 PostgreSQL 17.12 + Spring Boot + Astro SSR（本机隔离运行）：Flyway 迁移、登录、草稿隐藏、发布、真实文章读取、归档、退出、14 个前台 URL（含 RSS、Sitemap、管理页）HTTP 检查通过；Markdown 脚本未渲染。
- 生产 Compose 采用 PostgreSQL 16；本环境没有 Docker，未完整运行 Compose，MinIO 的二进制下载被上游拒绝，尚未验证实际 S3 上传/读取；图片签名检测有单元测试。
- Vue 管理后台已构建，尚未完成真实浏览器端到端操作验证。公开上线前建议在目标主机按 README 完成冒烟检查、媒体上传、移动端和 HTTPS 检查。
