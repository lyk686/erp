import { test, expect } from '@playwright/test'
import { join } from 'node:path'
import { tmpdir } from 'node:os'

const cases = [
  { role: 'sales', title: '销售订单', areas: ['订单业务', '仓储履约'], allowed: '/api/orders', denied: '/api/settlements', create: true, sync: false },
  { role: 'operator', title: 'BI 分析中心', areas: ['经营分析', '订单业务', '仓储履约'], allowed: '/api/bi/overview', denied: '/api/purchases', create: false, sync: true },
  { role: 'buyer', title: '采购管理', areas: ['订单业务', '仓储履约', '基础设置'], allowed: '/api/purchases', denied: '/api/orders' },
  { role: 'warehouse', title: '库存仓储', areas: ['订单业务', '仓储履约'], allowed: '/api/inventory', denied: '/api/settlements' },
  { role: 'after_sales', title: '售后服务', areas: ['订单业务'], allowed: '/api/returns', denied: '/api/bi/overview' },
  { role: 'finance', title: '收支结算', areas: ['收支结算'], allowed: '/api/settlements', denied: '/api/orders' }
]

for (const scenario of cases) {
  test(`${scenario.role} sees department workspace and cannot bypass API permissions`, async ({ page }) => {
    const errors: string[] = [], forbidden: string[] = []
    page.on('pageerror', error => errors.push(error.message))
    page.on('response', response => { if (response.status() === 403) forbidden.push(response.url()) })
    await page.goto('/')
    await page.getByRole('textbox', { name: '登录账号' }).fill(scenario.role)
    await page.getByRole('textbox', { name: '登录密码' }).fill('123456')
    await page.getByRole('button', { name: '进入工作空间' }).click()
    await expect(page.getByRole('heading', { name: scenario.title, exact: true })).toBeVisible()
    await expect(page.locator('.el-loading-mask:visible')).toHaveCount(0)
    const navigation = page.locator('aside nav')
    await expect(navigation.getByRole('button')).toHaveCount(scenario.areas.length)
    for (const name of scenario.areas) await expect(navigation.getByRole('button', { name, exact: true })).toBeVisible()
    expect(forbidden).toEqual([]) // 登录和默认页面不能偷偷请求无权读取的工作台或业务数据。
    expect((await page.request.get(scenario.allowed)).status()).toBe(200)
    expect((await page.request.get(scenario.denied)).status()).toBe(403)
    expect((await page.request.get('/api/export/settlements')).status()).toBe(scenario.role === 'finance' ? 200 : 403)
    expect((await page.request.get('/api/users')).status()).toBe(403)
    if (scenario.role === 'sales' || scenario.role === 'operator') {
      await navigation.getByRole('button', { name: '订单业务', exact: true }).click()
      await expect(page.getByRole('button', { name: '新建订单', exact: true })).toHaveCount(scenario.create ? 1 : 0)
      await expect(page.getByRole('button', { name: '模拟同步', exact: true })).toHaveCount(scenario.sync ? 1 : 0)
    }
    if (scenario.role === 'buyer') {
      await navigation.getByRole('button', { name: '仓储履约', exact: true }).click()
      await expect(page.getByRole('button', { name: '库存盘点', exact: true })).toHaveCount(0)
    }
    if (scenario.role === 'warehouse') await expect(page.getByRole('button', { name: '库存盘点', exact: true })).toBeVisible()
    if (scenario.role === 'finance') await expect(page.getByRole('textbox', { name: '搜索订单', exact: true })).toHaveCount(0)
    await page.goto('/#system')
    await expect(page.getByRole('heading', { name: scenario.title, exact: true })).toBeVisible()
    await expect(page.getByRole('button', { name: '团队与权限', exact: true })).toHaveCount(0)
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy()
    await page.screenshot({ path: join(process.env.ERP_TEST_ARTIFACTS || join(tmpdir(), 'chengchuan-erp-browser'), 'screenshots', `permissions-${scenario.role}.png`), fullPage: true })
    expect(errors).toEqual([])
  })
}
