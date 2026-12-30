import test from 'node:test'
import assert from 'node:assert/strict'

const web = 'http://127.0.0.1:5173/api/v1'
const engine = 'http://127.0.0.1:8090/internal/v1'

async function request(url, status = 200, body) {
  const response = await fetch(url, {
    signal: AbortSignal.timeout(7000),
    ...(body && { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) }),
  })
  assert.equal(response.status, status, url)
  const result = await response.json()
  assert.equal(result.code, status)
  assert.ok(result.message)
  assert.ok(Number.isSafeInteger(result.timestamp))
  if (status >= 400) assert.equal('data' in result, false)
  return result.data
}

test('C++ health, mixed-script word count and empty text', async () => {
  assert.equal((await request(engine + '/health')).status, 'UP')
  for (const [plainText, wordCount, readingMinutes] of [['你好 Vue 3', 4, 1], ['', 0, 0]]) {
    assert.deepEqual(await request(engine + '/analyze', 200, { plainText }), { wordCount, readingMinutes })
  }
  await request(engine + '/analyze', 400, {})
})

test('C++ removes duplicate, unknown and self links, rejects duplicate IDs', async () => {
  const source = { id: 42, targets: [43, 43, 42, 77] }
  const target = { id: 43, targets: [] }
  const url = engine + '/graph'
  assert.deepEqual(await request(url, 200, { notes: [target, source] }), {
    edges: [{ from: 42, to: 43 }],
    backlinks: [{ id: 42, sources: [] }, { id: 43, sources: [42] }],
  })
  assert.deepEqual(await request(url, 200, { notes: [] }), { edges: [], backlinks: [] })
  await request(url, 400, { notes: [source, source] })
})

test('Vite forwards public pagination, detail and graph requests to Java', async () => {
  const page = await request(web + '/notes?size=1')
  assert.equal(page.page, 1)
  assert.equal(page.size, 1)
  assert.equal(page.items.length, Math.min(page.total, 1))
  if (page.total) {
    const note = await request(web + '/notes/' + page.items[0].slug)
    assert.equal(note.id, page.items[0].id)
    assert.equal(typeof note.bodyHtml, 'string')
    assert.ok(note.analysis.wordCount >= 0)
    assert.ok(note.analysis.readingMinutes >= 0)
    assert.equal('bodyMd' in note, false)
  }
  const graph = await request(web + '/graph')
  const ids = graph.nodes.map(n => n.id)
  assert.equal(ids.length, page.total)
  assert.deepEqual(graph.relations.backlinks.map(b => b.id), ids)
  for (const { from, to } of graph.relations.edges) {
    assert.ok(ids.includes(from) && ids.includes(to) && from !== to)
    assert.ok(graph.relations.backlinks.find(b => b.id === to).sources.includes(from))
  }
})

test('Anonymous visitors can browse the archive and memos but cannot access the editor', async () => {
  const session = await request(web + '/session')
  assert.equal(session.owner, false)
  assert.equal(typeof session.loginEnabled, 'boolean')
  assert.ok(session.csrfToken)
  await request(web + '/admin/posts', 401)
  const archive = await request(web + '/archive')
  const page = await request(web + '/notes?size=1')
  assert.equal(archive.reduce((total, m) => total + m.count, 0), page.total)
  const memos = await request(web + '/memos')
  assert.ok(memos.items.length <= memos.total)
  for (const path of ['/tags?kind=NOTE', '/tags?kind=MEMO', '/categories']) {
    const facets = await request(web + path)
    assert.ok(facets.every(f => f.count > 0 && f.name))
  }
  await request(web + '/tags?kind=unknown', 400)
})

test('Java rejects malformed parameters and paths', async () => {
  for (const suffix of ['?size=51', '?page=0', '?page=a', '?month=2026-13', '?tag=', '/bad_slug']) {
    await request(web + '/notes' + suffix, 400)
  }
})

// Opt in for a database containing the original sample data.
if (process.argv.includes('--seed')) {
  test('Sample search, combined filters and Markdown links', async () => {
    const page = await request(web + '/notes?q=散步&category=生活&month=2026-12&tag=散步')
    assert.deepEqual(page.items.map(n => n.slug), ['winter-walk'])
    assert.equal((await request(web + '/notes?q=铅笔')).items[0].slug, 'margins')
    assert.equal((await request(web + '/notes?q=%25')).total, 0)
    const note = await request(web + '/notes/links')
    assert.ok(note.bodyHtml.includes('href="/notes/margins"'))
    assert.equal(note.analysis.readingMinutes, 1)
  })

  test('The sample draft stays out of lists, search, direct links and graph', async () => {
    const page = await request(web + '/notes')
    assert.equal(page.total, 5)
    assert.ok(page.items.every(n => n.slug !== 'private-draft'))
    await request(web + '/notes/private-draft', 404)
    assert.equal((await request(web + '/notes?q=未发布的草稿')).total, 0)
    const graph = await request(web + '/graph')
    assert.deepEqual(graph.nodes.map(n => n.id), [1, 2, 3, 4, 5])
    assert.deepEqual(graph.relations.edges.map(e => [e.from, e.to]), [[1, 2], [2, 4], [3, 1], [4, 3], [5, 2]])
    assert.deepEqual(graph.relations.backlinks.find(b => b.id === 2).sources, [1, 5])
  })
}
