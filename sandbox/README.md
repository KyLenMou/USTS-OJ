# Sandbox

此目录提供 Linux amd64 和 arm64 评测沙箱，基于 [go-judge v1.8.0](https://github.com/criyle/go-judge/tree/f25d768f6517fed5345fef652d767fe17bb3a045)。

启用 Multi-Pass 轮内交互前，请把所有评测节点的 `SandBox` 换成对应架构的仓库版本并重启。运行 `SandBox -version` 应显示 `v1.8.0-ustsoj.1`。尚无 `is_multi_pass_interactive` 字段的数据库需执行 [轮内交互字段迁移](../sqlAndsetting/hoj-multi-pass-interactive.sql)。

使用 Go 1.26.1，从上面的 go-judge 提交重建沙箱。在 go-judge 源码目录运行以下命令，将补丁路径替换为本仓库中的对应文件。

```sh
git apply /path/to/USTS-OJ/sandbox/go-judge-interaction.patch
printf 'v1.8.0-ustsoj.1\n' > cmd/go-judge/version/version.txt
go test ./envexec ./worker ./cmd/go-judge/model
CGO_ENABLED=0 GOOS=linux GOARCH=amd64 go build -trimpath -buildvcs=false -tags nomsgpack -ldflags '-s -w' -o Sandbox-amd64-v1.8.0 ./cmd/go-judge
CGO_ENABLED=0 GOOS=linux GOARCH=arm64 go build -trimpath -buildvcs=false -tags nomsgpack -ldflags '-s -w' -o Sandbox-arm64-v1.8.0 ./cmd/go-judge
```
