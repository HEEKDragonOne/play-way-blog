---
title: 用 CSS 变量实现深色模式
date: 2026-09-24 20:10:00
excerpt: 使用 CSS 自定义属性与 prefers-color-scheme 媒体查询，实现平滑切换的深色模式。
---

# 深色模式

深色模式不只是把背景变黑，还需要重新调整文字、边框、阴影与代码高亮的对比度。

## 定义变量

```css
:root {
  --body-bg-color: #eee;
  --board-bg-color: #fff;
  --text-color: #3c4858;
  --line-color: #eaecef;
}

[data-user-color-scheme='dark'] {
  --body-bg-color: #181c27;
  --board-bg-color: #252d38;
  --text-color: #c4c6c9;
  --line-color: #435266;
}
```

## 跟随系统

```css
@media (prefers-color-scheme: dark) {
  :root {
    --body-bg-color: #181c27;
  }
}
```

## 平滑过渡

给颜色相关的属性添加过渡，可以让切换更加自然：

```css
body {
  transition: color 0.2s ease-in-out, background-color 0.2s ease-in-out;
}
```

> 记住要同时处理图片、代码块与第三方组件的配色。

## 用户偏好

把用户的选择保存到 `localStorage`，下次访问时优先使用用户的选择：

```js
const key = 'Fluid_Color_Scheme'
localStorage.setItem(key, 'dark')
```
