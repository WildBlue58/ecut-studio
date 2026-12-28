<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ArrowUpRight, BadgeCheck } from 'lucide-vue-next'
import { api, covers, confirmAction, notify, type Film, type User } from './api'

const props = defineProps<{film:Film;user:User}>()
const path = '/films/'+props.film.id
type Credit = {userId:number;name:string;duties:string;revision:number;confirmed:number}
type Screen = {live:number|null;team:Credit[];approved:{id:number;versionNo:number;captions:number}[]}
const screen = ref<Screen>()
const own = computed(() => screen.value?.team.find(c=>c.userId===props.user.id))
const team = computed(() => screen.value?.team.filter(c=>c.confirmed) || [])
const signature = ref({name:props.user.name,duties:''})
const draft = ref({cutId:0, introduction:'',aiNote:'',frameText:'',atSecond:0})
const selected = ref<number[]>([])
const preview = ref(false)
const busy = ref(false)
const sample = ref<HTMLVideoElement>()
const cut = computed(()=>screen.value?.approved.find(c=>c.id===draft.value.cutId))

async function load() {
  const first = !screen.value
  const newlySigned = !own.value?.confirmed
  screen.value = await api<Screen>(path+'/screen')
  if (own.value) signature.value = {name:own.value.name,duties:own.value.duties}
  selected.value = team.value.map(c=>c.userId).filter(id=>first || selected.value.includes(id) || (newlySigned && id===props.user.id))
  if (!draft.value.cutId) draft.value.cutId = screen.value.approved[0]?.id || 0
}
onMounted(load)

async function sign(confirmed:boolean) {
  if (own.value?.confirmed && !await confirmAction(confirmed ? '更新片尾署名？' : '撤回片尾署名？',
    '原署名会立即从展映和作品集移除。如需再次展示，发起人需要重新发布。', confirmed ? '更新署名' : '撤回署名')) return
  const data = confirmed ? signature.value : own.value
  await api(path+'/credit',{name:data?.name,duties:data?.duties,confirmed})
  notify(confirmed ? '已确认本片公开署名' : '已撤回署名')
  await load()
}

async function publish() {
  if (busy.value) return
  const signatures = team.value.filter(c=>selected.value.includes(c.userId)).map(({userId,revision})=>({userId,revision}))
  busy.value = true
  try {
    await api(path+'/publish',{...draft.value,signatures})
    preview.value = false
    notify('已发布到展映片单')
    await load()
  } finally { busy.value = false }
}

async function withdraw() {
  if (!await confirmAction('撤下《' + props.film.title + '》？',
    '影片将从展映片单和主创作品集移除，旧播放链接也会失效。剧组仍可在片场查看剪辑。', '确认撤下')) return
  await api(path+'/withdraw',{})
  notify('已撤下影片')
  await load()
}

function check() {
  if (!draft.value.frameText) draft.value.atSecond = 0
  const time = draft.value.atSecond
  if (draft.value.frameText && (time<0 || time>=(sample.value?.duration||0))) {
    notify('请在视频可播放后选择片长内的时间点')
    return
  }
  preview.value=true
}
</script>

<template>
  <section v-if="screen" class="publish">
    <div class="stack">
      <div class="panel row">
        <h2>{{ screen.live?'已展映':'尚未展映' }}</h2>
        <template v-if="screen.live">
          <a :href="'#/watch/'+screen.live" class="btn">查看公开页<ArrowUpRight :size="16"/></a>
          <button v-if="film.ownerId===user.id" class="btn danger" @click="withdraw">撤下影片</button>
        </template>
      </div>
      <form class="panel stack" @submit.prevent="sign(true)">
        <h2>我的片尾署名</h2>
        <p v-if="own?.confirmed" class="row signed"><BadgeCheck :size="18"/>已同意公开 {{ own.name }} · {{ own.duties }}</p>
        <label class="field">公开姓名<input v-model.trim="signature.name" required maxlength="32"></label>
        <label class="field">全部职责<input v-model.trim="signature.duties" required maxlength="120" placeholder="导演、摄影"></label>
        <p class="muted">署名会链接到你在片场的其他公开作品。录用名单不会自动公开。</p>
        <div class="row">
          <button class="btn primary" :disabled="!!own?.confirmed && signature.name===own.name && signature.duties===own.duties">确认公开署名</button>
          <button v-if="own?.confirmed" type="button" class="btn" @click="sign(false)">撤回署名</button>
        </div>
      </form>
    </div>
    <div v-if="film.ownerId!==user.id" class="panel stack">
      <h2>已确认的署名</h2><p v-for="c in team" :key="c.userId">{{ c.name }} · {{ c.duties }}</p>
      <p class="muted">由影片发起人选定版本与公开内容。</p>
    </div>
    <div v-else-if="!cut" class="panel stack">
      <h2>等待审片通过</h2><p>先在审片页确认一个剪辑版本，再预览展映内容。</p>
      <a class="btn" :href="'#/film/'+film.id+'/review'">前往审片</a>
    </div>
    <form v-else class="panel stack" @submit.prevent="check">
      <h2>{{ screen.live?'重新发布':'准备展映' }}</h2>
      <label class="field">已通过的版本<select v-model="draft.cutId">
        <option v-for="c in screen.approved" :key="c.id" :value="c.id">第 {{ c.versionNo }} 版</option>
      </select></label>
      <video controls playsinline preload="metadata" :key="cut.id" ref="sample" :poster="covers[film.cover]" :src="'/api'+path+'/cuts/'+cut.id+'/video'">
        <track v-if="cut.captions" default kind="subtitles" label="中文" srclang="zh" :src="'/api'+path+'/cuts/'+cut.id+'/caption'">
      </video>
      <label class="field">公开简介<textarea v-model.trim="draft.introduction" rows="3" required maxlength="600" placeholder="只写希望观众读到的内容"/></label>
      <label class="field">AI 参与说明（选填）<input v-model.trim="draft.aiNote" maxlength="200" placeholder="例如，使用 AI 辅助拆分镜头"></label>
      <label class="field">分镜对照（选填）<textarea v-model.trim="draft.frameText" maxlength="600" placeholder="摘录允许公开的一镜，与成片对应"/></label>
      <label v-if="draft.frameText" class="field">对应成片位置（秒）<input type="number" required v-model.number="draft.atSecond" min="0"></label>
      <b>选入片尾的署名</b>
      <p class="muted" v-if="!team.length">尚无人确认。可先发布不带署名的版本。</p>
      <label class="row" v-for="c in team" :key="c.userId"><input type="checkbox" v-model="selected" :value="c.userId">{{ c.name }} · {{ c.duties }}</label>
      <button class="btn primary">预览公开内容</button>
    </form>
    <el-dialog v-model="preview" title="发布前预览" width="min(560px, 94vw)">
      <div class="stack">
        <h2>{{ film.title }} · 第 {{ cut?.versionNo }} 版</h2>
        <p>{{ draft.introduction }}</p><p v-if="draft.aiNote">{{ draft.aiNote }}</p>
        <p v-if="draft.frameText">{{ draft.atSecond }} 秒 · {{ draft.frameText }}</p>
        <p v-for="c in team.filter(c=>selected.includes(c.userId))" :key="c.userId">{{ c.name }} · {{ c.duties }}</p>
        <p v-if="screen.live" class="muted">发布后原展映链接失效，新内容将替代旧版。</p>
        <button class="btn primary" :disabled="busy" @click="publish">确认发布</button>
      </div>
    </el-dialog>
  </section>
</template>

<style scoped>
.publish{display:grid;grid-template-columns:minmax(300px,2fr) minmax(0,3fr);gap:22px;align-items:start}
.panel{padding:clamp(16px,2vw,30px)}h2{margin-right:auto}
video{width:100%;max-height:360px;background:#101310;border-radius:8px}
.signed{color:var(--accent)}
@media(max-width:800px){.publish{grid-template-columns:minmax(0,1fr)}}
</style>
