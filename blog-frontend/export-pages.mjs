import { writeFile } from 'node:fs/promises'

// Anonymous requests only. Review the diff before committing a new snapshot.
async function read(path) {
  const response = await fetch('http://127.0.0.1:8080/api/v1/' + path, {
    redirect: 'error', signal: AbortSignal.timeout(15000),
  })
  if (!response.ok) throw new Error(path + ' HTTP ' + response.status)
  return (await response.json()).data
}
async function all(path) {
  const rows = []
  for (let page = 1; ; page++) {
    const result = await read(path + '?size=50&page=' + page)
    rows.push(...result.items)
    if (rows.length === result.total) return rows
    if (!result.items.length || rows.length > result.total) throw new Error('Collection changed during export')
  }
}
const notes = []
for (const item of await all('notes')) notes.push(await read('notes/' + encodeURIComponent(item.slug)))
const memos = await all('memos')
const graph = await read('graph')
const archive = await read('archive')
const tags = { NOTE: await read('tags?kind=NOTE'), MEMO: await read('tags?kind=MEMO') }
if (graph.nodes.length !== notes.length || notes.some(n => !graph.nodes.some(g => g.id === n.id))) {
  throw new Error('Graph changed during export')
}
const json = JSON.stringify({ notes, memos, graph, archive, tags }, null, 2)
if (/\/api\/v1\/|csrfToken|localhost:|127\.0\.0\.1|private-draft/i.test(json)) {
  throw new Error('Check for private data or local attachments. Host images publicly before exporting.')
}
await writeFile(new URL('./pages/demo-content.json', import.meta.url), json + '\n')
console.log('Review pages/demo-content.json before publishing:', notes.length, 'notes,', memos.length, 'memos')
