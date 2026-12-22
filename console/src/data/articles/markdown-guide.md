---
title: Markdown 写作与排版指南
date: 2026-09-08 11:00:00
excerpt: 一份覆盖标题、列表、引用、表格、代码块与图片的 Markdown 写作示例，用于检查文章排版效果。
---

# Markdown 写作指南

这是一篇用于检查排版效果的示例文章，几乎覆盖了常用的 Markdown 语法。

## 标题层级

### 三级标题

#### 四级标题

##### 五级标题

###### 六级标题

## 文本样式

这是 **加粗**、*斜体*、~~删除线~~ 与 `行内代码` 的示例。

## 列表

### 无序列表

- 响应式布局
- 深色模式
- 本地搜索
  - 支持关键词高亮
  - 支持内容摘要

### 有序列表

1. 安装依赖
2. 启动开发服务器
3. 构建生产环境

## 引用

> 好的设计是尽可能少的设计。
>
> —— Dieter Rams

## 表格

| 功能 | 状态 | 说明 |
| ---- | ---- | ---- |
| 深色模式 | 已完成 | 跟随系统 |
| 本地搜索 | 已完成 | 标题与正文 |
| 图片预览 | 已完成 | 点击放大 |

## 代码

```html
<div id="board">
  <article class="post-content">
    <h1>标题</h1>
  </article>
</div>
```

```css
#board {
  margin-top: -2rem;
  border-radius: 0.5rem;
  background-color: var(--board-bg-color);
}
```

```js
const posts = await loadPosts()
console.log(`共 ${posts.length} 篇文章`)
```

## 图片

![Fluid 主题](/img/default.jpg)

## 链接

访问 [Fluid 官方文档](https://hexo.fluid-dev.com/docs/) 了解更多配置项。

---

以上就是全部示例内容。
