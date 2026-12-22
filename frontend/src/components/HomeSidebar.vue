<script setup>
/** 首页右侧信息侧边栏 */
import { computed } from 'vue'
import { site, about } from '@/config/site'
import { sortedArticles, articleUrl } from '@/data'
import { renderMarkdownLite } from '@/utils/markdownLite'
import { useBlogStore } from '@/stores/blog'

const props = defineProps({
  config: {
    type: Object,
    default: () => ({}),
  },
})

const blog = useBlogStore()

const displayName = computed(() => props.config.profileName || site.author)
const slogan = computed(() => props.config.profileSlogan || site.slogan)
const noticeText = computed(() => props.config.noticeText || '')
const noticeHtml = computed(() => renderMarkdownLite(noticeText.value))
const followUrl = computed(() => props.config.followUrl || '/about/')
/** 关注按钮图标：取关于页社交链接配置的第一项，未配置时兜底 GitHub */
const followIconClass = computed(() => about.icons?.[0]?.class || 'iconfont-social icon-github-fill')

/** 站点统计：全部来自后端聚合接口，前端只展示 */
const articleCount = computed(() => blog.stats.articleCount ?? 0)
const tagCount = computed(() => blog.stats.tagCount ?? 0)
const categoryCount = computed(() => blog.stats.categoryCount ?? 0)
const visits = computed(() => blog.stats.visits ?? 0)
const totalViews = computed(() => blog.stats.totalViews ?? 0)
const runningDays = computed(() => blog.stats.runningDays ?? 0)
const lastUpdate = computed(() => blog.stats.lastUpdate || '—')
const visitors = computed(() => blog.stats.visitors ?? 0)

/** 最热文章：列表本身仍需文章数据，按阅读量降序取前 N 篇 */
const hotArticles = computed(() =>
  [...sortedArticles]
    .sort((a, b) => Number(b.views || 0) - Number(a.views || 0))
    .slice(0, Math.max(1, Number(props.config.latestCount) || 5)),
)

</script>

<template>
  <aside class="home-sidebar">
    <!-- 博主卡片 -->
    <section v-if="config.profileEnabled" class="widget-card profile-card">
      <img class="profile-avatar" :src="about.avatar" :alt="displayName" />
      <h3 class="profile-name">{{ displayName }}</h3>
      <p class="profile-slogan">{{ slogan }}</p>
      <div class="profile-stats">
        <div>
          <span>文章</span>
          <strong>{{ articleCount }}</strong>
        </div>
        <div>
          <span>标签</span>
          <strong>{{ tagCount }}</strong>
        </div>
        <div>
          <span>分类</span>
          <strong>{{ categoryCount }}</strong>
        </div>
      </div>
      <a class="follow-btn" :href="followUrl" target="_blank" rel="noopener">
        <i :class="followIconClass"></i>
        关注 Follow
      </a>
      <div class="profile-socials">
        <a
          v-for="(item, index) in about.icons"
          :key="`${item.link}-${index}`"
          :href="item.link"
          :title="item.tip"
          target="_blank"
          rel="noopener"
        >
          <i :class="item.class"></i>
        </a>
      </div>
    </section>

    <!-- 公告 -->
    <section v-if="config.noticeEnabled && noticeText" class="widget-card notice-card">
      <h3 class="widget-title"><i class="iconfont icon-list"></i> 公告</h3>
      <!-- 公告支持 Markdown，渲染后用 markdown-body 复用正文样式 -->
      <!-- eslint-disable-next-line vue/no-v-html -->
      <div class="notice-text markdown-body" v-html="noticeHtml"></div>
    </section>

    <!-- 最热文章 -->
    <section v-if="config.latestEnabled" class="widget-card latest-card">
      <h3 class="widget-title"><i class="iconfont icon-top"></i> 最热文章</h3>
      <ul class="latest-list">
        <li v-for="article in hotArticles" :key="article.ltUuid">
          <router-link :to="articleUrl(article)" class="latest-link">
            <img
              v-if="article.indexImg"
              class="latest-thumb"
              :src="article.indexImg"
              :alt="article.title"
            />
            <span class="latest-info">
              <span class="latest-title">{{ article.title }}</span>
              <span class="latest-views">
                <i class="iconfont icon-eye"></i>
                {{ Number(article.views || 0).toLocaleString('zh-CN') }} 阅读
              </span>
            </span>
          </router-link>
        </li>
      </ul>
    </section>

    <!-- 网站资讯 -->
    <section v-if="config.statsEnabled" class="widget-card stats-card">
      <h3 class="widget-title"><i class="iconfont icon-chart"></i> 网站资讯</h3>
      <dl class="stats-list">
        <div><dt>文章数目：</dt><dd>{{ articleCount }}</dd></div>
        <div><dt>运行时间：</dt><dd>{{ runningDays }} 天</dd></div>
        <div><dt>访问人数：</dt><dd>{{ visitors }}</dd></div>
        <div><dt>访问量：</dt><dd>{{ visits }}</dd></div>
        <div><dt>文章阅读量：</dt><dd>{{ totalViews }}</dd></div>
        <div><dt>最后更新时间：</dt><dd>{{ lastUpdate }}</dd></div>
      </dl>
    </section>
  </aside>
</template>

<style scoped>
.home-sidebar {
  padding-top: 3rem;
}

.widget-card {
  background: var(--board-bg-color, #fff);
  border-radius: 8px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  padding: 20px;
  margin-bottom: 1.5rem;
}

.profile-card {
  text-align: center;
}

.profile-avatar {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  object-fit: cover;
  margin: 0 auto 12px;
}

.profile-name {
  font-size: 20px;
  font-weight: 600;
  margin: 0 0 6px;
  color: var(--text-color, #333);
}

.profile-slogan {
  font-size: 13px;
  color: var(--sec-text-color, #888);
  margin: 0 0 18px;
}

.profile-stats {
  display: flex;
  justify-content: space-around;
  margin-bottom: 18px;
}

.profile-stats div {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  color: var(--sec-text-color, #888);
}

.profile-stats strong {
  font-size: 18px;
  color: var(--text-color, #333);
}

.follow-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 100%;
  padding: 9px 12px;
  border-radius: 5px;
  background: #4a90e2;
  color: #fff !important;
  font-size: 14px;
}

.follow-btn:hover {
  background: #357abd;
  color: #fff !important;
}

.profile-socials {
  display: flex;
  justify-content: center;
  gap: 22px;
  margin-top: 16px;
}

.profile-socials a {
  font-size: 20px;
  color: var(--sec-text-color);
}

.profile-socials a:hover {
  color: var(--link-hover-color);
}

.widget-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: 600;
  margin: 0 0 16px;
  color: var(--text-color, #333);
}

.widget-title i {
  font-size: 18px;
}

.notice-text {
  font-size: 14px;
  line-height: 1.7;
  margin: 0;
  color: var(--text-color, #333);
}

/* 公告 Markdown 渲染：压缩 github-markdown 的默认间距以适配侧栏卡片 */
.notice-text.markdown-body {
  background: transparent;
  font-size: 14px;
}

.notice-text.markdown-body > :first-child {
  margin-top: 0;
}

.notice-text.markdown-body > :last-child {
  margin-bottom: 0;
}

.notice-text.markdown-body p,
.notice-text.markdown-body ul,
.notice-text.markdown-body ol {
  margin: 0 0 8px;
}

.notice-text.markdown-body a {
  color: var(--link-color, #409eff);
}

.notice-text.markdown-body code {
  font-size: 12px;
}

.latest-list {
  list-style: none;
  padding: 0;
  margin: 0;
}

.latest-list li + li {
  margin-top: 14px;
}

.latest-link {
  display: flex;
  gap: 10px;
  align-items: center;
}

.latest-thumb {
  width: 56px;
  height: 56px;
  object-fit: cover;
  border-radius: 4px;
  flex: 0 0 auto;
}

.latest-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.latest-title {
  font-size: 13px;
  line-height: 1.4;
  color: var(--text-color, #333);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.latest-link:hover .latest-title {
  color: var(--link-hover-color);
}

.latest-views {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--sec-text-color, #888);
}

.latest-views i {
  font-size: 13px;
}

.stats-list {
  margin: 0;
}

.stats-list div {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  line-height: 2.1;
}

.stats-list dt {
  color: var(--text-color, #333);
}

.stats-list dd {
  margin: 0;
  color: var(--sec-text-color, #888);
}

@media (max-width: 768px) {
  .home-sidebar {
    padding-top: 0;
  }
}
</style>
