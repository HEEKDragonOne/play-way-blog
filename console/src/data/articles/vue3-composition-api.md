---
title: Vue 3 组合式 API 学习笔记
date: 2026-11-12 09:30:00
excerpt: 记录 Vue 3 Composition API 的常用写法与最佳实践，包括 ref、computed、watch 与生命周期。
---

# 组合式 API

使用 `setup` 语法糖可以让代码更加简洁，逻辑也更容易复用。

```js
import { ref, computed, watch } from 'vue'

const count = ref(0)
const double = computed(() => count.value * 2)

watch(count, (value) => {
  console.log('count changed:', value)
})
```

## 响应式基础

`ref` 适合处理基本类型，`reactive` 适合处理对象。需要注意解构 `reactive` 会丢失响应性。

```js
import { reactive, toRefs } from 'vue'

const state = reactive({ name: 'Fluid', stars: 100 })
const { name } = toRefs(state)
```

### ref 与 reactive 的差异

- `ref` 通过 `.value` 访问
- `reactive` 直接访问属性
- 模板中会自动解包 `ref`

## 生命周期

组合式 API 使用 `onMounted`、`onUnmounted` 等函数注册生命周期钩子。

```js
import { onMounted, onUnmounted } from 'vue'

onMounted(() => {
  window.addEventListener('scroll', onScroll)
})

onUnmounted(() => {
  window.removeEventListener('scroll', onScroll)
})
```

> 把相关的逻辑放在一起，是组合式 API 最大的价值。
