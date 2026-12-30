<script setup lang="ts">
import { computed, ref, shallowRef } from 'vue'
import { ArrowUpRight } from 'lucide-vue-next'
import Festival from './Festival.vue'
import Jobs from './Jobs.vue'
import studio from '../../docs/screenshots/studio.jpg'
import storyboard from '../../docs/screenshots/storyboard.jpg'
import shoot from '../../docs/screenshots/shoot.jpg'
import review from '../../docs/screenshots/review.jpg'

const repository = 'https://github.com/WildBlue58/ecut-studio'
const hash = ref(location.hash)
const route = computed(() => hash.value.split('?')[0].split('/'))
const page = computed(() => ['watch','author','jobs','studio'].includes(route.value[1]) ? route.value[1] : 'show')
window.addEventListener('hashchange', () => {
  hash.value = location.hash
  window.scrollTo(0, 0)
})

const tour = [
  { image: studio, title: '我的片场', text: '打开《雨停之前》，查看下次集合的时间和地点。' },
  { image: storyboard, title: '剧本与分镜', text: '把连廊的雨戏拆成三个镜头，写下每一镜的景别、动作和声音。' },
  { image: shoot, title: '通告与拍摄', text: '第一镜已选用，第二镜录进了风噪，剧组要回来补录伞扣声。' },
  { image: review, title: '时间码审片', text: '点开第 17 秒的意见，回到伞扣响起的那一刻。' }
]
const step = shallowRef(tour[0])
</script>

<template>
  <div class="site dark" :class="{ cinema: page==='show' || page==='jobs' }">
    <header class="top">
      <div class="bar">
        <a class="brand" href="#/"><img src="/mark.svg" alt="">东理片场<small>ECUT STUDIO</small></a>
        <nav aria-label="主导航">
          <a href="#/" :class="{active: page!=='jobs' && page!=='studio'}">展映</a>
          <a href="#/jobs" :class="{active: page==='jobs'}">招募</a>
          <a href="#/studio" :class="{active: page==='studio'}">片场导览</a>
        </nav>
        <span class="who">演示版</span>
        <a class="btn primary" :href="repository">GitHub <ArrowUpRight :size="16"/></a>
      </div>
    </header>
    <main class="wrap festival">
      <Jobs v-if="page==='jobs'" :user="null" :key="hash"/>
      <section v-else-if="page==='studio'" class="tour">
        <div class="stack">
          <p class="tech">雨停之前　/　工作台截图</p>
          <h1>一场雨戏的幕后</h1>
          <div>
            <button v-for="(item,i) in tour" :key="item.title" :aria-pressed="step===item" @click="step=item">
              <span class="tech">0{{ i+1 }}</span>{{ item.title }}
            </button>
          </div>
          <p aria-live="polite">{{ step.text }}</p>
          <p class="muted">在线版可观看样片、浏览招募。登录、报名、上传和协作请在本地体验。</p>
          <a class="link" :href="repository+'#快速启动'">运行完整版 ↗</a>
        </div>
        <a :href="step.image" :aria-label="'查看'+step.title+'原图'">
          <img :src="step.image" :alt="step.title+'界面截图'">
        </a>
      </section>
      <Festival v-else :page="page" :id="route[2]" :key="hash"/>
    </main>
  </div>
</template>

<style scoped>
.tour{display:grid;grid-template-columns:1fr 2.5fr;gap:5vw;align-items:center;padding:4vh 0}
.tour button{display:flex;align-items:center;gap:20px;border-top:1px solid var(--line);padding:16px 0;width:100%;font-size:18px;color:var(--muted)}
.tour button[aria-pressed=true],.tour button:hover{color:white}
.tour button[aria-pressed=true] span,.link{color:var(--flare)}
.tour img{display:block;width:100%}
@media(max-width:850px){
  .tour{grid-template-columns:1fr;padding:0}
  .tour button{width:50%;display:inline-flex;gap:8px;font-size:15px}
}
@media(max-width:360px){.bar .who{display:none}.bar>.btn{margin-left:auto}}
</style>
