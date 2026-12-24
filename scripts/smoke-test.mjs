// 零依赖冒烟测试：检查服务健康、核心接口与浏览器关键页面
import { spawn } from 'node:child_process'
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'

const API = 'http://127.0.0.1:8080/api'
const WEB = 'http://localhost:5173'
const AI = 'http://127.0.0.1:5000'
const CDP_PORT = 9333
const EDGE_CANDIDATES = [
  process.env.EDGE_PATH,
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
].filter(Boolean)

const results = []
function check(name, ok, detail = '') {
  results.push({ name, ok, detail })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${detail ? '  ' + detail : ''}`)
}

async function getJson(url, options) {
  const res = await fetch(url, options)
  const json = await res.json()
  return { status: res.status, ...json }
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

async function connectBrowser() {
  const edge = EDGE_CANDIDATES.find((p) => fs.existsSync(p))
  if (!edge) {
    throw new Error('未找到 Edge 或 Chrome 浏览器')
  }
  const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'lf-smoke-'))
  const proc = spawn(
    edge,
    [
      '--headless=new',
      `--remote-debugging-port=${CDP_PORT}`,
      `--user-data-dir=${profile}`,
      '--disable-gpu',
      '--window-size=1400,900',
      'about:blank',
    ],
    { stdio: 'ignore' },
  )
  let version = null
  for (let i = 0; i < 30; i += 1) {
    try {
      version = await fetch(`http://127.0.0.1:${CDP_PORT}/json/version`).then((r) => r.json())
      if (version) break
    } catch {
      await sleep(300)
    }
  }
  if (!version) {
    proc.kill()
    throw new Error('浏览器调试端口未就绪')
  }
  const targets = await fetch(`http://127.0.0.1:${CDP_PORT}/json/list`).then((r) => r.json())
  const page = targets.find((t) => t.type === 'page')
  const ws = new WebSocket(page.webSocketDebuggerUrl)
  await new Promise((resolve, reject) => {
    ws.onopen = resolve
    ws.onerror = reject
  })
  let id = 0
  const pending = new Map()
  const loadedListeners = []
  ws.onmessage = (event) => {
    const msg = JSON.parse(event.data)
    if (msg.id && pending.has(msg.id)) {
      const { resolve, reject } = pending.get(msg.id)
      pending.delete(msg.id)
      if (msg.error) reject(new Error(JSON.stringify(msg.error)))
      else resolve(msg.result)
    } else if (msg.method === 'Page.loadEventFired') {
      loadedListeners.splice(0).forEach((fn) => fn())
    }
  }
  const send = (method, params = {}) =>
    new Promise((resolve, reject) => {
      const mid = ++id
      pending.set(mid, { resolve, reject })
      ws.send(JSON.stringify({ id: mid, method, params }))
    })
  await send('Page.enable')
  await send('Runtime.enable')
  await send('Emulation.setDeviceMetricsOverride', { width: 1400, height: 900, deviceScaleFactor: 1, mobile: false })

  async function goto(url, waitMs = 1600) {
    const loaded = new Promise((resolve) => loadedListeners.push(resolve))
    await send('Page.navigate', { url })
    await Promise.race([loaded, sleep(7000)])
    await sleep(waitMs)
  }
  async function evaluate(expression) {
    const res = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
    if (res.exceptionDetails) throw new Error('页面脚本执行失败')
    return res.result.value
  }
  function close() {
    try {
      ws.close()
    } catch {
      // 忽略关闭异常
    }
    proc.kill()
    try {
      fs.rmSync(profile, { recursive: true, force: true })
    } catch {
      // 忽略临时目录清理异常
    }
  }
  return { goto, evaluate, close }
}

async function main() {
  // 服务健康
  try {
    const health = await getJson(`${AI}/health`)
    check('AI 服务健康', health.code === 0 && health.data.status === 'ok', `reranker=${health.data.reranker}`)
  } catch (e) {
    check('AI 服务健康', false, e.message)
  }

  let searchOk = false
  try {
    const res = await fetch(`${API}/search?type=lost&query=${encodeURIComponent('水杯')}&size=5`)
    const body = await res.json()
    searchOk = res.status === 200 && body.code === 0 && body.data.total > 0
    check('语义搜索接口', searchOk, `total=${body.data?.total} fallback=${body.data?.fallback}`)
  } catch (e) {
    check('语义搜索接口', false, e.message)
  }

  // 演示账号
  let chen = null
  let admin = null
  try {
    chen = (await getJson(`${API}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'chen_yu', password: 'demo1234' }),
    })).data
    admin = (await getJson(`${API}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'night_admin', password: 'demo1234' }),
    })).data
    check('演示账号登录', Boolean(chen?.token && admin?.token))
  } catch (e) {
    check('演示账号登录', false, e.message)
  }

  let browser = null
  try {
    browser = await connectBrowser()
    await browser.goto(`${WEB}/`)
    const title = await browser.evaluate('document.title')
    const brand = await browser.evaluate(`document.querySelector('.brand-name')?.innerText || ''`)
    check('首页标题与品牌', title === '小火龙招领处' && brand === '小火龙招领处', `${title} / ${brand}`)

    await browser.goto(`${WEB}/search?keyword=${encodeURIComponent('水杯')}`, 800)
    let resultLine = ''
    for (let i = 0; i < 16; i += 1) {
      await sleep(500)
      resultLine = await browser.evaluate(`document.body.innerText.match(/找到 \\d+ 件相关失物/)?.[0] || ''`)
      if (/找到 [1-9]\d* 件相关失物/.test(resultLine)) {
        break
      }
    }
    check('搜索页展示语义结果', /找到 [1-9]\d* 件相关失物/.test(resultLine), resultLine)

    if (chen) {
      await browser.evaluate(`localStorage.clear(); localStorage.setItem('lf_token', ${JSON.stringify(chen.token)}); localStorage.setItem('lf_user', ${JSON.stringify(JSON.stringify(chen.user))});`)
      await browser.goto(`${WEB}/me`, 1000)
      const meText = await browser.evaluate('document.body.innerText')
      check('个人中心已登录', meText.includes('陈屿') && meText.includes('我的认领'))

      await browser.goto(`${WEB}/messages`, 1000)
      const msgText = await browser.evaluate('document.body.innerText')
      check('私聊页面打开', msgText.includes('站内私聊') || msgText.includes('私聊'))

      const mine = await getJson(`${API}/seek-posts/mine?size=20`, {
        headers: { Authorization: `Bearer ${chen.token}` },
      })
      const ownedSeek = (mine.data?.list || []).find((s) => s.status === 'SEARCHING') || mine.data?.list?.[0]
      if (ownedSeek) {
        const seekMatches = await getJson(`${API}/seek-posts/${ownedSeek.id}/matches`)
        if ((seekMatches.data || []).length > 0) {
          await browser.goto(`${WEB}/seek-posts/${ownedSeek.id}`, 1200)
          const detailText = await browser.evaluate('document.body.innerText')
          check('线索反馈按钮显示', detailText.includes('这条线索对你有帮助吗'))
        }
      }
    }
    if (admin) {
      await browser.evaluate(`localStorage.clear(); localStorage.setItem('lf_token', ${JSON.stringify(admin.token)}); localStorage.setItem('lf_user', ${JSON.stringify(JSON.stringify(admin.user))});`)
      await browser.goto(`${WEB}/admin`, 1200)
      const adminText = await browser.evaluate('document.body.innerText')
      check('管理后台打开', adminText.includes('小火龙控制台'))
    }
  } catch (e) {
    check('浏览器冒烟测试', false, e.message)
  } finally {
    browser?.close()
  }

  const failed = results.filter((r) => !r.ok)
  console.log(`\n冒烟测试完成：${results.length - failed.length}/${results.length} 通过`)
  process.exit(failed.length === 0 ? 0 : 1)
}

main()
