# 融销通 · 项目启动说明

农产品融资与产销对接平台（课程项目）。前端 Vue 3.5 + Vite 6，后端 Spring Boot 4.1.2 + MyBatis 4.1.0 + MySQL 8.0（JDK 17）。

---

## 一、环境要求

| 软件 | 版本 | 说明 |
|---|---|---|
| JDK | 17 | 必须是 17，项目 `build.gradle` 的 toolchain 已锁定 |
| MySQL | 8.0 | 端口 3306 |
| Node.js | 18 以上 | 前端 Vite 6 的要求 |
| IDE | IntelliJ IDEA | 后端用，前端可用 VS Code 或 IDEA |

> 本机 JDK 17 装在 `D:/JAVA-jdk`，已通过项目根目录的 `gradle.properties` 指定，Gradle 会自动找到它，不需要手动配环境变量。

---

## 二、目录结构

```
farmer-finance/
├── src/                  后端源码（Java + resources/mapper/*.xml）
├── frontend/             Vue 前端工程
│   ├── src/              页面、路由、接口封装
│   └── vite.config.js    开发服务器配置（代理 /api、/upload 到 8080）
├── sql/
│   └── rxt_db.sql        库与表结构（20 张表）+ 4 家银行字典 + 5 个测试账号
├── upload/               上传的图片（首次上传时自动创建，不进 git）
├── doc/                  项目文档
├── build.gradle          后端构建配置
└── gradle.properties     JDK 路径设置
```

> `upload/` 是运行时目录，不在源码里：图片按 `upload/product/{用户ID}/年/月/` 存放，数据库只存相对路径 `/upload/...`。换电脑或交作业时要连同这个目录一起拷，否则历史图片会 404。

---

## 三、首次运行（三步）

> 下文命令按 PowerShell 书写（IDEA 底部 Terminal 默认就是 PowerShell）。如果你用的是 CMD 窗口，跨盘切换要写成 `cd /d D:\JAVAWeb\farmer-finance`；用 Git Bash 则写成 `cd /d/JAVAWeb/farmer-finance`。


### 第 1 步：准备数据库

1. 打开 Navicat（或命令行），连接本机 MySQL：`localhost:3306`，用户 `root`，密码 `123456`。
2. 新建数据库 `rxt_db`，字符集选 `utf8mb4`，排序规则 `utf8mb4_general_ci`。
3. 右键该库 → 运行 SQL 文件 → 选择 `sql/rxt_db.sql`，执行完成后刷新，应能看到 20 张表。
4. 确认 `user` 表里有 5 条测试账号（见第五节）。

> 数据库连接信息写在 `src/main/resources/application.properties`，默认 `root` / `123456`；如果你的 MySQL 账号或密码不同，可不改文件，启动前设置环境变量 `DB_USERNAME`、`DB_PASSWORD` 覆盖即可。

### 第 2 步：启动后端

**方式一（推荐）：IDEA**

1. 用 IDEA 打开项目根目录 `D:\JAVAWeb\farmer-finance`。
2. 等右下角 Gradle 同步完成。
3. 打开 `src/main/java/com/example/farmerfinance/FarmerFinanceApplication.java`，点左侧绿色三角运行。

**方式二：命令行**

```bash
cd D:\JAVAWeb\farmer-finance
gradlew.bat bootRun
```

启动成功的标志：控制台出现 `Tomcat started on port 8080` 和 `Started FarmerFinanceApplication`。

### 第 3 步：启动前端

**新开一个终端窗口**（后端那个不要关），执行：

```bash
cd D:\JAVAWeb\farmer-finance
cd frontend
npm install
npm run dev
```

- 先回到项目根目录，再进入 `frontend` 子目录，两步分开写不容易走错。
- 只有第一次需要 `npm install`，之后直接 `npm run dev`。
- 看到 `Local: http://localhost:5173/` 即成功。
- 不确定自己在哪时，输入 `cd` 回车，会打印当前路径。

---

## 四、访问地址与测试账号

浏览器打开：

```
http://localhost:5173/login
```

| 手机号 | 密码 | 角色 | 姓名 |
|---|---|---|---|
| 11111111111 | 123456 | 农户 | 陈丰收 |
| 22222222222 | 123456 | 投资方（采购） | 王海涛 |
| 33333333333 | 123456 | 资金方（银行） | 赵国强 |
| 13800000401 | 123456 | 农业专家 | 王技术 |
| 44444444444 | 123456 | 平台管理员 | 张立群 |

> 课程演示版，密码为明文存储、明文比对，未做加密。

---

## 五、日常启动（第二次以后）

只需两个窗口：

```bash
# 窗口 A：后端
cd D:\JAVAWeb\farmer-finance
gradlew.bat bootRun

# 窗口 B：前端
cd D:\JAVAWeb\farmer-finance
cd frontend
npm run dev
```

数据库不用重复导入，保持 MySQL80 服务运行即可。

---

## 六、停止服务

- **前端**：在前端终端里按 `Ctrl + C`，回到提示符即停止。
- **后端**：在后端终端按 `Ctrl + C`；IDEA 里运行的点红色 Stop 按钮。
- 直接关窗口可能留下残留进程，检查端口：

```bash
netstat -ano | findstr "LISTENING" | findstr ":5173"
netstat -ano | findstr "LISTENING" | findstr ":8080"
```

最后一位是 PID，强制结束：`taskkill /PID 进程号 /F`

---

## 七、常见问题

| 现象 | 原因 | 解决 |
|---|---|---|
| `npm error ENOENT ... package.json` | 没在前端目录执行 | 先 `cd D:\JAVAWeb\farmer-finance`，再 `cd frontend` |
| 终端提示 `Port 5173 is in use, trying another one` | 上次的前端没关干净 | 看终端实际端口（可能变 5174），或按第六节清进程 |
| 页面能打开，登录报 500 | 后端没启动 | 确认 8080 在跑，`Started FarmerFinanceApplication` |
| 登录提示「手机号或密码错误」 | 账号不在库里或密码不对 | 查 `user` 表，按第四节的账号登录 |
| 启动报找不到 JDK 17 | toolchain 探测失败 | 确认 `gradle.properties` 中 `D:/JAVA-jdk` 路径存在 |
| 数据库里看不到表 | Navicat 缓存 | 在库上右键 Refresh |
| 前端白屏 | 路由或接口报错 | 按 F12 看 Console 和 Network |

---

## 八、接口代理说明

前端开发服务器把以下请求转发到后端，因此前端代码里统一写 `/api/...` 即可，不用写完整地址：

| 前端路径 | 实际转发到 |
|---|---|
| `/api/**` | `http://localhost:8080/api/**` |
| `/upload/**` | `http://localhost:8080/upload/**` |

配置位置：`frontend/vite.config.js`。

---

## 九、项目状态

项目已完成开发、测试与文档定稿（2026-12），五角色业务闭环全部跑通。

- 数据库 `rxt_db` 20 张表（含索引、外键、字段注释），4 家银行字典 + 5 个测试账号
- 后端 16 个 Controller、15 个 Service、23 个 Mapper，102 个方法级接口
- 前端 Vue 3.5 + Vite 6，页面覆盖五类角色全部功能
- 五角色体系：农户 FARMER / 投资方 INVESTOR / 资金方 FUNDER / 农业专家 EXPERT / 管理员 ADMIN

**业务闭环**

货源发布 → 审核上架 → 采购下单 → 购物车拆单 → 支付（钱包密码扣款）→ 发货 → 收货评价 → 融资申请 → 资金方审核 → 放款 → 还款；另有专家预约、农业知识、数据中心、管理后台等模块。

详细功能清单与接口说明见仓库根目录 `README.md` 及 `doc/` 下各交付文档。
