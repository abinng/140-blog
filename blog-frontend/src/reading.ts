// 对 Java 已清理的正文做渐进增强。代码和公式都按需加载，纯文本页面不下载相关资源。
export async function enhanceReading(root: HTMLElement) {
  const blocks = root.querySelectorAll<HTMLElement>('pre > code:not([data-highlighted])')
  if (blocks.length) {
    const [{ default: hljs }] = await Promise.all([
      import('highlight.js/lib/common'), import('highlight.js/styles/github.css'),
    ])
    if (!root.isConnected) return
    for (const code of blocks) {
      // 没有指定语言的普通文本保留原样，避免在大代码块上做语言猜测。
      const name = code.className.match(/(?:^|\s)language-([\w+-]+)/)?.[1]
      if (name && hljs.getLanguage(name)) hljs.highlightElement(code)
    }
  }
  if (root.textContent?.includes('$')) {
    const [{ default: render }] = await Promise.all([
      import('katex/contrib/auto-render'), import('katex/dist/katex.min.css'),
    ])
    if (!root.isConnected) return
    render(root, {
      delimiters: [
        { left:'$$', right:'$$', display:true },
        { left:'$', right:'$', display:false },
      ],
      ignoredClasses:['katex'], throwOnError:false, trust:false, maxSize:10,
    })
  }
}
