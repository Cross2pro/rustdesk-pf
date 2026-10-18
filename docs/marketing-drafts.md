# Marketing drafts（未发布）

> **状态：仅草稿。** 请人工确认后再发到 GitHub / V2EX / Reddit。  
> 禁止粘贴真实服务器 IP、公钥、账户、设备密码。链接用公开仓库与 Releases。

---

## 1) GitHub Discussion #2840 — reply draft (EN)

**Target:** https://github.com/rustdesk/rustdesk/discussions/2840  
**Context:** User asked for CLI TCP tunnels / ProxyCommand-style SSH without GUI; maintainer noted internal `cli` is test-only and not officially supported.

---

Hi — following up on the CLI tunnel / ProxyCommand idea from this thread.

I’m sharing a **third-party, unofficial** headless tool we built for exactly this niche: TCP port-forward over the RustDesk protocol (hole-punch first, then automatic relay), without opening the desktop UI.

- Repo: https://github.com/Cross2pro/rustdesk-pf  
- Branch / CLI focus: `pf-cli` · binaries on [Releases](https://github.com/Cross2pro/rustdesk-pf/releases)

Roughly what it does:

```bash
# controlled side
rustdesk-pf serve

# controller
rustdesk-pf connect <ID> -L 127.0.0.1:2222:127.0.0.1:22
ssh -p 2222 user@127.0.0.1
```

Fits SSH / scripting / AI-agent install flows, and there’s a thin Android APK that keeps a foreground `connect` so Moshi (or any SSH app) can use `127.0.0.1:<local-port>`. README also has a short **“Choosing an ID server”** section so people aren’t stuck staring at empty ID / Key / Relay fields.

Not affiliated with the official RustDesk project — just a community workaround while official CLI tunnel support isn’t a priority. Feedback / issues welcome on that repo.

（中文一句：这是非官方的无界面端口转发补充方案，欢迎试用反馈。）

---

## 2) GitHub Discussion #15697 — reply draft (EN)

**Target:** https://github.com/rustdesk/rustdesk/discussions/15697  
**Context:** Feature request for CLI tunnel creation for automation / KeePassXC / RDP·SSH·VNC without GUI.

---

Thanks for spelling out the automation / password-manager use case — that’s a real gap when tunnels only exist in the GUI.

If you need something **today** (still unofficial): [rustdesk-pf](https://github.com/Cross2pro/rustdesk-pf) is a headless TCP port-forward client/server that speaks the same ID / punch / relay model. Example:

```text
rustdesk-pf connect <remote_id> -L 127.0.0.1:<local>:<remote_host>:<remote_port>
```

Then point SSH, RDP, VNC, or KeePassXC “launch command” at `127.0.0.1` + that local port. There’s also a small Android APK (foreground service) aimed at Moshi-style SSH on the phone. Docs: choosing an ID server, agent one-shot install prompt, Releases for Linux musl + Android arm64.

Happy to iterate on CLI flags if the ProxyCommand / KeePassXC flow needs polish. This doesn’t replace an official `rustdesk tunnel` subcommand — it’s a stopgap for power users who need automation now.

（中文一句：非官方 headless 方案，适合 KeePassXC / 脚本一键开隧道。）

---

## 3) V2EX 短帖大纲（中文）

**建议节点：** `share` 或 `programmer`（按站规选；勿硬广）

**标题（候选）：**
- `分享一个无界面的 RustDesk TCP 端口转发：专门给 SSH / Agent / 安卓 Moshi`
- 备选：`不想开 RustDesk 桌面，只想打洞转发 22 口？做了个 headless CLI + 薄 APK`

**正文（约 180–220 字）：**

很多场景其实只要 SSH / 内网端口，不要远程桌面。官方安卓端也没有端口转发入口；桌面 CLI 隧道又不算正式支持。

我做了个第三方小工具 **rustdesk-pf**：协议走 RustDesk 那套 ID → 打洞 → 失败自动中继；被控端 `serve`，控制端 `connect -L 127.0.0.1:2222:127.0.0.1:22`，本机 ssh / Moshi 连本地口即可。另有安卓薄 APK（前台常驻），给口袋跳板用。

README 写了「怎么选 ID 服务器」（自建 Docker / 买托管 / 公共节点仅测试），避免对着空参数发懵。

仓库：https://github.com/Cross2pro/rustdesk-pf （`pf-cli` / Releases）  
非官方、欢迎拍砖。有自建 hbbs 或廉价托管经验的也欢迎补经验。

**发帖检查：** 不贴真实 IP/Key/账户；不点名具体商家；语气像分享而非软文。

---

## 4) Reddit r/selfhosted 短帖大纲（English）

**Subreddit:** r/selfhosted（也可视情况交叉发 r/rustdesk；遵守各站 self-promo 比例）

**Title (candidates):**
- `Headless RustDesk TCP port-forward (SSH / agents / Android) — hole-punch then relay`
- Alt: `CLI + thin Android APK: RustDesk tunnels without the desktop GUI`

**Body (~150–220 words):**

I often only need SSH (or one TCP port) through NAT, not a remote desktop session. Official RustDesk tunnels are GUI-oriented; Android doesn’t expose port-forward at all; the built-in CLI bits aren’t really a supported product surface.

So I built **rustdesk-pf** (unofficial): headless `serve` / `connect` over the usual RustDesk ID → hole-punch → relay path. Typical flow:

```text
rustdesk-pf connect <id> -L 127.0.0.1:2222:127.0.0.1:22
ssh -p 2222 user@127.0.0.1
```

There’s a thin Android APK that keeps a foreground `connect` so Moshi (or any SSH client) hits `127.0.0.1`. README includes a short “Choosing an ID server” guide (self-host Docker hbbs/hbbr, cheap managed hosts, or public nodes for tests only).

Repo: https://github.com/Cross2pro/rustdesk-pf · Releases for Linux musl + Android arm64.

Not affiliated with RustDesk. Feedback welcome — especially from folks already running self-hosted ID/relay.

**Posting checklist:** placeholders only; no real server secrets; disclose it’s your project if the sub requires it.

---

## 发布顺序建议

1. 先发 **#2840** 与 **#15697**（社区补充语气）。  
2. 隔半天～一天再发 V2EX / Reddit，正文可链 README demo GIF。  
3. 任一步用户否认或要求改口径：只改本文件，勿直接改已发评论（除非平台允许编辑）。
