# 融销通（基于数字经济的农产品融销一体平台）

农产品供应链一体化的课程实践项目：农户发布货源与融资需求，投资方采购，资金方放款，专家提供技术答疑，管理员负责审核与运营。

- 后端：Spring Boot 4.1.2 + MyBatis + MySQL 8.0，JDK 17
- 前端：Vue 3.5 + Vite 6，Node.js 18 及以上

---

## 一、环境要求

| 软件 | 版本 | 说明 |
|---|---|---|
| JDK | **17** | `build.gradle` 用 toolchain 锁定 17，高版本 JDK 不能直接替代 |
| MySQL | **8.0** | 库名 `rxt_db`，字符集 `utf8mb4` |
| Node.js | 18 及以上 | 仅前端需要 |
| Gradle | 无需安装 | 仓库自带 Wrapper（`gradlew`），首次运行自动下载 |

---

## 二、准备数据库

> ⚠️ **终端说明（很重要）**：第 2 步的命令里有 `<` 输入重定向，**不要直接点代码块左侧的绿色运行按钮**。IDEA 默认终端是 PowerShell，会报“< 运算符是为将来使用而保留的”，命令不会执行。
>
> 正确做法：
> 1. 在 IDEA 底部终端面板点 `+` 右侧的下拉箭头，选择 **Command Prompt（CMD）** 或 **Git Bash**；
> 2. 确认当前目录在项目根目录 `farmer-finance`（能看到 `sql`、`src`、`frontend` 的那一层）；
> 3. **复制**下面第 2 步的整行命令，粘贴到 CMD / Git Bash 中回车执行。
>
> 如果终端提示符是 `PS C:\...>`，说明还在 PowerShell，请换终端或用第 2 步里的 PowerShell 替代命令。也可以在文件资源管理器打开 `farmer-finance` 文件夹，在地址栏输入 `cmd` 回车，直接打开到该目录的 CMD。

1. 启动本机 MySQL 服务。

2. 初始化数据库（创建 `rxt_db`、20 张表，并写入 4 家银行和 5 个测试账号）。
   **请复制下面命令到 CMD 或 Git Bash 中执行：**

   ```bash
   mysql -uroot -p --default-character-set=utf8mb4 < sql/rxt_db.sql
   ```

   > 一定要带 `--default-character-set=utf8mb4`，否则表与字段的中文注释会变成乱码。
   > `sql/rxt_db.sql` 已包含建库、建表和基础测试数据，执行一次即可；脚本会先清空业务表，再重置为 4 家银行 + 5 个角色账号，其余业务数据为空，需在系统中操作生成。
   > 如果当前只能用 PowerShell，请改用下面这条（不使用 `<`）：
   >
   > ```powershell
   > mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/rxt_db.sql"
   > ```

   > 如果本机已经有旧的 `rxt_db`、想完全重新初始化，先执行：
   >
   > ```sql
   > DROP DATABASE IF EXISTS rxt_db;
   > ```
   >
   > 再运行上面的初始化命令。

3. 如果本机 MySQL 的账号或密码不是 `root` / `123456`，有两种方式：

   - 改 `src/main/resources/application.properties` 中的 `spring.datasource.username` 与 `password`（注意这两行使用了 `${变量:默认值}` 写法）；
   - 或者**不改文件**，启动前设置环境变量 `DB_USERNAME`、`DB_PASSWORD` 即可覆盖默认值。

   > 如果 MySQL 端口不是 `3306` 或库名不是 `rxt_db`，还需要修改 `spring.datasource.url`。

---

## 三、启动后端

```bash
# Windows
gradlew.bat bootRun

# macOS / Linux
./gradlew bootRun
```

启动成功后控制台会输出 `Started FarmerFinanceApplication`，服务监听 **8080** 端口。

> `bootRun` 是常驻任务，看到 `Started FarmerFinanceApplication` 就说明启动成功；Gradle 进度条停在 `80% EXECUTING` 是正常现象，按 `Ctrl + C` 才会停止。

若提示找不到 JDK 17：安装 JDK 17 后重试；若 JDK 17 装在非标准目录，请在自己电脑的用户级文件里指定路径（**不要**写进仓库）：

```
# Windows: C:/Users/<你的用户名>/.gradle/gradle.properties
# macOS/Linux: ~/.gradle/gradle.properties
org.gradle.java.installations.paths=<JDK 17 的安装目录>
```

---

## 四、启动前端

**第一次运行**（或 `package.json` 依赖有变化时），先进入前端目录安装依赖：

```bash
cd frontend
npm install
```

安装完成后，启动开发服务器：

```bash
cd frontend
npm run dev
```

> `npm install` 只需要在第一次拉取项目后执行一次；之后每次启动前端，直接 `cd frontend` 再执行 `npm run dev` 即可，不需要重复 `npm install`。
> 如果当前终端已经在 `frontend` 目录里（提示符末尾是 `frontend`），直接执行 `npm run dev` 即可，不用再 `cd frontend`。

浏览器访问 <http://localhost:5173>。开发模式下 Vite 会把 `/api` 开头的请求代理到后端 8080，无需额外配置。

生产构建：`npm run build`，产物在 `frontend/dist`。

---

## 五、演示账号

| 角色 | 手机号 | 密码 | 姓名 |
|---|---|---|---|
| 农户 | 11111111111 | 123456 | 陈丰收 |
| 投资方（采购） | 22222222222 | 123456 | 王海涛 |
| 资金方（银行） | 33333333333 | 123456 | 赵国强 |
| 农业专家 | 13800000401 | 123456 | 王技术 |
| 平台管理员 | 44444444444 | 123456 | 张立群 |

登录后系统按账号角色自动加载对应菜单，无需选择身份。

---

## 六、常见问题

| 现象 | 原因与处理 |
|---|---|
| 启动报 `Port 8080 was already in use` | 8080 被占用，结束占用进程，或改 `server.port` |
| 找不到 Java 17 toolchain | 本机未装 JDK 17，或装在非标准目录（见第三节） |
| PowerShell 报 `< 运算符是为将来使用而保留的` | 不要直接点代码块左侧绿色按钮；PowerShell 不支持 `<` 重定向，改用 Git Bash / CMD，或使用 `mysql -uroot -p --default-character-set=utf8mb4 -e "source sql/rxt_db.sql"` |
| 报 `sql/rxt_db.sql: No such file or directory` | 当前目录不对，先 `cd` 到项目根目录 `farmer-finance`（能看到 `sql` 文件夹的那层），再执行命令 |
| 后端启动后 Gradle 一直显示 `80% EXECUTING` | 正常，`bootRun` 是常驻任务；看到 `Started FarmerFinanceApplication` 即启动成功，`Ctrl + C` 停止 |
| 页面能打开但所有接口失败 | 后端未启动，或 `vite.config.js` 的代理目标不是 8080 |
| 中文注释或中文提示显示为乱码 | 编辑器用 GBK 打开了 UTF-8 文件。IDE 中把文件编码设为 **UTF-8**；仓库已含 `.editorconfig` |
| 接口提示请先登录或返回 400 / 401 / 403 业务码 | 未登录、登录状态失效或无权限，重新登录或使用对应角色账号 |

---

## 七、目录说明

```
build.gradle              Gradle 构建脚本（依赖、JDK 17 toolchain、UTF-8 编译）
gradle.properties         仓库级 Gradle 配置（不放机器相关设置）
sql/rxt_db.sql            库与表结构（20 张表）+ 基础测试数据
src/main/java/...         后端源码，按业务域划分 16 个 module
src/main/resources/mapper MyBatis 映射文件
frontend/                 前端工程（Vue 3 + Vite）
doc/                      项目文档
```
