# Sandbox

此目录提供 Linux amd64 和 arm64 评测沙箱，基于 [go-judge v1.8.0](https://github.com/criyle/go-judge/tree/f25d768f6517fed5345fef652d767fe17bb3a045)。其中 `Sandbox-amd64-v1.8.0` 已在 Linux `x86_64` 环境实机验证，`Sandbox-arm64-v1.8.0` 为交叉编译产物，尚未在 ARM64 真机验证，生产部署 ARM64 节点前请先执行 `-version` 与端到端交互回归测试。

启用 Multi-Pass 轮内交互前，请把所有评测节点的沙箱二进制替换为对应架构的仓库版本（`hoj-judgeserver` 容器内路径通常为 `/judge/server/Sandbox-amd64` 或 `/judge/server/Sandbox-arm64`，确认具备 `+x` 可执行权限）并重启评测机。验收方式：

- 容器内执行 `/judge/server/Sandbox-amd64 -version`，应输出 `v1.8.0-ustsoj.1`；
- 容器内执行 `curl -s http://127.0.0.1:5050/version`，返回的 `buildVersion` 应为 `v1.8.0-ustsoj.1`。

Multi-Pass 裁判编译产物目录默认为 `/judge/multi_pass`（沙箱 `copyOutDir` 在运行时会通过 `os.MkdirAll` 自动创建，生产环境建议将该目录通过宿主机卷挂载，便于排查与避免容器重建后重复编译）。尚无相关字段的数据库请依次执行幂等迁移脚本 [hoj-multi-pass.sql](../sqlAndsetting/hoj-multi-pass.sql) 与 [hoj-multi-pass-interactive.sql](../sqlAndsetting/hoj-multi-pass-interactive.sql)。

使用 Go 1.26.1，从上面的 go-judge 提交重建沙箱。在 go-judge 源码目录运行以下命令，将补丁路径替换为本仓库中的对应文件。

```sh
git apply /path/to/USTS-OJ/sandbox/go-judge-interaction.patch
printf 'v1.8.0-ustsoj.1\n' > cmd/go-judge/version/version.txt
go test ./envexec ./worker ./cmd/go-judge/model
CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -trimpath -buildvcs=false -tags nomsgpack -ldflags '-s -w' -o Sandbox-amd64-v1.8.0 ./cmd/go-judge
CGO_ENABLED=0 GOOS=linux GOARCH=arm64 go build -trimpath -buildvcs=false -tags nomsgpack -ldflags '-s -w' -o Sandbox-arm64-v1.8.0 ./cmd/go-judge
```
