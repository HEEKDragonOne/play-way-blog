-- =============================================================================
-- Play-Way 数据库一键初始化（PostgreSQL）
--
-- 本文件位于宿主机 deploy/postgres/config/00_init.sql，由 compose 挂载到 postgres 容器的
-- /docker-entrypoint-initdb.d/00_init.sql，仅在数据目录为空（即首次启动）时自动执行一次；
-- 后续重启不会重复执行。执行数据库为 POSTGRES_DB（由 .env 决定，默认 playway）。
--
-- 通过 \i 引入建表脚本（容器内路径，由 compose 把 deploy/postgres/config/ 挂载到 /sql-src 下）：
--   /sql-src/blog.sql
--
-- 幂等性保证：各脚本只建表和索引，update_time 由应用层自动填充；脚本可重复执行。
-- 增量迁移脚本仍在项目 script/sql/ 下，供已有数据卷手动升级时使用。
-- =============================================================================

-- 博客系统（blog_* 表 + 示例种子数据）
\i /sql-src/blog.sql

