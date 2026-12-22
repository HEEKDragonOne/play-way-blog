---
title: 开始使用 Fluid
date: 2026-11-20 10:00:00
updated: 2026-11-25 12:00:00
excerpt: Fluid 是一款优雅的 Material Design 风格 Hexo 主题，本篇文章介绍它的基本特性与使用方式，以及这次 Vue 3 重写的整体思路。
---

# 简介

Fluid 是基于 **Material Design** 风格的 Hexo 主题，提供了丰富的配置项、响应式布局、深色模式、本地搜索与代码高亮等能力。

这次我们将它从 EJS + Stylus 的静态模板，重写为 **Vite + Vue 3** 的单页应用，同时保持界面与交互的高度一致。

## 安装

如果你使用 Hexo，可以直接安装主题：

```bash
npm install --save hexo-theme-fluid
```

然后在站点配置中启用：

```yml
theme: fluid
```

## 核心特性

- 响应式布局，移动端使用九宫格菜单
- 深色模式，跟随系统或手动切换
- 本地搜索，支持关键词高亮
- 代码高亮与一键复制
- 文章目录、阅读进度、滚动视差

## 目录结构

| 目录 | 说明 |
| ---- | ---- |
| `layout` | EJS 页面模板 |
| `source/css` | Stylus 样式源码 |
| `source/js` | 主题交互脚本 |
| `languages` | 多语言文案 |

> 优雅、简洁、高效 —— 这是 Fluid 一直坚持的设计语言。

![Fluid](/img/default.jpg)

## 关于重写

重写过程中保留了原有的 CSS 类名与 DOM 结构，因此主题的视觉细节可以被完整复用。你可以在 [主题仓库](https://github.com/fluid-dev/hexo-theme-fluid) 中查看原始实现。
