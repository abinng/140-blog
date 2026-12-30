# 140-blog

Vue 3 个人博客，支持 Markdown、标签、归档、随记、全文搜索和笔记引用图谱。界面复用了 [Daybook Vault](https://github.com/StatIndet/daybook-vault) 的资源和交互，详见[来源说明](blog-frontend/DAYBOOK.md)。

## 只读站点

[在线阅读](https://140-blog.pages.dev/) · [示例笔记](https://140-blog.pages.dev/notes/links) · [关系图谱](https://140-blog.pages.dev/graph)

使用 Node.js 24，在仓库根目录执行以下命令。

```sh
cd blog-frontend
npm ci
npm run build:pages
npx vite preview
```

静态构建从 pages/demo-content.json 读取 5 篇示例笔记、2 条随记和图谱。搜索在浏览器执行。访客无须连接 Java、C++ 或 MySQL，构建中移除了写作路由。评论可选用 giscus，在 blog-frontend/.env.local 中配置根目录 .env.example 所列的四个 VITE_GISCUS_* 公开参数。请勿将 OAuth 密钥写入前端。

Cloudflare Pages 只需上传 blog-frontend/dist 目录。采用 Direct Upload 时，在 blog-frontend 内执行以下命令。登录后手动打开终端给出的授权链接。首次使用自己的项目名创建 Pages 项目，创建时的 --force 用于跳过 Wrangler 4.177 的 Workers 自动转换。已有项目直接构建和上传，本站的项目名为 140-blog。

```sh
npx wrangler@4 login --browser=false --scopes account:read user:read pages:write
npx wrangler@4 pages project create YOUR_PROJECT --production-branch main --force
npx wrangler@4 pages deploy dist --project-name YOUR_PROJECT --branch main
```

## 本地完整模式

blog-frontend 提供前端，blog-java 由 blog-apis、blog-common、blog-domain、blog-server 组成。Spring Boot 处理权限、文章、附件和 MySQL 读写，blog-cpp 通过 oat++ 提供阅读统计和图谱计算。database 保存建表脚本和示例数据。

Windows 运行脚本使用 Node.js 24、JDK 17、Maven、MySQL 8、Visual Studio C++ 工具链、CMake 及 vcpkg 的 oatpp。默认工具根目录为 D:\09_SW\_Dev，可设置 BLOG_DEV_ROOT，具体子目录见 scripts/check-env.ps1、scripts/build-cpp.cmd 和 scripts/dev-common.ps1。回到仓库根目录依次运行。

```powershell
.\scripts\check-env.ps1 -Compile
.\scripts\build.ps1 -Install
.\scripts\start-dev.ps1
```

在 http://localhost:5173/ 阅读。Vite 代理 /api/v1 到 Java 8080，Java 使用 C++ 8090 和独立的本地 MySQL 3307。首次运行自动初始化示例库。后台地址为 http://localhost:5173/admin ，需按 .env.example 配置 .local/github.properties，GitHub OAuth 回调为 http://localhost:8080/login/oauth2/code/github 。使用 .\scripts\stop-dev.ps1 停止本地服务。

## 发布本机新文章

启动完整模式并发布文章后，在 blog-frontend 目录运行 npm run snapshot。该命令会用本机全部公开笔记和随记替换示例快照，包含正文、标签、阅读统计和图谱。它不会复制本机附件，图片需使用可公开访问的地址。先用 git diff -- pages/demo-content.json 检查公开范围，再提交快照、运行 npm run build:pages 并重新上传 dist。GitHub 推送和 Direct Upload 是两个独立步骤。要撤下文章，还需重新生成并部署，旧 Git 历史可能保留之前公开的内容。
