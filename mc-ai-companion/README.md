# AI Companion（Minecraft Fabric 1.20.1）

在游戏里输入 `/ai <内容>`，由在线大模型回复，并只执行**白名单**内的游戏动作。

```
玩家 /ai 给我5个面包
        ↓
服务端异步请求 LLM（DeepSeek / OpenAI / 通义等 OpenAI 兼容接口）
        ↓
解析 JSON：{"reply": "...", "actions": [...]}
        ↓
切回服务器线程 → 权限校验 → 执行动作 → 聊天栏反馈
```

## 环境要求

| 项目 | 版本 |
|---|---|
| Minecraft | 1.20.1 |
| Fabric Loader | 0.15.x |
| Fabric API | 0.92.x |
| JDK | 17 |
| Gradle | 8.7（或使用 IDEA 自带） |

本机可以直接复用 Minecraft 启动器自带的 JDK：

```
C:\Users\jlf66\AppData\Roaming\.minecraft\runtime\java-runtime-gamma-snapshot
```

把它设为 `JAVA_HOME` 即可，无需单独安装 JDK。

## 配置 API

需要 OpenAI 兼容的 Chat Completions 接口，通过环境变量配置（不写进代码）：

```powershell
$env:AIMOD_API_KEY="sk-你的密钥"
$env:AIMOD_ENDPOINT="https://api.deepseek.com/chat/completions"
$env:AIMOD_MODEL="deepseek-chat"
```

常用服务：

| 服务 | ENDPOINT | MODEL |
|---|---|---|
| DeepSeek | `https://api.deepseek.com/chat/completions` | `deepseek-chat` |
| OpenAI | `https://api.openai.com/v1/chat/completions` | `gpt-4o-mini` |
| 通义千问 | `https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions` | `qwen-plus` |
| Moonshot | `https://api.moonshot.cn/v1/chat/completions` | `moonshot-v1-8k` |

三个变量都有默认值（默认 DeepSeek），只有 `AIMOD_API_KEY` 必须设置。

## 运行

### 方式一：IntelliJ IDEA（推荐）

1. 用 IDEA 打开本目录，等待 Gradle 同步；
2. 若提示找不到 JDK，选 JDK 17（可用上面的 Minecraft 自带 JDK）；
3. 运行 Gradle 任务 `runClient`；
4. 进入单人世界，确保是创造模式并拥有 OP 权限（`/op 你的名字`）。

### 方式二：命令行

```powershell
$env:JAVA_HOME="C:\Users\jlf66\AppData\Roaming\.minecraft\runtime\java-runtime-gamma-snapshot"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
.\gradlew.bat build
```

> `gradle/wrapper/gradle-wrapper.properties` 里的下载地址已改到华为云镜像，避免官方地址在国内下载失败。

构建产物在 `build/libs/mcai-0.1.0.jar`，放进 `mods/` 并安装 Fabric Loader 与 Fabric API 即可加载。

## 命令示例

```
/ai 你好
/ai 给我 5 个面包
/ai 把时间调到晚上
/ai 传送到 100 200 100
/ai 告诉我你都能做什么
```

## 模型输出协议

模型必须只输出一个 JSON 对象：

```json
{
  "reply": "给你 5 个面包。",
  "actions": [
    {"type": "give", "item": "minecraft:bread", "count": 5}
  ]
}
```

支持的动作用「参数」：

| 动作 | 参数 | 权限要求 |
|---|---|---|
| `give` | `item`（物品 ID）、`count`（1-64） | OP（等级 2） |
| `teleport` | `x`、`y`、`z` | OP（等级 2） |
| `time` | `value`（0-24000） | OP（等级 2） |
| `message` | `text` | 无 |

模型输出格式错误时会退化为纯文本聊天，不会让游戏崩溃。

## 安全设计

- 只执行白名单动作，模型无法运行任意命令；
- 物品 ID、数量、坐标、时间全部做范围校验；
- `give` / `teleport` / `time` 需要 OP 权限；
- HTTP 请求异步执行，结果回到服务器线程再改世界状态；
- API Key 只通过环境变量读取，不打包进 jar。

## 已知限制与下一步

- 没有对话记忆，每次 `/ai` 都是独立请求；
- 没有 GUI，使用原版聊天命令；
- 没有频率限制，接入公共服务器前建议加冷却；
- 传送不检查落点是否安全，可能卡进方块；
- 可选升级：加 `--labels` 式的多轮工具调用、本地 Python 桥接层、自定义聊天界面。

## 目录结构

```
src/main/java/com/example/mcai/
├── AiCompanionMod.java          # 入口
├── command/AiCommand.java       # /ai 命令与异步回调
├── llm/LlmClient.java           # HTTP 调用与系统提示词
├── llm/AiReply.java             # 响应解析与降级
├── llm/AiAction.java            # 动作数据结构
└── action/ActionExecutor.java   # 白名单动作执行
```
