---
title: Vite 构建优化实践
date: 2026-10-16 14:20:00
excerpt: 从依赖预构建、代码分割到资源内联，整理 Vite 项目中常用的构建优化手段。
---

# 为什么选择 Vite

Vite 基于原生 ESM 提供开发服务器，冷启动速度非常快；生产构建则使用 Rollup，产物稳定可靠。

## 依赖预构建

Vite 会自动把 CommonJS 依赖转换为 ESM，并缓存到 `node_modules/.vite`。

```js
// vite.config.js
import { defineConfig } from 'vite'

export default defineConfig({
  optimizeDeps: {
    include: ['vue', 'vue-router', 'pinia'],
  },
})
```

## 路由懒加载

按路由拆分代码，可以显著减小首屏体积：

```js
const routes = [
  { path: '/', component: () => import('@/views/HomeView.vue') },
  { path: '/about/', component: () => import('@/views/AboutView.vue') },
]
```

## 构建分析

使用 `rollup-plugin-visualizer` 可以直观地查看产物构成。

- 找出体积过大的依赖
- 检查是否重复打包
- 评估代码分割效果

> 优化的第一步永远是测量，而不是猜测。

## 小结

1. 开启依赖预构建
2. 路由级别懒加载
3. 合理拆分第三方依赖
4. 持续关注构建体积
