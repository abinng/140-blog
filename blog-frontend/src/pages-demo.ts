import type { Detail, Graph } from './api'

interface Snapshot {
  notes: Detail[]
  memos: { id: number; bodyHtml: string; entryDate: string; tags: string[] }[]
  graph: Graph
  archive: { month: string; count: number }[]
  tags: { NOTE: unknown[]; MEMO: unknown[] }
}

let content: Promise<Snapshot> | undefined
async function load(): Promise<Snapshot> {
  return (await import('../pages/demo-content.json')).default as Snapshot
}

// No live API, browser credentials or admin routes in the public course demo.
export async function readDemo<T>(path: string, params: Record<string, unknown> = {}): Promise<T> {
  if (path === '/session') return { owner: false, loginEnabled: false, csrfToken: '' } as T
  content ??= load().catch(error => { content = undefined; throw error })
  const data = await content
  if (path === '/graph') return data.graph as T
  if (path === '/archive') return data.archive as T
  if (path === '/tags') return data.tags[params.kind === 'MEMO' ? 'MEMO' : 'NOTE'] as T
  if (path.startsWith('/notes/')) {
    const note = data.notes.find(item => item.slug === decodeURIComponent(path.slice(7)))
    if (note) return note as T
  }
  if (path === '/notes' || path === '/memos') {
    const q = String(params.q ?? '').trim().toLowerCase()
    const items = path === '/memos' ? data.memos : data.notes.filter(note =>
      (!params.tag || note.tags.includes(String(params.tag))) &&
      (!params.category || note.category === params.category) &&
      (!params.month || note.entryDate.startsWith(String(params.month))) &&
      (!q || [note.title, note.summary, note.category, ...note.tags, note.bodyHtml.replace(/<[^>]*>/g, ' ')]
        .join(' ').toLowerCase().includes(q)))
    const page = Math.max(1, Number(params.page) || 1)
    const size = Math.max(1, Number(params.size) || 10)
    return { page, size, total: items.length, items: items.slice((page - 1) * size, page * size) } as T
  }
  throw new Error('Content unavailable in the public demo')
}
