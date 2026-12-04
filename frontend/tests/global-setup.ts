import { request } from '@playwright/test'
import { execFileSync, spawn } from 'node:child_process'
import { existsSync, readFileSync, mkdtempSync, openSync, writeFileSync, unlinkSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { resolve, join } from 'node:path'
import { randomUUID } from 'node:crypto'

/** 浏览器测试只连接自己创建的随机库，不在用户业务库里新增测试单据。 */
export default async function globalSetup() {
  const root = resolve('..')
  const database = 'chengchuan_erp_test_' + randomUUID().replaceAll('-', '')
  const directory = mkdtempSync(join(tmpdir(), 'chengchuan-erp-e2e-'))
  const mysql = process.env.ERP_MYSQL_CLIENT || ['D:/develop/mysql/mysql-8.0.26-winx64/bin/mysql.exe', 'mysql'].find(p => p === 'mysql' || existsSync(p))!
  const host = process.env.ERP_TEST_DB_HOST || '127.0.0.1'
  const port = process.env.ERP_TEST_DB_PORT || '3306'
  const user = process.env.ERP_TEST_DB_USER || 'root'
  const password = process.env.ERP_TEST_DB_PASSWORD || 'root'
  const config = join(directory, 'client.cnf')
  writeFileSync(config, `[client]\nhost=${host}\nport=${port}\nuser=${user}\npassword="${password.replaceAll('\\','\\\\').replaceAll('"','\\"')}"\ndefault-character-set=utf8mb4\n`)
  const sql = (statement: string) => execFileSync(mysql, [`--defaults-extra-file=${config}`], { input: statement, stdio: ['pipe', 'pipe', 'pipe'], windowsHide: true })
  let child: ReturnType<typeof spawn> | undefined
  const cleanup = async () => {
    if (child && child.exitCode === null) {
      child.kill()
      await new Promise<void>(resolve => { if(child!.exitCode!==null)resolve();else child!.once('exit',()=>resolve()) })
    }
    if (!/^chengchuan_erp_test_[a-f0-9]{32}$/.test(database)) throw new Error('Invalid test database name')
    sql(`DROP DATABASE IF EXISTS \`${database}\`;`)
    unlinkSync(config)
  }
  try {
    sql(`CREATE DATABASE \`${database}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; USE \`${database}\`;\n` + readFileSync(join(root, 'sql/schema.sql'), 'utf8') + '\n' + readFileSync(join(root, 'sql/init-admin.sql'), 'utf8'))
    const javaLog = openSync(join(directory, 'backend.log'), 'a')
    child = spawn('java', ['-Dfile.encoding=UTF-8', '-jar', join(root, 'backend/target/erp-1.0.0.jar'), '--server.port=18081'], {
      cwd: root, windowsHide: true, stdio: ['ignore', javaLog, javaLog],
      env: { ...process.env, ERP_DB_URL: `jdbc:mysql://${host}:${port}/${database}?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai`, ERP_DB_USER: user, ERP_DB_PASSWORD: password }
    })
    let ready = false
    for(let i=0;i<90;i++) {
      if(child.exitCode!==null)throw new Error('Test backend exited. See '+join(directory,'backend.log'))
      try { const r=await fetch('http://127.0.0.1:18081/api/health');if(r.ok){ready=true;break} }catch{}
      await new Promise(resolve=>setTimeout(resolve,500))
    }
    if(!ready)throw new Error('Test backend failed to start')
    const client=await request.newContext({baseURL:'http://127.0.0.1:18081'})
    let csrf=(await (await client.get('/api/auth/csrf')).json()).token
    const logged=await client.post('/api/auth/login',{form:{username:'admin',password:'123456'},headers:{'X-CSRF-TOKEN':csrf}})
    if(!logged.ok())throw new Error('Test login failed')
    csrf=(await (await client.get('/api/auth/csrf')).json()).token
    async function post(path:string,data:Record<string,unknown>){const r=await client.post('/api'+path,{data,headers:{'X-CSRF-TOKEN':csrf,'Idempotency-Key':randomUUID()}});if(!r.ok())throw new Error(path+': '+await r.text());return r.json()}
    async function master(kind:string,code:string,name:string){return (await post('/masters',{kind,code,name,active:true})).id}
    await master('CATEGORY','DIGITAL','数码配件');await master('UNIT','PIECE','件')
    await master('SUPPLIER','SUP-001','深圳优品供应链')
    const warehouse=await master('WAREHOUSE','WH-001','深圳中心仓')
    const customer=await master('CUSTOMER','CUS-001','测试客户')
    const shop=await master('SHOP','SHOP-001','测试店铺')
    const product=(await post('/products',{code:'CC-HUB-01',name:'七合一 USB-C 扩展坞',category:'数码配件',unit:'件',purchase_price:89,sale_price:159,safety_stock:10,active:true})).id
    await post('/inventory/count',{warehouse_id:warehouse,product_id:product,qty:20,reason:'浏览器测试专用库存'})
    await post('/orders',{customer_id:customer,shop_id:shop,warehouse_id:warehouse,external_no:'DEMO-202611-009',address:'浏览器自动化测试地址',lines:[{product_id:product,qty:1,price:159}]})
    const channel=await master('CHANNEL','BI-CHANNEL','测试物流')
    const order=await post('/orders',{customer_id:customer,shop_id:shop,warehouse_id:warehouse,external_no:'BI-SALES-001',address:'BI浏览器测试地址',lines:[{product_id:product,qty:2,price:159}]})
    await post(`/orders/${order.id}/approve`,{})
    const orderDetail=await (await client.get(`/api/detail/orders/${order.id}`)).json()
    const shipment=orderDetail.shipments[0]
    await post(`/shipments/${shipment.id}/pick`,{})
    await post(`/shipments/${shipment.id}/ship`,{channel_id:channel,tracking_no:'BI-TRACK-001'})
    const returned=await post('/returns',{order_id:order.id,reason:'BI测试退货',lines:[{line_id:orderDetail.lines[0].id,qty:1}]})
    await post(`/returns/${returned.id}/approve`,{})
    const returnDetail=await (await client.get(`/api/detail/returns/${returned.id}`)).json()
    await post(`/returns/${returned.id}/receive`,{lines:[{line_id:returnDetail.lines[0].id,good_qty:1,damaged_qty:0}]})
    await post('/users',{username:'viewer',display_name:'只读观察员',role:'VIEWER',password:'123456'})
    for (const role of ['SALES','OPERATOR','BUYER','WAREHOUSE','AFTER_SALES','FINANCE']) await post('/users',{username:role.toLowerCase(),display_name:role,role,password:'123456'})
    await client.dispose()
    return cleanup
  } catch(error) { await cleanup(); throw error }
}
