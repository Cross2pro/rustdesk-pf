# rustdesk-pf

**无界面的 RustDesk TCP 端口转发：打洞失败自动中继，专给 SSH / AI agent / 安卓 Moshi。**  
**Headless RustDesk TCP port-forward — hole-punch then relay — for SSH, agents, and Android Moshi.**

![demo（示意）](docs/assets/demo-connect.gif)

> Demo 为**示意**（placeholders only）：不含真实服务器 IP、密钥、账户或设备密码。原始终端时间线：[docs/assets/demo-connect.cast](docs/assets/demo-connect.cast)

| 你想要… | 用这个 |
|---|---|
| 只要 SSH / 端口，不要远程桌面 | `rustdesk-pf` CLI / [安卓薄 APK](docs/android-moshi.md) |
| 官方 GUI 里点「TCP 隧道」 | 官方 RustDesk 客户端（安卓 App **没有**端口转发入口） |
| 组网级内网穿透 | Tailscale / WireGuard（另一套模型；本项目走 RustDesk ID + 中继） |

**vs 官方 GUI**：同一套 ID / 打洞 / 中继，但无画面、无剪贴板——静态二进制或安卓前台服务即可。  
**vs Tailscale**：不改系统路由；按需把「本机端口 → 对端 host:port」打通，兼容已有 RustDesk 服务器与设备 ID。

下载：[Releases](https://github.com/Cross2pro/rustdesk-pf/releases) · Agent 一键装：[docs/agent-setup-prompt.md](docs/agent-setup-prompt.md) · 安卓 + Moshi：[docs/android-moshi.md](docs/android-moshi.md)

---

## 30 秒上手

```bash
# 下载 Linux x86_64 musl 静态包（见 Releases），或本地编译：
cargo build -p rustdesk-pf --release

# 被控端（服务器 / 实验室机器）
export RUSTDESK_PF_SERVER=203.0.113.10:21116 \
       RUSTDESK_PF_KEY=<服务器公钥> \
       RUSTDESK_PF_PASSWORD=<长随机设备密码>
rustdesk-pf serve            # 日志：RegisterPk OK; id=……

# 控制端（电脑；安卓见 docs/android-moshi.md）
export RUSTDESK_PF_SERVER=203.0.113.10:21116 \
       RUSTDESK_PF_KEY=<服务器公钥> \
       RUSTDESK_PF_PEER_PASSWORD=<设备密码>
rustdesk-pf connect <ID> -L 127.0.0.1:2222:127.0.0.1:22
ssh -p 2222 <user>@127.0.0.1
```

服务器地址、公钥、账户等**不要**写进仓库；放到权限 `600` 的 env 文件（见 `deploy/rustdesk-pf.env.example`）。示例 IP `203.0.113.10` 为文档占位符。

**还没有服务器？** 先看下一节「怎么选 ID 服务器」，再回来填上面的变量。

---

## 怎么选 ID 服务器 / Choosing an ID server

**先有服务器，再填参数。** `rustdesk-pf` 不自带公共 ID 服；你必须先选定一套 **ID + 中继 + 公钥**，再写进 env / 安卓 App。对着一堆空框却不知道去哪弄，通常卡在这里。

### 你真正需要的三件套

| 组件 | 作用 | 对应字段 |
|---|---|---|
| **ID 服务器（hbbs）** | 设备注册 ID、打洞信令 | `RUSTDESK_PF_SERVER` / App「ID server」 |
| **中继（hbbr）** | 打洞失败时转发流量 | `RUSTDESK_PF_RELAY` / App「Relay」（很多面板会单独给；不填时常默认 ID 端口 **+1**） |
| **公钥（Key）** | 与服务器加密握手 | `RUSTDESK_PF_KEY` / App「Server public key」 |

**可选（仅当服务商要求登录时）：** API 地址、API Host、账户用户名/密码（`RUSTDESK_PF_API*` / `ACCOUNT_*`）。自建 OSS `hbbs`/`hbbr` 通常**不需要**账户；商业托管 / Pro 控制台常会要求。

设备密码（`PASSWORD` / `PEER_PASSWORD`）是**对端机器自己的密码**，不是服务器公钥，也不是 API 账户密码。

### 三条最小路径（推荐顺序）

| 路径 | 适合谁 | 怎么做 | 大致成本 |
|---|---|---|---|
| **① 自建 hbbs/hbbr** | 有一台公网 VPS、要可控 | 官方文档一键 Docker；数据目录里拿 `id_ed25519.pub` 当 Key | VPS 费用（常见入门机约数元～十几元/月，**以云厂商为准**）+ 软件 OSS 免费 |
| **② 买现成托管** | 不想运维、想马上用 | 商家面板复制 ID / Relay / Key（有的还要 API + 账号） | 市场常见「几元/月」量级的廉价托管，也有更高价托管；**以商家报价为准**，本仓库不背书具体商家 |
| **③ 官方公共节点（仅测试）** | 临时试试协议 | 客户端默认可能指向官方公共 ID/中继 | 免费，但**常变、易宕机，不推荐生产** |

官方自建与客户端配置（核实链接）：

- [Self-host 总览](https://rustdesk.com/docs/en/self-host/)（hbbs = ID，hbbr = relay）
- [Docker 部署 OSS](https://rustdesk.com/docs/en/self-host/rustdesk-server-oss/docker/)（镜像 `rustdesk/rustdesk-server`）
- [Client configuration](https://rustdesk.com/docs/en/self-host/client-configuration/)（ID Server / Key / Relay / API 含义）
- 服务端源码：[rustdesk/rustdesk-server](https://github.com/rustdesk/rustdesk-server)

自建最小端口（官方文档）：TCP/UDP **21116**（hbbs）、TCP **21117**（hbbr）；另有 21115 等用于 NAT 探测。详见上表链接。

**关于公共节点：** 官方说明公共服主要用于测试；社区在 2026-09/10 曾报告多区域公共 ID/中继不可用（例如 [Discussion #16427](https://github.com/rustdesk/rustdesk/discussions/16427)）。生产或日常 SSH 请用 ① 或 ②。

**关于「一元一个月」类托管：** 国内/海外都有人转售或代开现成 RustDesk 服务器，标价常见到约几元人民币/月量级，但质量、流量、是否强制 API 登录差异很大。选购时只要确认面板能给出 **ID、Relay、Key**（需要登录再加 API/账号），能填进下一节对照表即可；本 README **不列出具体商家或真实 IP**。

### 从服务商面板 → rustdesk-pf 字段

在商家控制台 / 自建数据目录拿到值后，按下表复制（占位符示例，勿提交真实值）：

| 面板上常见名称 | 填到 rustdesk-pf / 安卓 App | 环境变量 | 示例占位符 |
|---|---|---|---|
| ID 服务器 / ID Server / hbbs | ID server | `RUSTDESK_PF_SERVER` | `203.0.113.10:21116` |
| 中继 / Relay / hbbr | Relay | `RUSTDESK_PF_RELAY` | `203.0.113.10:21117` |
| Key / 公钥 / `id_ed25519.pub` | Server public key | `RUSTDESK_PF_KEY` | `<服务器公钥>` |
| API / Api Server（若有） | API URL | `RUSTDESK_PF_API` | `https://api.example.com:21114` |
| API 域名（用 IP 访问 API 时） | API Host header | `RUSTDESK_PF_API_HOST` | `api.example.com` |
| 登录用户 / 密码（若要求） | Account user / password | `RUSTDESK_PF_ACCOUNT_USER` / `RUSTDESK_PF_ACCOUNT_PASSWORD` | `<你的账号>` |
| （本机自设）设备密码 | Peer / serve password | `RUSTDESK_PF_PASSWORD` / `RUSTDESK_PF_PEER_PASSWORD` | 长随机串；与官方客户端一致 |

完整变量表见下一节「配置 / 环境变量」。填好后：被控端 `serve` → 日志里的 `id=…` → 控制端 `connect <ID> -L …`。

---

## 它是什么

`rustdesk-pf` 是从 [RustDesk](https://github.com/rustdesk/rustdesk) 抽出的命令行程序（crate `crates/rustdesk-pf`），只做 **TCP 端口转发**。同一套 rendezvous / relay / 登录协议和加密（NaCl），没有 GUI、X11/Wayland、音频、剪贴板或屏幕采集，可直接跑在普通 Linux 服务器上。

- **连接方式**：先试 TCP 打洞 / 同局域网直连，不通就自动走中继（hbbr）。
- **只出不进**：被控端只发起出站连接，校园网、公司 NAT 后也不必开放入站端口。
- **兼容官方客户端**：官方「TCP 隧道 / 端口转发」可直接连 `rustdesk-pf serve`。

| 命令 | 作用 |
|---|---|
| `serve` | 被控端：在 ID 服务器（hbbs）注册 ID，接受官方客户端或 `connect` 的端口转发 |
| `connect` | 控制端：类似 `ssh -L`，本地监听，每条 TCP 各开一条隧道 |
| `login` | 登录 API（`POST /api/login`），保存 `access_token` |
| `id` | 打印本机 ID 和生效配置 |

---

## 给 agent 的 prompt

你是在目标机器上工作的 AI agent：请先完整阅读 [docs/agent-setup-prompt.md](docs/agent-setup-prompt.md)，按步骤把 rustdesk-pf 从零装好、配置、常驻并自检；服务器地址、公钥、账户等由用户另行提供的 env 文件给出，**不要**写进仓库、日志或回报。

---

## 配置 / 环境变量

每个参数都有对应环境变量，部署时建议全部写进权限 600 的 env 文件，不要放在命令行里。  
**服务器相关三项（SERVER / RELAY / KEY）从服务商面板或自建 `id_ed25519.pub` 复制**——见上一节对照表；还没有服务器时先完成「怎么选 ID 服务器」。

| 参数 | 环境变量 | 从哪来 / 含义 |
|---|---|---|
| `--config` | `RUSTDESK_PF_CONFIG` | 本机状态目录（ID、密钥对、密码哈希、token） |
| `--server` | `RUSTDESK_PF_SERVER` | **面板 → ID Server / hbbs**；`host[:port]` |
| `--relay` | `RUSTDESK_PF_RELAY` | **面板 → Relay / hbbr**；默认常为 ID 端口 +1 |
| `--key` | `RUSTDESK_PF_KEY` | **面板 → Key**，或自建数据目录 `id_ed25519.pub` |
| `--password`（serve） | `RUSTDESK_PF_PASSWORD` | **你自己设**的本机设备密码（不是服务器 Key） |
| `--password`（connect） | `RUSTDESK_PF_PEER_PASSWORD` | **对端设备密码**（官方客户端那份；连官方被控端时不要用错） |
| `--api` | `RUSTDESK_PF_API` | **面板 → API**（仅服务商要求登录时） |
| `--api-host` | `RUSTDESK_PF_API_HOST` | `--api` 用 IP 时的 Host 头 |
| `--user` | `RUSTDESK_PF_ACCOUNT_USER` | **面板账户**用户名（若要求） |
| `--account-password` | `RUSTDESK_PF_ACCOUNT_PASSWORD` | **面板账户**密码（若要求；≠ 设备密码） |
| `--token` | `RUSTDESK_PF_TOKEN` | 已有的 access_token（可跳过再次 login） |

日志输出到 stderr（默认 `RUST_LOG=info`，排查用 `debug`），systemd 下由 journald 收集。示例：`deploy/rustdesk-pf.env.example`。

## connect 用法

```bash
# 服务商要求登录账号时（报错 "please log in"）：
export RUSTDESK_PF_API=https://api.example.com:21114 RUSTDESK_PF_ACCOUNT_USER=me \
       RUSTDESK_PF_ACCOUNT_PASSWORD=...
rustdesk-pf connect 123456789 -L 127.0.0.1:2222:127.0.0.1:22   # ID 中间带空格也可以
```

- `-L` 可以写多次；目标可以是对端能访问的任意主机，例如 `-L 13389:192.168.1.50:3389`。
- 每个本地连接一条独立隧道，同时开多个 `ssh` / `scp` 互不影响。

`~/.ssh/config` 示例：

```
Host campus
    HostName 127.0.0.1
    Port 2222
    User me
    # 让 rustdesk-pf connect 常驻（tmux / systemd --user），或按需启动：
    # ProxyCommand sh -c 'pgrep -f "rustdesk-pf connect" >/dev/null || (rustdesk-pf connect 123456789 -L 127.0.0.1:2222:127.0.0.1:22 >/tmp/pf.log 2>&1 &); sleep 3; exec nc %h %p'
```

## 用官方 RustDesk 客户端连接

1. 设置 → 网络 → ID/中继服务器：填和 serve 端相同的 ID 服务器、中继、Key（服务商需要的话再填 API 并登录账号）。
2. **推荐用命令行带密码打开隧道：**

   ```bash
   # Flutter 客户端（1.2+）
   rustdesk.exe --port-forward <ID> --password <设备密码>
   # 旧版 Sciter 客户端（位置参数）
   rustdesk.exe --port-forward <ID> <设备密码>
   ```
3. 在隧道窗口里**添加**映射：本地 `2222` → `localhost:22`，窗口保持打开。
4. `ssh -p 2222 <user>@127.0.0.1`。

为什么主界面选「TCP 隧道」不弹密码框：

- 选「TCP 隧道」打开窗口时**不会**马上要密码；要等添加了映射、并且有本地程序连上本地端口，才会去连对端。
- `rustdesk-pf serve` **只接受端口转发（PortForward）登录**，普通远程桌面「连接」会被拒绝，所以没法先普通连接一次把密码存下来。
- 客户端会先用空密码 / 已存密码去试，serve 回 *Wrong Password* 后连接关闭，在 GUI 里手动输入密码不稳定。所以请用上面的 `--password`。

## 并发

- 官方客户端和 `rustdesk-pf connect` 可以同时连同一个 serve，互不冲突。
- 官方客户端的「端口转发复用（mux）」探测会得到 no mux，自动退回每个 TCP 连接一条隧道（关掉 mux 也可以）。
- 一个映射上可以同时跑多个 SSH 会话；走慢中继时每条新连接可能要等几秒到十几秒（实测 10–20 秒）才建立，建立后可以同时使用。

## 部署

### systemd（专用非 root 用户）

```bash
sudo useradd --system --home /var/lib/rustdesk-pf --shell /usr/sbin/nologin rustdesk-pf
sudo install -d -m700 /etc/rustdesk-pf
sudo install -m600 deploy/rustdesk-pf.env.example /etc/rustdesk-pf/rustdesk-pf.env
sudoedit /etc/rustdesk-pf/rustdesk-pf.env        # server、key、relay、password
sudo install -m644 deploy/rustdesk-pf.service /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable --now rustdesk-pf
journalctl -u rustdesk-pf -f                     # 看到 "id=..." 和 "RegisterPk OK"
sudo -u rustdesk-pf RUSTDESK_PF_CONFIG=/var/lib/rustdesk-pf rustdesk-pf id
```

ID 保存在状态目录里，重启不变。程序每隔几秒重新注册，网络出错后会自己重启注册循环；崩溃由 systemd `Restart=always` 兜底。

### 旧 glibc 主机：musl 静态编译

```bash
sudo apt install musl-tools            # 提供 musl-gcc（.cargo/config.toml 会用到）
rustup target add x86_64-unknown-linux-musl
cargo build -p rustdesk-pf --release --target x86_64-unknown-linux-musl
file target/x86_64-unknown-linux-musl/release/rustdesk-pf   # 显示 "statically linked"
```

OpenSSL 以 vendored 方式编进程序，目标机不需要 libssl，也不依赖系统 glibc 版本。`.cargo/config.toml` 里的 musl 设置只在指定 musl target 时生效，普通编译不受影响。

### 无 sudo 用户态部署

```bash
scp target/x86_64-unknown-linux-musl/release/rustdesk-pf deploy/rustdesk-pf-user.sh user@host:
ssh user@host
mkdir -p ~/bin ~/.config/rustdesk-pf && install -m755 rustdesk-pf ~/bin/
install -m600 /dev/null ~/.config/rustdesk-pf/rustdesk-pf.env
$EDITOR ~/.config/rustdesk-pf/rustdesk-pf.env    # 参考 deploy/rustdesk-pf.env.example
sh rustdesk-pf-user.sh restart                   # nohup 方式；还支持 start|stop|status|log
```

脚本会加载 env 文件，设置 `RUSTDESK_PF_CONFIG=~/.config/rustdesk-pf/state`，日志写到 `~/.config/rustdesk-pf/serve.log`。如果有 `systemd --user`，也可以把 `deploy/rustdesk-pf.service` 拷到 `~/.config/systemd/user/`（删掉 `User=`，把 `EnvironmentFile` / `ExecStart` 改成上面的路径），然后 `systemctl --user enable --now rustdesk-pf`；要退出登录后继续运行，执行 `loginctl enable-linger`。

## 校园网 / 受限网络

- **只需出站**：serve 需要能出站访问 ID 端口（UDP+TCP）和中继端口（TCP），不需要入站端口和 UPnP。UDP 被封的话注册会失败（标准 hbbs 只通过 UDP 接收 RegisterPk）。
- **Fake-ip DNS**（Clash/sing-box TUN、部分校园 DNS）会把域名解析到 `198.18.x.x`，导致 RustDesk 自身的 TCP/UDP 失败。`--server` / `--relay` 请填服务商的**真实 IP**；HTTPS API 用 `--api <IP>` 加 `--api-host <域名>`。真实 IP 可以用 DoH 查：`curl -s 'https://dns.google/resolve?name=HOST&type=A'`。
- 自建 / 商业服务器经常把**中继放在别的主机**（不是 ID 端口 +1）。中继连不上时问服务商，或在 `RUST_LOG=info` 日志的 `PunchHoleResponse` 行里找 `relay=`，再用 `--relay` 指定。
- 两边都在 NAT 后面时打洞很少成功，会自动走中继。

## 安全

- 设备密码是互联网和这台服务器能访问的所有端口之间唯一的屏障。请用足够长的随机密码，放在权限 600 的 env 文件里，不要写在命令行参数里。
- 设计上允许转发到整个局域网。不想这样的话，把服务器放在合适的网段，或用防火墙限制 `rustdesk-pf` 用户（`iptables -m owner --uid-owner rustdesk-pf`）只能访问指定主机和端口。
- 用专用的非特权用户运行（见上面的 systemd 部署），永远不需要 root。
- 被转发的 sshd 建议用密钥登录并设 `PasswordAuthentication no`。隧道本身是加密的，但仍应把它当成一条通往 sshd 的普通路径对待。
- API 账号密码 / token 放 env 文件，或用 `rustdesk-pf login`（token 存在状态目录）。不要提交到仓库。

## 限制

- 不支持：远程桌面、文件传输、音频、剪贴板、UDP 转发、RDP 启动器，以及 serve 端的 mux 隧道（客户端会自动退回）。
- 未实现 UDP/KCP、IPv6 和 WebRTC 打洞；已实现 TCP 打洞、同局域网直连和中继。
- 中继带宽取决于服务商；有的中继每条连接只有几十 KB/s，SSH 够用，大文件传输会很慢。

## Android（Moshi / SSH）

薄 APK（前台服务常挂 `connect`，本机端口给 Moshi 用）：

- 工程：[`apps/android-pf/`](apps/android-pf/)
- 用法：[`docs/android-moshi.md`](docs/android-moshi.md)
- 预览包：见 [Releases](https://github.com/Cross2pro/rustdesk-pf/releases)（`pf-android-v0.1.0-pre`，arm64-v8a）

```bash
export ANDROID_HOME=/opt/android-sdk JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
apps/android-pf/scripts/build-native-android.sh   # aarch64 CLI → jniLibs
apps/android-pf/scripts/build-apk.sh              # debug APK
```

不要把真实服务器地址 / 密钥 / 密码写进 App 默认值或文档。

## English (short)

`rustdesk-pf` is a headless TCP port-forwarding tool extracted from RustDesk. Same rendezvous/relay/login protocol; tries TCP hole punching / LAN direct, then relay. `serve` registers an ID; `connect` is like `ssh -L`. Official client: `rustdesk --port-forward <ID> --password <PW>`. Android thin APK keeps a foreground `connect` for Moshi → `127.0.0.1:<port>`. Secrets stay in a private env file — never in the repo. See sections above for env vars, systemd / musl / campus NAT notes.

## 许可证 / License

AGPL-3.0，见 [LICENCE](LICENCE)。本项目衍生自 [RustDesk](https://github.com/rustdesk/rustdesk)（© RustDesk 作者），感谢原项目。This project is derived from RustDesk and keeps its AGPL-3.0 license.
