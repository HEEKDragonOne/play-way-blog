---
title: Material Design 的层次与阴影
date: 2026-10-28 18:00:00
excerpt: 从阴影与卡片出发，理解 Material Design 如何通过高度（Elevation）建立清晰的视觉层次。
---

# 阴影与高度

Material Design 通过阴影表达元素的高度，让界面拥有类似现实世界的空间感。

## 高度层级

| 层级 | 使用场景 | 阴影强度 |
| ---- | -------- | -------- |
| 1dp | 卡片 | 小 |
| 4dp | 悬浮按钮 | 中 |
| 8dp | 底部导航 | 大 |
| 24dp | 对话框 | 最大 |

## 卡片

卡片是最常见的 Material 组件，它把内容组织在一个有边界的容器中。

```css
.card {
  border-radius: 0.5rem;
  background-color: #fff;
  box-shadow: 0 12px 15px 0 rgba(0, 0, 0, 0.24);
}
```

## 动效

阴影的过渡应该平滑，避免突兀的变化：

```css
.card {
  transition: box-shadow 0.2s ease-in-out;
}
```

> 好的阴影是“看不见”的，用户只会感受到层次，而不会注意到阴影本身。

![示例图片](/img/default.png)
