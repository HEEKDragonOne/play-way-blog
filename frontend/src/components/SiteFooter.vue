<template>
  <footer>
    <div class="footer-inner">
      <div class="footer-brand">{{ site.title }} ❤️ {{ site.author }}</div>
      <div class="footer-description">{{ site.description }}</div>
      <div class="footer-copyright">
        © {{ currentYear }} {{ site.title }} · Powered by {{ site.author }}
        <a
          class="footer-github"
          href="https://github.com/HEEKDragonOne/play-way-blog"
          target="_blank"
          rel="noopener noreferrer"
          title="开源仓库"
          aria-label="开源仓库"
        >
          <i class="iconfont-social icon-github-fill"></i>
        </a>
      </div>
      <div v-if="site.icp || site.police" class="footer-beian">
        <a v-if="site.icp" href="https://beian.miit.gov.cn/" target="_blank" rel="nofollow noopener">{{ site.icp }}</a>
        <span v-if="site.police">{{ site.police }}</span>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { computed } from 'vue'
import { site } from '@/config/site'

const currentYear = computed(() => new Date().getFullYear())
</script>

<style scoped>
.footer-beian {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 0.4rem;
}
.footer-beian a,
.footer-beian span {
  color: inherit;
  text-decoration: none;
}
.footer-beian a:hover {
  text-decoration: underline;
}
.footer-github {
  display: inline-flex;
  align-items: center;
  margin-left: 0.4rem;
  color: inherit;
  text-decoration: none;
  vertical-align: middle;
}
.footer-github:hover {
  color: var(--brand, #409eff);
}
.footer-github i {
  font-size: 1rem;
}
</style>
