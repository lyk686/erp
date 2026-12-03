import { defineConfig } from '@playwright/test'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
const artifacts=process.env.ERP_TEST_ARTIFACTS||join(tmpdir(),'chengchuan-erp-browser')
export default defineConfig({testDir:'./tests',globalSetup:'./tests/global-setup.ts',timeout:60000,expect:{timeout:10000},fullyParallel:false,workers:1,reporter:[['list'],['html',{outputFolder:join(artifacts,'report'),open:'never'}]],use:{baseURL:'http://127.0.0.1:18081',channel:'chrome',headless:true,reducedMotion:'reduce',viewport:{width:1440,height:1000},screenshot:'only-on-failure',trace:'retain-on-failure'},outputDir:join(artifacts,'results')})
