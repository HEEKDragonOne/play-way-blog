import { reactive } from 'vue'
import { formatYear } from '@/utils/date'

/** 前台数据层 */

/** 全部已发布文章（前端归一化格式），按日期倒序由 store 填充 */
export const articlesByDate = reactive([])
/** 置顶优先 + 日期倒序 */
export const sortedArticles = reactive([])
/** ltUuid -> article */
export const articleMap = reactive(new Map())
/** 分类树（按文章分类路径构建） */
export const categoryTree = reactive([])
/** 标签云（按文章标签构建） */
export const tags = reactive([])
/** 归档分组 */
export const archiveGroups = reactive([])

export function articleUrl(article) {
  const [year, month, day] = article.date.split(' ')[0].split('-')
  return `/${year}/${month}/${day}/${article.ltUuid}/`
}

function createCategoryNode(name) {
  return {
    name,
    path: `/categories/${encodeURIComponent(name)}/`,
    articles: [],
    directArticles: [],
    children: [],
    childMap: new Map(),
  }
}

function finalize(nodeMap) {
  return [...nodeMap.values()]
    .map((node) => {
      const children = finalize(node.childMap)
      delete node.childMap
      return { ...node, children }
    })
    .sort((a, b) => (a.name > b.name ? 1 : a.name < b.name ? -1 : 0))
}

export function findCategory(name, nodes = categoryTree) {
  for (const node of nodes) {
    if (node.name === name) return node
    const found = findCategory(name, node.children)
    if (found) return found
  }
  return null
}

export function findTag(name) {
  return tags.find((item) => item.name === name) || null
}

/**
 * 用加载到的文章重建所有派生数据（原地更新，保持响应式引用）。
 * @param {Array} articleList 前端归一化格式的文章数组
 */
export function hydrate(articleList) {
  // 基础列表：按日期倒序
  const byDate = [...articleList].sort((a, b) => {
    if (b.date !== a.date) return b.date > a.date ? 1 : -1
    return 0
  })

  const sorted = [...articleList].sort((a, b) => {
    if (b.sticky !== a.sticky) return b.sticky - a.sticky
    if (b.date !== a.date) return b.date > a.date ? 1 : -1
    return 0
  })

  // Map
  const map = new Map()
  for (const article of articleList) map.set(String(article.ltUuid), article)

  // 分类树（按文章 categories 名称路径）
  const categoryRootMap = new Map()
  for (const article of byDate) {
    let siblings = categoryRootMap
    const names = article.categories || []
    for (const [index, name] of names.entries()) {
      let node = siblings.get(name)
      if (!node) {
        node = createCategoryNode(name)
        siblings.set(name, node)
      }
      node.articles.push(article)
      if (index === names.length - 1) node.directArticles.push(article)
      siblings = node.childMap
    }
  }
  const categoryNodes = finalize(categoryRootMap).sort((a, b) => {
    if (b.articles.length !== a.articles.length) return b.articles.length - a.articles.length
    return a.name.localeCompare(b.name, 'zh-CN')
  })

  // 标签
  const tagMap = new Map()
  for (const article of byDate) {
    for (const name of article.tags || []) {
      let tag = tagMap.get(name)
      if (!tag) {
        tag = {
          name,
          path: `/tags/${encodeURIComponent(name)}/`,
          articles: [],
        }
        tagMap.set(name, tag)
      }
      tag.articles.push(article)
    }
  }
  const tagList = [...tagMap.values()].sort((a, b) => {
    if (b.articles.length !== a.articles.length) return b.articles.length - a.articles.length
    return a.name.localeCompare(b.name, 'zh-CN')
  })

  // 归档
  const groups = []
  for (const article of byDate) {
    const year = formatYear(article.date)
    let group = groups.find((item) => item.year === year)
    if (!group) {
      group = { year, articles: [] }
      groups.push(group)
    }
    group.articles.push(article)
  }

  // 原地替换，保持引用不变
  replaceAll(articlesByDate, byDate)
  replaceAll(sortedArticles, sorted)
  replaceMap(articleMap, map)
  replaceAll(categoryTree, categoryNodes)
  replaceAll(tags, tagList)
  replaceAll(archiveGroups, groups)
}

function replaceAll(target, source) {
  target.splice(0, target.length, ...source)
}

function replaceMap(target, source) {
  target.clear()
  for (const [key, value] of source) target.set(key, value)
}
