# 本地数据库启动说明

## 前置要求

- 已安装 Docker Desktop 并启动

## 启动 MySQL 与 Redis

```bash
docker compose -f deploy/docker-compose.db.yml up -d
```

查看容器状态:

```bash
docker ps
```

应看到 `ops-mysql` 和 `ops-redis` 两个容器。

## 查看日志

```bash
docker logs ops-mysql
docker logs ops-redis
```

## 停止 / 重启

```bash
docker compose -f deploy/docker-compose.db.yml stop
docker compose -f deploy/docker-compose.db.yml start
```

## 连接信息

| 项 | 值 |
| --- | --- |
| MySQL 地址 | localhost:3306 |
| MySQL 数据库 | ops_platform |
| MySQL 用户 | ops_user |
| MySQL 密码 | ops_pass |
| Redis 地址 | localhost:6379 |

## 重置演示数据(慎用)

```bash
docker compose -f deploy/docker-compose.db.yml down -v
docker compose -f deploy/docker-compose.db.yml up -d
```

`down -v` 会删除数据卷,所有数据丢失,初始化 SQL 会重新执行。

## 端口冲突

如果本机 3306/6379 被占用,修改 `deploy/docker-compose.db.yml` 端口映射,例如 `3307:3306`,并同步修改后端 `application-local.yml`。
