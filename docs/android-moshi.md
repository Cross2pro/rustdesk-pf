# 安卓端 + Moshi（SSH 客户端）用法

**rustdesk-pf Android** 是一个很薄的 APK：前台服务常挂 `rustdesk-pf connect`，在手机本机监听一个端口，把 TCP 隧道打到对端（例如电脑上的 SSH `22`）。手机上的 **Moshi**（或其他 SSH App）只需连 `127.0.0.1` 和该本地端口，不必懂 RustDesk 协议。

> 术语：**Hole punching（打洞）** = 两端各自向中转服务器报到后，尝试直接穿过 NAT 互连；失败则自动改走 **Relay（中继，hbbr）**。

## 1. 安装 APK

1. 从 Release 下载 `rustdesk-pf-android-arm64-v0.1.0-pre.apk`（仅 **arm64-v8a**）。
2. 允许「未知来源」安装，装好后打开 **RustDesk PF**。
3. 点一次 **Disable battery optimization（关闭电池优化）**，并允许通知（前台服务依赖通知栏常驻）。

若暂时没有 APK，可用过渡方案（Termux）：

```text
# 在电脑上 adb 推送交叉编译产物
adb push dist/android/rustdesk-pf-aarch64-linux-android /sdcard/
# 在 Termux 里：
cp /sdcard/rustdesk-pf-aarch64-linux-android ~/rustdesk-pf && chmod +x ~/rustdesk-pf
```

然后用与桌面相同的环境变量跑 `~/rustdesk-pf connect …`（见主 README）。Termux 没有前台服务保活时，进程更容易被系统杀掉。

## 2. 在 App 里填配置

所有密钥、密码、服务器地址都来自你自己的私密 env 文件，**不要**写进仓库或截图发出去。对应关系：

| App 字段 | 含义 | 对应桌面环境变量 |
|---|---|---|
| ID server | 注册 / 打洞服务器 `host:21116` | `RUSTDESK_PF_SERVER` |
| Server public key | 服务器公钥 | `RUSTDESK_PF_KEY` |
| Relay（可选） | 中继；空则默认 ID 端口 +1 | `RUSTDESK_PF_RELAY` |
| API / Account（可选） | 服务商要求登录时再填 | `RUSTDESK_PF_API` 等 |
| Peer ID | 被控端设备 ID（数字） | `connect` 的位置参数 |
| Peer device password | 对端设备密码（官方客户端或 `serve` 设的） | `RUSTDESK_PF_PEER_PASSWORD` |
| Local listen port | 手机本机端口，默认 `2222` | `-L` 左侧 |
| Remote host/port | 对端视角的目标，默认 `127.0.0.1:22` | `-L` 右侧 |

填好后点 **Save**，再点 **Start**。通知栏应出现隧道状态。

可选：勾选 **Force relay** 跳过打洞（运营商 NAT 很严时更稳，但延迟更高）；勾选 **Auto-start on boot** 开机自启。

## 3. Moshi 怎么填

在 Moshi 新建主机：

| 项 | 值 |
|---|---|
| Host / 主机 | `127.0.0.1` |
| Port / 端口 | App 里的 Local listen port（默认 `2222`） |
| User / 用户 | 对端 Linux 用户名（例如 `remote`） |
| Auth | 密钥或密码（对端 SSH 的认证，与 RustDesk 设备密码无关） |

连接顺序：

1. App 里隧道已 **RUNNING**
2. 再在 Moshi 点连接

等价于电脑上的：

```bash
rustdesk-pf connect <PEER_ID> -L 127.0.0.1:2222:127.0.0.1:22
ssh -p 2222 user@127.0.0.1
```

## 4. 已知限制

- **运营商 NAT**：手机蜂窝网常导致打洞失败，会自动中继；可用 Force relay 直接中继。
- **保活**：国产 ROM 可能仍杀后台；保留通知、关掉电池优化、必要时把 App 锁在近期任务。
- **架构**：当前预览只带 **arm64-v8a**。
- **不是远程桌面**：没有画面/键鼠；只做 TCP 转发。
- **密码**：设备密码与 SSH 密码是两回事；前者给 rustdesk-pf，后者给 Moshi。

## 5. 自检清单

- [ ] 通知栏显示隧道在跑
- [ ] App 日志里有 listening / relay / punch 相关行（无 panic）
- [ ] Moshi 能连上并出现 SSH banner / shell
- [ ] 同一 Peer ID 在电脑上 `rustdesk-pf connect` 仍可用（对照）
