<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowUpRight, ChevronDown, Clapperboard, RefreshCw } from 'lucide-vue-next'
import { api, covers, notify, type User } from './api'

const props = defineProps<{ user: User | null }>()
const labels = { pending: '待处理', accepted: '已录用', rejected: '未录用', filled: '岗位已招满' }
type Job = {
  id: number, filmTitle: string, roleName: string, capacity: number, hiredCount: number,
  campus: string, weekday: string, startTime: string, endTime: string,
  equipment: string, description: string, cover: string | null, manageFilmId?: number | null, sampleId?: number
}
type Result = Job & {
  status: keyof typeof labels, filmId: number | null, availability: string, note: string | null
}
const jobs = ref<Job[]>([])
const results = ref<Result[]>([])
const applications = computed(() => new Map(results.value.map(item => [item.id, item])))
const mine = ref(false)
const day = ref('')
const period = ref('')
const selected = ref<number>()
const drafts = ref<Record<number, { availability: string, note: string }>>({})
const loading = ref(false)
const failed = ref(false)
const sending = ref(false)
const periods = [
  { name: '上午', start: '00:00', end: '12:00' },
  { name: '下午', start: '12:00', end: '18:00' },
  { name: '晚上', start: '18:00', end: '24:00' }
]
const visible = computed(() => {
  if (mine.value) return results.value
  const slot = periods.find(item => item.name === period.value)
  return jobs.value.filter(job => (!day.value || job.weekday === day.value)
    && (!slot || (job.startTime < slot.end && job.endTime > slot.start)))
})

const list = computed(() => visible.value.map(job => ({
  job, application: applications.value.get(job.id), draft: drafts.value[job.id]
})))

const active = ref<number>()
const current = computed(()=>list.value.find(row=>row.job.id===active.value) || list.value[0])
const chosen = computed(()=>list.value.find(row=>row.job.id===selected.value))
function pick(id:number) {
  active.value = id
  if (matchMedia('(max-width: 820px)').matches) window.scrollTo({top:0,behavior:'instant'})
}

async function load() {
  const userId = props.user?.id
  loading.value = true
  failed.value = false
  try {
    const [open, personal] = await Promise.all([
      api<Job[]>('/jobs'), userId ? api<Result[]>('/jobs/mine') : []
    ])
    if (props.user?.id !== userId) return
    jobs.value = open
    const target = Number(location.hash.split('/')[2])
    if (!active.value && open.some(job=>job.id===target)) active.value = target
    results.value = personal
  } catch {
    if (props.user?.id === userId) failed.value = true
  } finally {
    if (props.user?.id === userId) loading.value = false
  }
}

watch(() => props.user?.id, () => {
  mine.value = false
  results.value = []
  selected.value = undefined
  drafts.value = {}
  load()
}, { immediate: true })

function switchList(personal: boolean) {
  mine.value = personal
  selected.value = undefined
  if (personal) load()
}

function toggle(id: number) {
  if (!props.user) {
    location.hash = '/login?next=jobs/'+id
    return
  }
  selected.value = id
  drafts.value[id] ??= { availability: '', note: '' }
}

async function apply(id: number) {
  if (sending.value) return
  const userId = props.user?.id
  sending.value = true
  try {
    await api('/jobs/' + id + '/apply', drafts.value[id])
    if (userId !== props.user?.id) return
    notify('已提交，可在「我的申请」查看结果')
    mine.value = true
    active.value = id
    selected.value = undefined
    await load()
  } catch {
    // 保留当前岗位的申请内容，便于重试。
  } finally {
    sending.value = false
  }
}
</script>

<template>
  <section class="calls" :class="{emptyList:!current}">
    <div v-if="current" class="exposure">
      <img v-if="current.job.cover" :key="current.job.cover" :src="covers[current.job.cover]" alt="">
    </div>
    <header class="casting">
      <div class="row"><h1>剧组招募</h1><span class="tech">CREW CALLS　/　{{ String(list.length).padStart(2,'0') }}</span></div>
      <div class="filters">
        <div v-if="user" class="tabs">
          <button :aria-pressed="!mine" :disabled="sending" @click="switchList(false)">在招岗位</button>
          <button :aria-pressed="mine" :disabled="sending || loading" @click="switchList(true)">我的申请</button>
        </div>
        <template v-if="!mine">
          <label><select v-model="day" aria-label="筛选拍摄日">
            <option value="">全部星期</option><option v-for="d in ['周一','周二','周三','周四','周五','周六','周日']" :key="d">{{ d }}</option>
          </select><ChevronDown :size="14"/></label>
          <label><select v-model="period" aria-label="筛选拍摄时段">
            <option value="">全部时段</option><option v-for="slot in periods" :key="slot.name">{{slot.name}}</option>
          </select><ChevronDown :size="14"/></label>
        </template>
        <button aria-label="刷新列表" class="refresh" :disabled="loading || sending" @click="load"><RefreshCw :size="16"/></button>
      </div>
    </header>
    <p v-if="failed" class="empty" role="alert">列表更新失败，请检查网络后刷新。</p>
    <p v-if="!loading && !failed && !list.length" class="empty">
      {{ mine?'还没有提交过申请':day||period?'这个时段暂无岗位':'暂时没有在招岗位' }}　
      <button v-if="mine||day||period" class="btn" @click="day='';period='';switchList(false)">查看全部岗位</button>
    </p>
    <section v-if="current" class="feature" aria-live="polite">
      <div class="role" :key="current.job.id">
        <p class="filmname">{{ current.job.filmTitle }}</p>
        <h2>{{ current.job.roleName }}</h2>
        <p class="copy">{{ current.job.description }}</p>
        <p class="equipment"><span>器材</span>{{ current.job.equipment }}</p>
      </div>
      <aside>
        <div><span>拍摄校区</span><b>{{ current.job.campus }}</b></div>
        <div><span>工作时段</span><b>{{ current.job.weekday }}　{{ current.job.startTime }} – {{ current.job.endTime }}</b></div>
        <div><span>{{ current.application?'申请状态':'剩余名额' }}</span><b>{{ current.application? labels[current.application.status] : (current.job.capacity-current.job.hiredCount)+' 人' }}</b></div>
        <a v-if="current.job.sampleId" class="ticket" :href="'#/watch/'+current.job.sampleId">观看样片<ArrowUpRight :size="21"/></a>
        <a v-else-if="current.job.manageFilmId" class="ticket" :href="'#/film/'+current.job.manageFilmId+'/crew'">管理招募<ArrowUpRight :size="21"/></a>
        <button v-else class="ticket" @click="toggle(current.job.id)">{{current.application?'查看申请':user?'申请岗位':'登录后申请'}}<ArrowUpRight :size="21"/></button>
      </aside>
    </section>
    <div v-if="current" class="reel" :aria-label="mine?'我的申请':'在招岗位'">
      <button v-for="({job,application},i) in list" :key="job.id" :aria-pressed="job.id===current.job.id" @click="pick(job.id)">
        <span class="thumb"><img v-if="job.cover" :src="covers[job.cover]" alt="" loading="lazy"><Clapperboard v-else/></span>
        <span class="summary"><span class="tech">{{String(i+1).padStart(2,'0')}}　/　{{ job.filmTitle }}</span>
          <strong>{{ job.roleName }}</strong>
          <small>{{application ? labels[application.status] : job.campus+'　'+job.weekday+' '+job.startTime+'–'+job.endTime}}</small>
        </span>
        <ArrowUpRight :size="22" class="jump"/>
      </button>
    </div>
    <el-dialog :model-value="!!chosen" :title="chosen?.job.roleName" width="min(520px,94vw)" :close-on-click-modal="false" @close="selected=undefined">
      <div v-if="chosen" class="stack">
        <p>《{{ chosen.job.filmTitle }}》 · {{chosen.job.campus}} · {{chosen.job.weekday}} {{chosen.job.startTime}}–{{chosen.job.endTime}}</p>
        <p>{{ chosen.job.description }}</p>
        <div v-if="chosen.application" class="stack">
          <h3>{{labels[chosen.application.status]}}</h3>
          <p>可参与时段　{{chosen.application.availability}}</p><p v-if="chosen.application.note">{{chosen.application.note}}</p>
          <a v-if="chosen.application.filmId" class="btn primary" :href="'#/film/'+chosen.application.filmId+'/crew'">进入剧组</a>
        </div>
        <form v-else-if="user && chosen.draft" class="stack" @submit.prevent="apply(chosen.job.id)">
          <label class="field">可参与时段<input v-model.trim="chosen.draft.availability" required maxlength="120" placeholder="例如，周六 15:30 至 18:30"></label>
          <label class="field">补充说明（选填）<textarea v-model.trim="chosen.draft.note" rows="3" maxlength="300" placeholder="说说你想参与的工作，无需提交作品"></textarea></label>
          <small class="muted">申请内容仅你和影片发起人可见。</small>
          <button class="btn primary" :disabled="sending || loading">{{sending?'提交中…':'提交申请'}}</button>
        </form>
      </div>
    </el-dialog>
  </section>
</template>

<style scoped>
.calls{display:flex;flex-direction:column;min-height:calc(100svh - var(--bar));gap:clamp(36px,5vh,90px);padding-top:clamp(28px,5vh,74px);padding-bottom:4vh}
.casting,.filters,.tabs,.filters label,.reel button,.feature,aside div,.filmname,.ticket{display:flex;align-items:center}
.casting,.feature,aside div,.ticket{justify-content:space-between}
.casting{gap:20px;flex-wrap:wrap}
.casting h1{font-size:clamp(22px,1.9vw,40px);font-weight:600;letter-spacing:.01em}
.casting .tech{color:#ddd9d2;margin-left:8px}
.filters{gap:20px}
.tabs{border-right:1px solid #fff5;gap:26px;padding-right:24px}
.tabs button,.filters select{font-size:clamp(14px,1vw,20px);color:#eeeae3}
.tabs [aria-pressed=true]{font-weight:700;color:white}
.tabs [aria-pressed=true]:before{content:"";display:inline-block;width:7px;height:7px;background:var(--flare);border-radius:50%;margin:0 9px 2px 0}
.filters select{appearance:none;width:auto;padding:8px 22px 8px 2px;background:none;border:none;cursor:pointer}
.filters option{background:#171715}
.filters label svg{pointer-events:none;margin-left:-16px}
.refresh{padding:10px;display:grid;place-items:center}
.feature{flex:1;align-items:flex-end;gap:50px;padding:3vh 0 5vh}
.role{max-width:56%;text-shadow:0 2px 21px #0005;animation:enter .45s ease-out}
.filmname{gap:16px;font-size:clamp(20px,1.55vw,38px);letter-spacing:.12em}
.filmname:before{content:"";width:44px;height:3px;background:var(--flare)}
.role h2{margin:2vh 0 3vh;font-size:clamp(74px,8vw,200px);font-weight:850;line-height:1.12;letter-spacing:-.065em}
.copy{font-size:clamp(18px,1.38vw,34px);line-height:1.65;max-width:24em;white-space:pre-line}
.equipment{margin-top:1.8vh;color:#dedbd3;font-size:clamp(14px,1.02vw,23px)}
.equipment span{color:#bfbcb6;padding-right:16px}
aside{width:clamp(320px,25vw,590px);background:rgba(19,19,17,.69);backdrop-filter:blur(24px);padding:clamp(22px,2vw,48px);border:1px solid #fff3;border-radius:5px}
aside div{border-bottom:1px solid #fff3;font-size:clamp(14px,1vw,22px);padding:1.6vh 0;gap:20px}
aside div:first-child{padding-top:0}aside span{color:#c6c4bf;white-space:nowrap}aside b{font-weight:550;text-align:right;font-variant-numeric:tabular-nums}
.ticket{margin-top:3vh;width:100%;border-radius:60px;background:var(--cream);color:#191a16;padding:1em 1.5em;font-weight:650;font-size:clamp(15px,1vw,22px)}
.ticket:hover{background:var(--flare);color:white}
.reel{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:2.6vw}
.reel button{position:relative;text-align:left;border-top:1px solid #ffffff52;gap:1.4vw;padding:clamp(18px,2vw,44px) 0;min-width:0}
.reel button:before{content:"";position:absolute;top:-2px;left:0;width:100%;height:3px;transform:scaleX(0);transform-origin:left;background:var(--flare);transition:transform .25s}
.reel button[aria-pressed=true]:before,.reel button:hover:before{transform:scaleX(1)}
.thumb{width:33%;aspect-ratio:1.55;flex:none;overflow:hidden;background:#282826;display:grid;place-items:center}
.thumb img{width:100%;height:100%;object-fit:cover;opacity:.75;transition:.4s}
button:is([aria-pressed=true],:hover) .thumb img{opacity:1;transform:scale(1.06)}
.summary{display:grid;min-width:0;gap:.45vh}
.summary>*{white-space:nowrap;text-overflow:ellipsis;overflow:hidden}
.summary strong{font-size:clamp(19px,1.6vw,36px);font-weight:600}
.summary small,.summary .tech{color:#bdbdb4;font-size:clamp(12px,.83vw,18px)}
.jump{margin-left:auto;flex:none;color:#c6c6bd}
.reel [aria-pressed=true] .jump{color:var(--flare)}
@media(max-width:1100px){.jump{display:none}.thumb{width:26%}.reel{gap:16px}.filters{gap:12px}}
@media(max-width:820px){
 .calls{gap:22px;padding-top:24px}.feature{flex-direction:column;align-items:stretch;gap:22px;padding:3vh 0 0}
 .role{max-width:none}.role h2{font-size:clamp(58px,12vw,92px);margin:12px 0 16px}.copy{font-size:16px}
 .casting .tech{display:none}.casting{gap:10px}.filters{width:100%;gap:13px;flex-wrap:wrap}
 .tabs{padding-right:14px;gap:12px}.tabs button,.filters select{font-size:13px}.tabs [aria-pressed=true]:before{display:none}
 .tabs [aria-pressed=true]{border-bottom:2px solid var(--flare)}.filters select{padding-right:15px}.refresh{padding:3px}
 aside{width:100%;padding:0;background:transparent;border:none;backdrop-filter:none}
 aside div{padding:8px 0}.ticket{margin:16px 0 10px;padding:12px 20px}
 .reel{grid-template-columns:1fr;gap:0}.reel button{padding:13px 0;gap:16px}.jump{display:block}
 .thumb{width:26%}.summary{gap:0}.filmname{font-size:16px}.equipment{font-size:13px}
}
</style>