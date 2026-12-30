<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowLeft, ArrowUpRight, Play, Clapperboard } from 'lucide-vue-next'
import { api, covers } from './api'

type Work = {id:number;title:string;introduction:string;cover:string;published:string;durationMs:number;directors:string|null;name?:string;duties?:string}
type Details = Work & {aiNote:string;frameText:string;atSecond:number;captions:number;credits:{userId:number;name:string;duties:string}[];sample?:{video:string;caption:string}}
type Portfolio = {films:Work[];jobs:{id:number;title:string;role:string}[]}
const props = defineProps<{page:string;id?:string}>()
const films = ref<Work[]>([])
const active = ref(0)
const picked = computed(()=>films.value[active.value])
const detail = ref<Details>()
const portfolio = ref<Portfolio>()
const video = ref<HTMLVideoElement>()
const preview = import.meta.env.MODE === 'pages'
const playRequested = location.hash.endsWith('?play')
const ready = ref(false)
function duration(ms:number) {
  const n = Math.round(ms/1000)
  return [Math.floor(n/60),n%60].map(v=>String(v).padStart(2,'0')).join(':')
}
const index = (i:number) => String(i+1).padStart(2,'0')
const failed = ref(false)
const unavailable = ref(false)
onMounted(async () => {
  try {
    if (props.page==='watch') detail.value=await api<Details>('/shows/'+Number(props.id))
    else if (props.page==='author') portfolio.value=await api<Portfolio>('/authors/'+Number(props.id))
    else films.value=await api<Work[]>('/shows')
  } catch { failed.value=true }
  finally { ready.value=true }
})
function seek() {
  if (!video.value || !detail.value) return
  video.value.currentTime=detail.value.atSecond
  video.value.play().catch(()=>unavailable.value=true)
  video.value.scrollIntoView({block:'center'})
}
</script>

<template>
  <p class="empty" v-if="!ready">正在读取片单…</p>
  <p class="empty" v-else-if="failed">暂时无法观看，影片可能已撤下。　<a href="#/" class="btn">返回片单</a></p>
  <article v-else-if="detail" class="watch">
    <a href="#/" class="back"><ArrowLeft :size="16"/>展映片单</a>
    <video ref="video" :autoplay="playRequested" controls playsinline preload="metadata" :poster="covers[detail.cover]" :src="preview ? detail.sample?.video : '/api/shows/'+detail.id+'/video'" @error="unavailable=true">
      <track v-if="detail.captions" default kind="subtitles" label="中文" srclang="zh" :src="preview ? detail.sample?.caption : '/api/shows/'+detail.id+'/caption'">
    </video>
    <p v-if="unavailable" role="alert">视频暂时无法播放，请检查网络或返回片单。</p>
    <div class="about">
      <section class="stack">
        <span class="eyebrow">{{ duration(detail.durationMs) }}　/　展映于 {{ detail.published }}</span>
        <h1>{{ detail.title }}</h1><p>{{ detail.introduction }}</p>
        <small v-if="detail.aiNote" class="muted">AI 参与　{{ detail.aiNote }}</small>
        <button v-if="detail.frameText" class="frame stack" @click="seek">
          <span class="row"><Clapperboard :size="17"/>分镜对照　/　跳至 {{ detail.atSecond }} 秒</span>
          {{ detail.frameText }}
        </button>
      </section>
      <section v-if="detail.credits.length">
        <h2>主创</h2>
        <a v-for="person in detail.credits" :key="person.userId" :href="'#/author/'+person.userId" class="credit">
          <b>{{ person.name }}</b><span>{{ person.duties }}</span><ArrowUpRight :size="17"/>
        </a>
      </section>
    </div>
  </article>
  <article v-else-if="portfolio" class="author">
    <a href="#/" class="back"><ArrowLeft :size="16"/>展映片单</a>
    <template v-if="portfolio.films.length">
      <p class="eyebrow">创作者作品集　/　{{ portfolio.films.length }} 部</p>
      <h1>{{ portfolio.films[0].name }}</h1>
      <div class="works">
        <a v-for="film in portfolio.films" :key="film.id" :href="'#/watch/'+film.id">
          <img :src="covers[film.cover]" loading="lazy" alt="">
          <h2>{{ film.title }}</h2><p class="muted">{{ film.name }}　/　{{ film.duties }}</p>
        </a>
      </div>
      <h2 v-if="portfolio.jobs.length">参与的影片正在招募</h2>
      <a v-for="job in portfolio.jobs" :key="job.id" class="credit" :href="'#/jobs/'+job.id">
        《{{ job.title }}》　{{ job.role }} <ArrowUpRight :size="18"/>
      </a>
    </template>
    <p v-else class="empty">暂无公开作品</p>
  </article>
  <template v-else>
    <div class="cinelist" v-if="picked">
      <div class="exposure"><img :key="picked.cover" :src="covers[picked.cover]" alt="" fetchpriority="high"></div>
      <div class="mast">
        <h1>校园展映</h1><span class="tech">SHORT FILMS　 /　{{ index(films.length-1) }}</span>
        <span class="tech season">东华理工大学　·　校园电影工作室</span>
      </div>
      <div class="program">
        <section class="lineup" aria-label="展映片单">
          <a v-for="(film,i) in films" :key="film.id" :href="'#/watch/'+film.id" @mouseenter="active=i" @focus="active=i" :class="{chosen:i===active}">
            <img class="mobile" :src="covers[film.cover]" alt="" loading="lazy">
            <span class="number tech">{{ index(i) }}</span><h2>{{ film.title }}</h2><ArrowUpRight class="arrow"/>
            <p class="mobile">{{ film.directors || '校园短片' }}　/　{{ duration(film.durationMs) }}</p>
          </a>
        </section>
        <a class="preview" :href="'#/watch/'+picked.id+'?play'" :aria-label="'观看'+picked.title">
          <span class="big-play"><Play fill="currentColor"/></span>
          <span class="tech">播放短片　/　{{ duration(picked.durationMs) }}</span>
        </a>
      </div>
      <footer>
        <div class="facts" :key="picked.id">
          <div v-if="picked.directors"><span>导演</span>{{picked.directors}}</div>
          <div><span>展映日期</span>{{picked.published}}</div>
        </div>
        <p :key="'text'+picked.id">{{ picked.introduction }}</p>
        <a href="#/jobs">{{ preview ? '浏览剧组招募' : '加入下一部影片' }} <ArrowUpRight :size="18"/></a>
      </footer>
    </div>
    <p class="empty" v-else>片单还在筹备。<a class="btn" href="#/new">发起第一部影片</a></p>
  </template>
</template>
<style scoped>
.cinelist{min-height:calc(100svh - var(--bar));display:flex;flex-direction:column;padding:5vh 0;gap:5vh}
.mast,.program,footer,.credit,.about,.facts,.preview,.big-play{display:flex;align-items:center}
.mast{gap:22px}.mast h1{font-size:clamp(24px,1.9vw,44px);letter-spacing:.01em}
.mast .tech{color:#e1dfdb}.season{margin-left:auto}
.cinelist .exposure:after{background:linear-gradient(90deg,#060909cc,#0b0d0e69 42%,#0c101111 72%,#0b0c0e55),linear-gradient(0deg,#08090ae8,transparent 54%,#0c0d0eb0)}
.program{flex:1;justify-content:space-between;gap:6vw}
.lineup{max-height:62vh;width:72%;overflow-y:auto;scrollbar-width:none}
.lineup a{display:flex;gap:2.1vw;align-items:center;padding:.7em 0;color:#f9f6ee90;transition:color .22s}
.lineup a:focus-visible{outline-offset:-3px}
.lineup h2{font-size:clamp(50px,min(7.1vw,14vh),180px);font-weight:800;line-height:1.12;letter-spacing:-.065em;transition:transform .28s}
.lineup .number{align-self:flex-start;margin-top:1.3vw;font-weight:700}
.lineup .chosen{color:var(--cream)}.chosen h2{transform:translateX(.4vw)}
.arrow{width:clamp(32px,4vw,104px);height:auto;opacity:0;transform:translate(-10px,10px);transition:.3s;flex:none}
.chosen .arrow{opacity:1;transform:none}.chosen .number,.chosen .arrow,footer a:hover,.credit:hover,.back:hover,.frame span{color:var(--flare)}
.preview{flex-direction:column;gap:20px;margin-right:7%;white-space:nowrap}
.big-play{width:clamp(88px,7vw,164px);aspect-ratio:1;justify-content:center;border:1px solid #ffffffae;border-radius:50%;backdrop-filter:blur(6px);transition:.3s}
.big-play svg{width:27%;height:27%;margin-left:4%}.preview:hover .big-play{color:#191919;background:var(--cream);transform:scale(1.06)}
footer{border-top:1px solid #ffffff52;padding-top:3vh;gap:6%;justify-content:space-between;font-size:clamp(15px,1.12vw,24px)}
footer p{max-width:26em;line-height:1.8;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;animation:enter .35s}
.facts{gap:4vw;animation:enter .35s}.facts span{display:block;font-size:.82em;color:#c1c1bd;margin-bottom:7px}
.facts div{min-width:5em;max-width:16em}
.back,footer a{display:inline-flex;align-items:center;gap:10px;white-space:nowrap}
.back{margin-bottom:24px;color:var(--muted)}
.watch,.author{max-width:min(100%,1620px);margin:auto;padding-bottom:6vh}
video{width:100%;background:#070906;aspect-ratio:16/9;max-height:64vh;object-fit:contain}
.about{align-items:flex-start;margin-top:38px;gap:8%}
.about section:first-child{flex:1}.about section+section{width:36%}
.about p{white-space:pre-wrap;line-height:1.9;font-size:clamp(18px,1.5vw,30px)}
.about h1,.author h1{font-size:clamp(38px,5vw,110px);line-height:1.08}
.credit,.frame{padding:20px 0;border-top:1px solid var(--line);gap:12px;font-size:clamp(16px,1.15vw,24px)}
.credit span{margin-left:auto;color:var(--muted)}
.frame{text-align:left;margin-top:16px}.frame span{font-size:15px}
.works{display:grid;grid-template-columns:repeat(3,1fr);gap:26px;margin:34px 0 60px}
.works img{width:100%;aspect-ratio:1.6;object-fit:cover}.works a:hover{color:var(--flare)}
.watch h2,.author h2{margin:12px 0;font-size:clamp(22px,1.8vw,38px)}
.mobile{display:none}
@media(max-width:900px){
 .exposure,.season,.preview,.facts,footer p{display:none}
 .program,.about{display:block}.about section+section{width:100%;margin-top:36px}
 .cinelist{padding:24px 0;gap:28px}
 .lineup,.works{width:100%;max-height:none;display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:28px}
 .lineup a{display:grid;grid-template-columns:auto 1fr auto;gap:12px;color:var(--cream);padding:0;align-content:start}
 .lineup h2{font-size:30px}.lineup .arrow{width:25px;opacity:1;transform:none;color:var(--flare)}
 .mobile{display:block;grid-column:1/-1;width:100%;color:var(--muted);font-size:14px}
 img.mobile{aspect-ratio:1.8;object-fit:cover}.lineup .number{color:var(--flare);align-self:center}
 footer{margin-bottom:20px}
}
@media(max-width:600px){.lineup,.works{grid-template-columns:1fr;gap:38px}}
</style>