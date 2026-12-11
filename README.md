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

1. 启动本机 MySQL 服务。

2. 建库建表（共 20 张表，本文件不含任何业务数据）：

   ```bash
   mysql -uroot -p --default-character-set=utf8mb4 < sql/rxt_db.sql
   ```

   > 一定要带 `--default-character-set=utf8mb4`，否则表与字段的中文注释会变成乱码。
   > 脚本内部也设置了 `SET NAMES utf8mb4`，漏带参数一般也能正常执行。

3. （可选）写入演示数据，包含 5 个角色账号与各类业务记录：

   ```bash
   mysql -uroot -p --default-character-set=utf8mb4 < sql/demo_data.sql
   ```

   > 该脚本会**先清空业务表再写入**，只在需要演示数据时执行。

4. 如果本机 MySQL 的账号或密码不是 `root` / `123456`，有两种方式：

   - 改 `src/main/resources/application.properties` 中的 `spring.datasource.username` 与 `password`（注意这两行使用了 `${变量:默认值}` 写法）；
   - 或者**不改文件**，启动前设置环境变量 `DB_USERNAME`、`DB_PASSWORD` 即可覆盖默认值。

---

## 三、启动后端

```bash
# Windows
gradlew.bat bootRun

# macOS / Linux
./gradlew bootRun
```

启动成功后控制台会输出 `Started FarmerFinanceApplication`，服务监听 **8080** 端口。

若提示找不到 JDK 17：安装 JDK 17 后重试；若 JDK 17 装在非标准目录，请在自己电脑的用户级文件里指定路径（**不要**写进仓库）：

```
# Windows: C:/Users/<你的用户名>/.gradle/gradle.properties
# macOS/Linux: ~/.gradle/gradle.properties
org.gradle.java.installations.paths=<JDK 17 的安装目录>
```

---

## 四、启动前端

```bash
cd frontend
npm install
npm run dev
```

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
| 页面能打开但所有接口失败 | 后端未启动，或 `vite.config.js` 的代理目标不是 8080 |
| 中文注释或中文提示显示为乱码 | 编辑器用 GBK 打开了 UTF-8 文件。IDE 中把文件编码设为 **UTF-8**；仓库已含 `.editorconfig` |
| 接口返回 401 或数据为空 | 未登录或登录状态失效，重新登录 |

---

## 七、目录说明

```
build.gradle              Gradle 构建脚本（依赖、JDK 17 toolchain、UTF-8 编译）
gradle.properties         仓库级 Gradle 配置（不放机器相关设置）
sql/rxt_db.sql            库与表结构（20 张表）
sql/demo_data.sql         演示数据（可选）
src/main/java/...         后端源码，按业务域划分 16 个 module
src/main/resources/mapper MyBatis 映射文件
frontend/                 前端工程（Vue 3 + Vite）
doc/                      项目文档
```
