# 模块社区后台

应用里「发现模块」右上角的「添加模块」，就是往这里提交；提交先进审核队列，管理员通过后才会
出现在应用的发现列表里。整台后台只用 Python 标准库，不需要 pip、不需要数据库服务。

## 启动

```bash
python3 部署.py
```

输出里会给三个地址：

- **手机填写地址**：`http://192.168.x.x:8000` —— 填进应用「添加模块」对话框的第一个输入框
- **模块列表接口**：`/api/modules` —— 应用拉取已通过审核的模块
- **后台审核页面**：`/admin?token=...` —— 浏览器打开，逐条「通过 / 拒绝」

管理员令牌第一次启动时随机生成，保存在 `module-community/data/admin_token.txt`，之后一直复用。
想自己定：`python3 部署.py --token 你的令牌`。

## 接口

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/modules` | 已通过审核的模块，返回结构与应用的 `ModuleRepo` 一致 |
| POST | `/api/modules` | 提交模块：`{"repo":"owner/repository","name":"…","description":"…"}` |
| GET | `/admin?token=…` | 审核页面 |
| GET | `/admin/approve?id=…&token=…` | 通过 |
| GET | `/admin/reject?id=…&token=…` | 拒绝 |

提交的 `repo` 必须是 GitHub 的 `owner/repository`：应用会去读它的 `module.prop`，确认它真是
一个模块，然后才出现在列表里 —— 服务器说它是模块不算数，和社区索引用的是同一套检查。

## 部署到公网

用 systemd 或 docker 都行，只要能跑 `python3 部署.py --host 0.0.0.0 --port 8000`，再把域名或
IP 填到应用里即可。HTTPS 建议交给 Nginx 之类的前置，应用填 `https://你的域名` 就好。

## 数据

`module-community/data/community.db`（SQLite，三张字段：提交、状态、时间）和
`admin_token.txt`。备份这两个文件就备份了整个社区。
