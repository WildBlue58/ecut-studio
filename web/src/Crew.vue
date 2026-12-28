<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Plus, RefreshCw, Users, X } from 'lucide-vue-next'
import { api, covers, confirmAction, notify, type Film, type User } from './api'

const props = defineProps<{ film: Film, user: User }>()
const owner = computed(() => props.user.id === props.film.ownerId)
const weekdays = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
function blankJob() {
  return { roleName: '', capacity: 1, campus: '', weekday: '周六', startTime: '16:00',
    endTime: '18:00', equipment: '', description: '', cover: '' }
}
type Job = Omit<ReturnType<typeof blankJob>, 'cover'> & {
  id: number, filmTitle: string, hiredCount: number, cover: string | null
}
type Application = {
  id: number, jobId: number, name: string, username: string, availability: string, note: string | null
}
type Crew = {
  jobs: Job[], pending: Application[], members: { id: number, name: string, roles: string | null }[]
}

const crew = ref<Crew>()
const draft = ref(blankJob())
const preview = ref('')
const editing = ref(false)
const busy = ref(false)
const failed = ref(false)

const loading = ref(false)
let request = 0
async function load() {
  const current = ++request
  loading.value = true
  failed.value = false
  try {
    const data = await api<Crew>('/films/' + props.film.id + '/crew')
    if (current === request) crew.value = data
  } catch {
    if (current === request) failed.value = true
  } finally {
    if (current === request) loading.value = false
  }
}

watch([() => props.film.id, () => props.user.id], () => {
  crew.value = undefined
  draft.value = blankJob()
  editing.value = false
  preview.value = ''
  load()
}, { immediate: true })

async function save(path: string, body: unknown, message: string, publishing = false) {
  if (busy.value) return
  const id = props.film.id
  busy.value = true
  try {
    await api(path, body)
    if (id !== props.film.id) return
    notify(message)
    if (publishing) {
      editing.value = false
      preview.value = ''
      draft.value = blankJob()
    }
    await load()
  } catch {
    // 请求错误由 api 提示，保留填写内容。
  } finally {
    busy.value = false
  }
}

async function decide(app: Application, status: 'accepted' | 'rejected') {
  const action = status === 'accepted' ? '录用' : '婉拒'
  const impact = status === 'accepted' ? '录用后可查看本片的剧本、通告和剪辑。' : '对方将在「我的申请」看到未录用结果。'
  if (await confirmAction(action + app.name + '的申请？', impact, action)) {
    save('/jobs/' + app.jobId + '/applications/' + app.id, { status }, '已' + action + app.name)
  }
}
</script>

<template>
  <div class="crew-layout">
    <section class="stack">
      <header class="row spread">
        <div class="row">
          <h2 class="section-title">岗位招募</h2>
          <button class="btn" aria-label="刷新剧组和申请" title="刷新剧组和申请" :disabled="busy || loading" @click="load">
            <RefreshCw :size="16" />
          </button>
        </div>
        <button v-if="owner" class="btn" :class="{ primary: !editing }" :disabled="busy"
          :aria-expanded="editing" @click="editing = !editing">
          <X v-if="editing" :size="16" /><Plus v-else :size="16" />
          {{ editing ? '收起' : '发布岗位' }}
        </button>
      </header>

      <section v-if="owner && editing" class="panel block stack">
        <form v-if="!preview" class="stack" @submit.prevent="preview = film.title">
          <div class="pair">
            <label class="field">岗位名称
              <input v-model.trim="draft.roleName" maxlength="32" required placeholder="收音">
            </label>
            <label class="field">招募人数
              <input v-model.number="draft.capacity" type="number" min="1" max="99" required>
            </label>
          </div>
          <div class="pair">
            <label class="field">校区
              <input v-model.trim="draft.campus" required maxlength="40" placeholder="广兰校区">
            </label>
            <label class="field">拍摄日
              <select v-model="draft.weekday"><option v-for="day in weekdays" :key="day">{{ day }}</option></select>
            </label>
            <label class="field">开始时间<input v-model="draft.startTime" type="time" required></label>
            <label class="field">结束时间<input v-model="draft.endTime" type="time" required></label>
          </div>
          <small v-if="draft.endTime <= draft.startTime" role="alert">结束时间须晚于同一天的开始时间</small>
          <label class="field">器材要求
            <input v-model.trim="draft.equipment" maxlength="160" required placeholder="组内有录音笔，无需自带设备">
          </label>
          <label class="field">公开说明与工作量
            <textarea v-model.trim="draft.description" rows="3" maxlength="600" required
              placeholder="录制合伞声和两句对白，预计拍摄 3 个镜头。请勿填写集合点和私人联系方式。"></textarea>
          </label>
          <div class="field" role="group" aria-label="镜头示意">
            <span>镜头示意（可选一张）</span>
            <div class="choices">
              <button type="button" :aria-pressed="!draft.cover" @click="draft.cover = ''">无图</button>
              <button v-for="(url, key) in covers" :key="key" type="button" :aria-pressed="draft.cover === key"
                @click="draft.cover = String(key)">
                <img :src="url" :alt="'选择剧照 ' + key" loading="lazy">
              </button>
            </div>
          </div>
          <div><button class="btn primary" :disabled="!draft.startTime || draft.endTime <= draft.startTime">预览公开内容</button></div>
        </form>

        <template v-else>
          <strong class="eyebrow">公开预览</strong>
          <div>
            <h3>{{ draft.roleName }} · {{ draft.capacity }} 人</h3>
            <p>《{{ preview }}》</p>
            <p>{{ draft.campus }}　{{ draft.weekday }} {{ draft.startTime }}–{{ draft.endTime }}</p>
          </div>
          <img v-if="draft.cover" class="still" :src="covers[draft.cover]" alt="镜头示意">
          <p class="copy">{{ draft.description }}</p>
          <p>器材要求　{{ draft.equipment }}</p>
          <small class="muted">以上内容将向所有人公开，发布后不会随影片修改。请核对是否包含私人信息。</small>
          <div class="row">
            <button class="btn primary" :disabled="busy"
              @click="save('/films/' + film.id + '/jobs', { ...draft, filmTitle: preview }, '岗位已发布', true)">确认发布</button>
            <button class="btn" :disabled="busy" @click="preview = ''">继续修改</button>
          </div>
        </template>
      </section>

      <div v-if="failed" class="row" role="alert">剧组信息未能更新<button class="btn" @click="load">重试</button></div>
      <p v-else-if="!crew" class="muted" role="status">正在读取剧组名单…</p>
      <template v-if="crew">
        <p v-if="!crew.jobs.length && !editing" class="panel empty">
          {{ owner ? '还没有公开岗位。需要搭档时，发布岗位让同学报名。' : '发起人还没有发布岗位。' }}
        </p>
        <article v-for="job in crew.jobs" :key="job.id" class="panel block stack">
          <div class="row spread">
            <h3>{{ job.roleName }}</h3>
            <strong class="count">{{ job.hiredCount === job.capacity ? '已招满' : '已录用' }} {{ job.hiredCount }}/{{ job.capacity }}</strong>
          </div>
          <p>{{ job.campus }}　{{ job.weekday }} {{ job.startTime }}–{{ job.endTime }}</p>
          <details>
            <summary>查看公开内容</summary>
            <p>《{{ job.filmTitle }}》</p>
            <img v-if="job.cover && covers[job.cover]" class="still" :src="covers[job.cover]" alt="镜头示意" loading="lazy">
            <p class="copy">{{ job.description }}</p>
            <p>器材要求　{{ job.equipment }}</p>
          </details>
          <template v-if="owner">
            <section v-for="app in crew.pending.filter(a => a.jobId === job.id)" :key="app.id" class="app stack">
              <div><strong>{{ app.name }}</strong> <span class="muted">@{{ app.username }} · 待处理</span></div>
              <p>可参与时段　{{ app.availability }}</p>
              <p v-if="app.note" class="copy muted">{{ app.note }}</p>
              <div class="row">
                <button class="btn primary" :disabled="busy" @click="decide(app, 'accepted')">录用</button>
                <button class="btn" :disabled="busy" @click="decide(app, 'rejected')">婉拒</button>
              </div>
            </section>
          </template>
        </article>
      </template>
    </section>

    <aside v-if="crew" class="panel block">
      <h2 class="row section-title"><Users :size="19" />剧组名单 <span class="muted">{{ crew.members.length }} 人</span></h2>
      <div v-for="member in crew.members" :key="member.id" class="member row spread">
        <strong>{{ member.name }}{{ member.id === user.id ? '（我）' : '' }}</strong>
        <span class="muted">{{ [member.id === film.ownerId && '发起人', member.roles].filter(Boolean).join('、') || '组员' }}</span>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.crew-layout { display: grid; grid-template-columns: minmax(0, 2fr) minmax(260px, 1fr); gap: 24px; align-items: start; overflow-wrap: anywhere; }
.crew-layout :is(h2, h3, p) { margin: 0; }
.crew-layout :is(section, article, label, input, select) { min-width: 0; }
.spread { justify-content: space-between; }
.block { padding: clamp(16px, 2vw, 26px); line-height: 1.6; }
.pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.choices { display: grid; grid-template-columns: repeat(auto-fill, minmax(78px, 1fr)); gap: 8px; padding: 4px; }
.choices button { padding: 0; overflow: hidden; aspect-ratio: 16/10; background: var(--bg); color: var(--ink); border: 1px solid var(--line); border-radius: 6px; cursor: pointer; }
.choices button[aria-pressed=true] { outline: 2px solid var(--accent); outline-offset: 2px; }
.choices img { display: block; width: 100%; height: 100%; object-fit: cover; }
.still { display: block; width: min(100%, 480px); border-radius: 8px; }
.copy { white-space: pre-wrap; }
.count, summary { color: var(--accent); font-size: .9rem; }
summary { cursor: pointer; }
.crew-layout details > :not(summary) { margin-top: 12px; }
.member, .app { border-top: 1px solid var(--line); padding-top: 14px; }
.member { margin-top: 14px; }
.member span, aside h2 span { font-size: .9rem; font-weight: 400; }
@media (max-width: 760px) {
  .crew-layout { grid-template-columns: minmax(0, 1fr); gap: 16px; }
  .crew-layout input { max-width: 100%; }
}
</style>
