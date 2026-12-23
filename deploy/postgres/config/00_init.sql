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
-- 数据库变更约定：
--   1) 新增表或修改表结构时，必须同步更新 blog.sql（全量建表基准）；
--   2) 同时在本目录新增以日期命名的增量 SQL（如 2026-12-23_xxx.sql），
--      仅包含本次增量且保证幂等，供已有数据卷手动升级时按日期顺序执行。
-- =============================================================================

-- 博客系统（blog_* 表 + 示例种子数据）
\i /sql-src/blog.sql
