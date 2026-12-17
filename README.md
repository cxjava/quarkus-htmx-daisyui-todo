# todo-app

Quarkus 4 + Qute 服务端渲染 + htmx 4 + Alpine.js 3 + daisyUI 5（Tailwind v4），由 Quarkus Web Bundler 打包前端，不需要 Node。

## 版本

| 组件 | 版本 |
|---|---|
| JDK | 25 |
| Quarkus (platform) | 4.0.2 |
| quarkus-web-bundler / -tailwindcss | 4.0.0 |
| htmx.org | 4.0.0 |
| alpinejs | 3.15.0 |
| daisyUI | 5.8.3 |

版本都集中在 `pom.xml` 的 `<properties>`，改那里即可。

## 运行

需要 JDK 25（`JAVA_HOME` 指向 JDK 25）。项目自带 Maven Wrapper，无需另装 Maven。

```bash
./mvnw quarkus:dev      # http://localhost:8080 ，改模板/JS/CSS 会自动刷新
./mvnw test             # 4 个 HTML 断言测试
./mvnw package          # 产物在 target/quarkus-app
```

首次构建会从 Maven Central 下载依赖；`org.mvnpm:*` 如果 Central 上还没有，会走 `pom.xml` 里配置的 mvnpm 兜底仓库自动同步。

## 目录约定

```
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
