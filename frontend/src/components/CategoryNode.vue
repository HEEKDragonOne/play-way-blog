<template>
  <div :class="[depth <= 0 ? 'category' : 'category-sub', 'row', 'nomargin-x']">
    <a
      :class="[
        depth <= 0 ? 'category-item' : 'category-subitem',
        'list-group-item',
        'category-item-action',
        'col-10',
        'col-md-11',
        'col-xm-11',
        { collapsed: !expanded },
      ]"
      :title="node.name"
      :href="`#${collapseId}`"
      role="tab"
      :aria-expanded="expanded"
      @click.prevent="expanded = !expanded"
    >
      {{ node.name }}
      <span v-if="!showCountLink" class="list-group-count">({{ node.articles.length }})</span>
      <span v-else class="list-group-count"></span>
      <i class="iconfont icon-arrowright"></i>
    </a>

    <router-link
      v-if="showCountLink"
      :to="node.path"
      class="category-count col-2 col-md-1 col-xm-1"
    >
      <i class="iconfont icon-articles"></i>
      <span>{{ node.articles.length }}</span>
    </router-link>

    <div
      :id="collapseId"
      class="category-collapse collapse"
      :class="{ show: expanded }"
      role="tabpanel"
    >
      <div v-if="visibleArticles.length" class="category-post-list">
        <router-link
          v-for="article in visibleArticles"
          :key="article.ltUuid"
          :to="articleUrl(article)"
          :title="article.title"
          class="list-group-item list-group-item-action"
          :class="{ active: article.ltUuid === activeLtUuid }"
        >
          <span class="category-post">{{ article.title }}</span>
        </router-link>

        <router-link
          v-if="hasMore"
          :to="node.path"
          class="list-group-item list-group-item-action"
        >
          <span class="category-post">More...</span>
        </router-link>
      </div>

      <CategoryNode
        v-for="child in node.children"
        :key="child.path"
        :node="child"
        :depth="depth + 1"
        :article-limit="articleLimit"
        :show-count-link="showCountLink"
        :active-lt-uuid="activeLtUuid"
        :expanded-names="expandedNames"
      />
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { articleUrl } from '@/data'

defineOptions({ name: 'CategoryNode' })

const props = defineProps({
  node: { type: Object, required: true },
  depth: { type: Number, default: 0 },
  articleLimit: { type: Number, default: 0 },
  showCountLink: { type: Boolean, default: true },
  activeLtUuid: { type: String, default: '' },
  expandedNames: { type: Array, default: () => [] },
})

const collapseId = computed(
  () => `collapse-${props.node.name.replace(/[^\w\u4e00-\u9fa5]/g, '-')}-${props.depth}`,
)

const expanded = ref(props.expandedNames.includes(props.node.name))

const visibleArticles = computed(() => {
  const articles = props.node.directArticles || []
  if (!props.articleLimit || props.articleLimit <= 0) return articles
  return articles.slice(0, props.articleLimit)
})

const hasMore = computed(() => {
  return props.articleLimit > 0 && (props.node.directArticles || []).length > props.articleLimit
})
</script>
