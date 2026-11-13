# 融销通 · 项目启动说明

农产品融资与产销对接平台（课程项目）。前端 Vue 3 + Vite，后端 Spring Boot + MyBatis，数据库 MySQL 8。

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
│   ├── 01_schema.sql     建表脚本（15 张表，不含业务数据）
│   └── 02_alter_unit.sql 增量脚本（商品计价单位，已建过库时用）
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
3. 右键该库 → 运行 SQL 文件 → 选择 `sql/01_schema.sql`，执行完成后刷新，应能看到 15 张表。
4. 确认 `user` 表里有 4 条测试账号（见第五节）。

> 数据库连接信息写在 `src/main/resources/application.properties`，如果你的 MySQL 密码不是 `123456`，改这里第 7 行的 `spring.datasource.password`。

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
| 13800000001 | 123456 | 农户 | 李建国 |
| 13800000002 | 123456 | 投资方 | 陈明 |
| 13800000003 | 123456 | 农业专家 | 王技术 |
| 13800000004 | 123456 | 管理员 | 平台管理 |
| 13800000005 | 123456 | 资金方 | 农信信贷 |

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

## 九、当前进度

**已完成**

- 数据库 `rxt_db` 15 张表、21 个外键，含 5 个测试账号
- 用户模块接口：登录 `POST /api/user/login`、注册 `POST /api/user/register`
- 五角色体系：农户 FARMER / 投资方 INVESTOR / 资金方 FUNDER / 农业专家 EXPERT / 管理员 ADMIN
- 登录页、注册页（田园绿头图 + 身份选择，管理员不可注册）
- 主页工作台：全角色共用入口、按品类筛选并按上架时间倒序的货源大厅、待办事项、我的交易
- 我的货源（农户专属）：状态筛选、上下架、统计卡
- 发布货源（农户专属）：表单 + 买家视角实时预览，单价与计价单位绑定，最多 2 张图片（第 1 张为封面，可删可换）
- 图片上传：`POST /api/upload/image`，只收 jpg/png、单张原图 ≤5MB，服务端压缩到长边 1000px 后按 `upload/product/{用户ID}/年/月/` 落盘，返回相对路径
- 图片裁剪：选好图后弹窗拖动方框选择展示区域，支持 4:3 / 1:1 / 16:9 三档比例，裁剪后长边 800px 输出 jpg 再上传
- 商品计价单位落库：`product.unit`、`cart.unit`、`order.unit`，默认「斤」
- 商品接口：发布 `POST /api/product`、我的货源 `GET /api/product/my`、删除 `DELETE /api/product/{id}`
- 发布货源已真正落库：`product` + `product_image` 两张表，图片只存相对路径，新商品默认「待审核」
- 图片清理：删除商品时连同 `product_image` 记录与磁盘文件一起删除；`DELETE /api/upload/image` 用于清理发布页删掉或换掉的未使用图片

**开发中**

- 商品审核、上下架、编辑；订单、购物车、融资、农业知识、在线问答、预约、钱包、管理后台的接口与页面

**说明**

- 货源大厅（首页商品区）仍是前端占位数据，等列表接口完成后替换；我的货源与发布页已是真实数据。
- 新发布的商品处于「待审核」，审核模块未做，所以暂时只会在「我的货源」里看到，不会出现在货源大厅。
