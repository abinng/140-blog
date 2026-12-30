# Daybook 前端来源

使用工作区内 [StatIndet/daybook-vault](https://github.com/StatIndet/daybook-vault) 的本地副本，检出版本为 `d591b63`，`.daybook-version` 为 `v2026.12.06`。资源来自本地 `public/` 生成目录。工程独立运行，无需 Daybook CLI、Cloudflare 或原笔记库。

| 位置 | 复用方式 |
| --- | --- |
| `public/immutable/css/`、`vendor/fonts/`、`images/`、`icons/` | 直接复制原有样式包、日历样式、页面字体、纸张纹理与图标。 |
| `index.html` 和 `src/views/Home.vue` | 迁入原版页面外框、工具栏、隐私弹窗、移动抽屉、搜索面板和首页短文。更换站点标识，移除未启用的统计、点赞、RSS 和多语言按钮。 |
| `public/immutable/js/` 与 `src/daybook/` | 原版主题、抽屉、目录、复制代码、阅读模式、进度、日历、随记及 D3。Vue 负责传递页面切换和数据就绪事件。 |
| `public/immutable/js/graph.js` | 来自 `graph.438d6355db.js`。将两处静态文件读取改为使用 `Graph.vue` 提供的公开数据，调整中文长标题的节点间距。图谱内搜索使用标题、摘要和标签，全文搜索在全站搜索抽屉。 |
| `src/components/`、`src/views/` | 从原页面提取日历、随记、目录、文章、列表、归档和关于页螺旋图形。静态文章替换为后端结果，保留原样式类名和控件属性。 |
| `src/views/Admin.vue` | 使用 md-editor-v3、DOMPurify、Spring Security 和 140-blog 的管理接口。公开笔记通过 @giscus/vue 加载讨论。 |

站名、作者、首页和关于页文案集中在 [site.ts](src/site.ts)。[reading.ts](src/reading.ts) 为服务端清理后的正文按需加载 highlight.js 和 KaTeX。首页模板可改 [Home.vue](src/views/Home.vue)，页面补充样式集中在 [style.css](src/style.css)。不需要修改压缩后的样式包。原仓库的个人笔记、音频、PDF、Cloudflare 统计逻辑及静态搜索索引均未迁入。

## 来源与分发

保留本地资源中的原有声明。D3 v7.9.0 源自 [D3](https://github.com/d3/d3/blob/v7.9.0/LICENSE)，Copyright 2010–2023 Mike Bostock。字体包含霞鹜文楷屏幕阅读版、Noto Serif SC、Cormorant Garamond、Fraunces 与 Material Symbols Rounded。依赖版本见 [package-lock.json](package-lock.json)。

本地 Daybook Vault 根目录未见独立 LICENSE 文件。当前按课程本地使用整理，公开发布或分发前请核对上游模板、生成资源与各字体的授权，并随分发包保留所需的许可文本。
