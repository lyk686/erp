import { test, expect } from '@playwright/test'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { readFileSync } from 'node:fs'

const screenshot = (name: string) => join(process.env.ERP_TEST_ARTIFACTS || join(tmpdir(), 'chengchuan-erp-browser'), 'screenshots', name)

test('sales BI reconciles metrics, supports drilldown and export, and fits desktop windows', async ({ page }) => {
  test.setTimeout(90000)
  page.setDefaultTimeout(10000)
  const errors: string[] = []
  page.on('pageerror', error => errors.push(error.message))
  await page.goto('/#bi')
  await page.getByRole('textbox', { name: '登录账号' }).fill('admin')
  await page.getByRole('textbox', { name: '登录密码' }).fill('123456')
  await page.getByRole('button', { name: '进入工作空间' }).click()
  await expect(page.getByRole('heading', { name: 'BI 分析中心', exact: true })).toBeVisible()
  const bi = page.locator('.sales-bi')
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await expect(bi.locator('.bi-metric').nth(0).locator('strong')).toHaveText('¥159.00')
  await expect(bi.locator('.bi-metric').nth(1).locator('strong')).toHaveText('¥318.00')
  await expect(bi.locator('.bi-metric').nth(2).locator('strong')).toHaveText('1')
  await expect(bi.locator('.bi-metric').nth(3).locator('strong')).toHaveText('¥159.00')
  await expect(bi.getByRole('img', { name: /发货、退货/ })).toBeVisible()
  await expect(bi.locator('#bi-details .el-table__body-wrapper tbody tr')).toHaveCount(2)
  await page.screenshot({ path: screenshot('bi-desktop.png'), fullPage: true })

  // 单店铺柱条位于绘图区中线，验证真实图表点击触发筛选。
  const shopChart = bi.getByRole('img', { name: '店铺净销售额排行，点击柱条筛选店铺' })
  const shopBox = (await shopChart.boundingBox())!
  await shopChart.click({ position: { x: 150, y: 24 + (shopBox.height - 59) / 2 } })
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await expect(bi.locator('.bi-applied')).toContainText('测试店铺')
  await bi.locator('.bi-ranking-panel').getByRole('button', { name: '七合一 USB-C 扩展坞', exact: true }).click()
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await expect(bi.locator('.bi-metric').first().locator('strong')).toHaveText('¥159.00')

  const summary = await (await page.request.get('/api/bi/overview')).json()
  await bi.getByRole('combobox', { name: '下钻时段' }).focus()
  await bi.getByRole('combobox', { name: '下钻时段' }).press('ArrowDown')
  await page.getByRole('option', { name: summary.to, exact: true }).click()
  await expect(bi.getByRole('button', { name: '返回完整区间' })).toBeVisible()
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  const [download] = await Promise.all([
    page.waitForEvent('download'), bi.getByRole('button', { name: '导出当前明细' }).click()
  ])
  const csv = readFileSync((await download.path())!, 'utf8')
  expect(csv).toContain('业务类型,业务时间')
  expect(csv.split(/\r?\n/).filter(Boolean)).toHaveLength(3)
  expect(csv).toContain('"318.00"')
  expect(csv).toContain('"-159.00"')
  await bi.locator('#bi-details').getByRole('button', { name: '查看单据', exact: true }).first().click()
  await expect(page.getByRole('heading', { name: '商品明细', exact: true })).toBeVisible()
  await page.getByRole('button', { name: '关闭详情' }).click()
  await bi.getByRole('button', { name: '返回完整区间' }).click()
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await bi.getByRole('radiogroup', { name: '趋势粒度' }).getByText('月', { exact: true }).click()
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await expect(bi.locator('.bi-metric').first().locator('strong')).toHaveText('¥159.00')

  for (const viewport of [{ width: 1280, height: 800 }, { width: 1920, height: 1080 }]) {
    await page.setViewportSize(viewport)
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBeTruthy()
    await page.evaluate(() => scrollTo(0, 0))
    await page.screenshot({ path: screenshot(`apple-bi-${viewport.width}.png`), fullPage: true })
  }
  await page.setViewportSize({ width: 1440, height: 1000 })
  await bi.getByRole('button', { name: '重置', exact: true }).click()
  await expect(bi.locator('.el-loading-mask:visible')).toHaveCount(0)
  await bi.getByPlaceholder('开始日期', { exact: true }).fill('2020-01-01')
  await bi.getByPlaceholder('结束日期', { exact: true }).fill('2020-01-03')
  await bi.getByPlaceholder('结束日期', { exact: true }).press('Enter')
  await bi.getByRole('button', { name: '查询分析' }).click()
  await expect(bi.getByText('该区间暂无发货或验收退货', { exact: true })).toBeVisible()
  await expect(bi.locator('.bi-metric').first().locator('strong')).toHaveText('¥0.00')
  expect(errors).toEqual([])
})

test('viewer can inspect BI without business write actions', async ({ page }) => {
  await page.goto('/#bi')
  await page.getByRole('textbox', { name: '登录账号' }).fill('viewer')
  await page.getByRole('textbox', { name: '登录密码' }).fill('123456')
  await page.getByRole('button', { name: '进入工作空间' }).click()
  await expect(page.getByRole('heading', { name: 'BI 分析中心', exact: true })).toBeVisible()
  await expect(page.locator('.sales-bi .el-loading-mask:visible')).toHaveCount(0)
  await page.locator('#bi-details').getByRole('button', { name: '查看单据', exact: true }).first().click()
  await expect(page.locator('.detail-actions')).toHaveCount(0)
  await expect(page.getByRole('heading', { name: '商品明细', exact: true })).toBeVisible()
})
