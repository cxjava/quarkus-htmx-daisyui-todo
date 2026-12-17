# todo-app

Quarkus 4 + Qute 服务端渲染 + htmx 4 + Alpine.js 3 + daisyUI 5（Tailwind v4），由 Quarkus Web Bundler 打包前端，不需要 Node。

## 版本

| 组件 | 版本 |
|---|---|
| JDK | 25 |
| Quarkus (platform) | 4.0.2.1 |
| quarkus-web-bundler / -tailwindcss | 4.0.0 |
| htmx.org | 4.0.2 |
| alpinejs | 3.17.6 |
| daisyUI | 5.8.3 |

版本都集中在 `pom.xml` 的 `<properties>`，改那里即可（改完记得同步上表）。

## 运行

需要 JDK 25（`JAVA_HOME` 指向 JDK 25）。项目自带 Maven Wrapper（固定 Maven 3.10.3），无需另装 Maven。构建时会用 enforcer 检查 Java ≥ 25、Maven ≥ 3.9，版本不对会直接报错。

```bash
./mvnw quarkus:dev      # http://localhost:8080 ，改模板/JS/CSS 会自动刷新
./mvnw test             # 4 个 HTML 断言测试
./mvnw package          # 产物在 target/quarkus-app
```

运行打包产物：`java -jar target/quarkus-app/quarkus-run.jar`。

前端依赖由 Web Bundler 下载并打包，不需要自己装 Node / npm；构建后项目里出现的 `node_modules/` 是它生成的，已被忽略，无需手动处理。

首次构建会从 Maven Central 下载依赖；`org.mvnpm:*` 如果 Central 上还没有，会走 `pom.xml` 里配置的 mvnpm 兜底仓库自动同步。

### Makefile 快捷命令

```bash
make help            # 列出所有命令
make dev             # = ./mvnw quarkus:dev
make test            # = ./mvnw test
make package         # = ./mvnw package
make updates         # 查看依赖/插件可用更新
make updates-props   # 查看 <properties> 里版本属性的可用更新
make update-props    # 更新版本属性（不跨大版本，不生成备份文件）
```

简写：`make d`（dev）、`t`（test）、`p`（package）、`c`（clean）、`u`（updates）、`up`（updates-props）、`uu`（update-props）。

`update-props` 会直接修改 `pom.xml`，建议在 git 干净时运行，再用 `git diff` 检查。Quarkus 本体不要用它升级，请用 `quarkus update --stream=4.0`。

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/` | 整页，或 `section` 片段（见下方交互约定） |
| POST | `/todos` | 新增 |
| POST | `/todos/{id}/toggle` | 切换完成状态 |
| PUT | `/todos/{id}` | 修改标题 |
| DELETE | `/todos/completed` | 清除已完成 |
| DELETE | `/todos/{id}` | 删除单条 |

## 目录约定

```
Makefile / mvnw         常用命令 / Maven Wrapper
AGENTS.md, skills/      给 AI 编码助手的规则（Quarkus 4、daisyUI 5）
src/test/java/com/example/todo/TodoResourceTest.java   HTML 断言测试
src/main/java/com/example/todo/
  Todo.java            数据（record）
  TodoService.java     业务逻辑（内存实现，换数据库只改这一层）
  TodoResource.java    路由 + 渲染适配（@CheckedTemplate）
  HtmxVaryFilter.java  给响应加 Vary: HX-Request
src/main/resources/
  templates/TodoResource/index.html   整页 + {#fragment id=section}
  web/app/app.js                      打包入口：import htmx、Alpine
  web/app/app.css                     Tailwind + daisyUI 入口
```

## 交互约定（htmx）

- `GET /`：整页；带 `HX-Request` 头（且不是历史恢复）时只返回 `section` 片段。
- 所有写操作返回 `section` 片段，htmx 用 `hx-target="#todo-section" hx-swap="outerHTML"` 整块替换。
- htmx 4 的属性默认不继承，所以每个元素都显式写了 `hx-target` / `hx-swap`。
- 当前过滤条件通过 `?filter=` 查询参数带在每个请求上。
- Alpine 只负责纯前端状态：主题切换、双击进入编辑。

## 没做的

- 没有持久化（内存存储，重启清空）。
- 没有 CSRF / 认证（需要时加 `quarkus-rest-csrf`、OIDC，并用 `hx-headers` 带 token）。
