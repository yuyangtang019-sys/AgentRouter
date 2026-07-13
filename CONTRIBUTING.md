# 贡献指南

感谢参与 AgentRouter。提交改动前请先阅读以下规则。

## 安全红线

- 禁止提交真实账号、密码、Token、API Key、私钥、Cookie、内部地址或真实用户数据。
- 禁止提交 `.env`、日志、数据库文件、运行目录、依赖目录和构建产物。
- 示例配置只能使用 `localhost`、标准端口和明显的安全占位符。
- 如果误提交了真实凭据，请立即停止推送、轮换凭据，并联系维护者清理历史。

## 开发流程

1. 从 `main` 创建功能分支。
2. 保持 HTTP 接口、SSE 格式、数据库表结构和核心权限逻辑兼容。
3. 为行为变化增加测试。
4. 运行对应服务的构建和测试。
5. 提交前检查 `git diff --cached`，确认没有环境文件或秘密。

建议检查：

```bash
git status
git diff --cached
git ls-files
```

## 验证命令

AI：

```bash
python -m compileall -q app tests
python -m unittest discover -s tests -p "test_*.py" -v
```

后端：

```bash
mvn -Plocal -pl agent-router-admin -am test
```

前端：

```bash
pnpm exec vue-tsc --noEmit
pnpm build
```

## 提交说明

提交信息应简洁说明目的。Pull Request 需要说明改动内容、原因、影响范围和验证结果。安全漏洞不要通过公开 Issue 或 Pull Request 披露，请参阅 [SECURITY.md](SECURITY.md)。

