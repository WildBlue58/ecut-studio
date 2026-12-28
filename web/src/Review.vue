<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Check, CircleCheck, Clock3, Film as FilmIcon, RefreshCw, RotateCcw, Upload } from 'lucide-vue-next'
import { ElSegmented } from 'element-plus'
import { api, covers, confirmAction, notify, type Film, type User } from './api'

type Cut = {
  id: number
  versionNo: number
  uploader: string
  createdAt: string
  hasCaption: number
  approved: number
}
type Note = { id: number, cutId: number, timeMs: number, author: string, content: string, resolved: number }
type Review = { cuts: Cut[], notes: Note[] }
type Draft = { timeMs: number, content: string }

const props = defineProps<{ film: Film, user: User }>()
const base = computed(() => `/films/${props.film.id}/cuts`)
const review = ref<Review>()
const selected = ref<number>()
const cut = computed(() => review.value?.cuts.find(item => item.id === selected.value))
const notes = computed(() => review.value?.notes.filter(item => item.cutId === selected.value) ?? [])
const filter = ref('全部')
const visibleNotes = computed(() => notes.value.filter(n => filter.value === '全部'
  || (filter.value === '待解决' ? !n.resolved : n.resolved)))
const openCount = computed(() => notes.value.filter(item => !item.resolved).length)
const busy = ref(false)
const showUpload = ref(false)
const uploadForm = ref<HTMLFormElement>()
const uploadError = ref('')
const player = ref<HTMLVideoElement>()
const now = ref(0)
const duration = ref(0)
const failed = ref(false)
const captionFailed = ref(false)
const drafts = ref<Record<number, Draft>>({})
const draft = computed(() => selected.value ? drafts.value[selected.value] : undefined)

watch(base, () => {
  review.value = undefined
  selected.value = undefined
  drafts.value = {}
  showUpload.value = false
  uploadError.value = ''
  void request()
}, { immediate: true })

watch(selected, () => {
  filter.value = '全部'
  now.value = duration.value = 0
  failed.value = captionFailed.value = false
})

async function request(path = '', body?: unknown) {
  const url = base.value
  busy.value = true
  try {
    const data = await api<Review>(url + path, body)
    if (url !== base.value) return false
    review.value = data
    if (!selected.value || body instanceof FormData) selected.value = data.cuts[0]?.id
    return true
  } catch {
    return false // api 已提示错误，保留表单供重试
  } finally {
    if (url === base.value) busy.value = false
  }
}

async function upload() {
  if (!uploadForm.value || busy.value) return
  const body = new FormData(uploadForm.value)
  const video = body.get('video') as File
  const caption = body.get('caption') as File
  if (!video.size || video.size > 100 * 1024 ** 2 || !/\.mp4$/i.test(video.name)) {
    uploadError.value = '请选择 100 MB 以内的 MP4 视频'
    return
  }
  if (!caption.name) body.delete('caption')
  else if (!caption.size || caption.size > 1024 ** 2 || !/\.vtt$/i.test(caption.name)) {
    uploadError.value = '请选择 1 MB 以内的 WebVTT 字幕'
    return
  }
  uploadError.value = ''
  if (await request('', body)) {
    showUpload.value = false
    uploadForm.value?.reset()
    notify('剪辑已上传，请审看新版本')
  }
}

function clock(ms: number) {
  const seconds = Math.floor(ms / 1000)
  return [Math.floor(seconds / 60), seconds % 60].map(n => String(n).padStart(2, '0')).join(':')
}

function updateTime() {
  const video = player.value
  if (!video) return
  now.value = Math.max(0, Math.min(Math.floor(video.currentTime * 1000), Math.ceil(video.duration * 1000) - 1) || 0)
  duration.value = Number.isFinite(video.duration) ? video.duration * 1000 : 0
}

function seek(note: Note) {
  const video = player.value
  if (!video || note.cutId !== selected.value) return
  video.pause()
  video.currentTime = note.timeMs / 1000
  video.scrollIntoView({ block: 'nearest' })
}

function pin() {
  if (!cut.value) return
  player.value?.pause()
  updateTime()
  drafts.value[cut.value.id] = { timeMs: now.value, content: draft.value?.content ?? '' }
}

function editNote(event: Event) {
  if (!draft.value?.content) pin()
  if (draft.value) draft.value.content = (event.target as HTMLTextAreaElement).value
}

async function comment() {
  const id = selected.value
  if (busy.value || !id || !draft.value?.content.trim()) return
  if (await request(`/${id}/notes`, draft.value)) {
    delete drafts.value[id]
    notify('已添加审片意见')
  }
}

async function resolve(note: Note) {
  if (await request(`/${note.cutId}/notes/${note.id}`, { resolved: !note.resolved })) {
    notify(note.resolved ? '已重新打开意见' : '已标记为解决')
  }
}

async function approve() {
  const current = cut.value
  if (!current || busy.value) return
  const hint = openCount.value ? `还有 ${openCount.value} 条意见待解决。` : ''
  if (!await confirmAction(`通过第 ${current.versionNo} 版审片？`, hint + '通过后可选用这一版展映。影片仍需单独发布。', '通过审片')) return
  if (await request(`/${current.id}/approve`, {})) notify(`第 ${current.versionNo} 版已通过审片`)
}
</script>

<template>
  <div v-if="!review" class="panel empty" role="status">
    <span v-if="busy">正在加载剪辑版本…</span>
    <button v-else class="btn" @click="request()">加载失败，重新加载</button>
  </div>
  <section v-else class="stack review" aria-label="审片">
    <header v-if="cut" class="row spread">
      <div class="row version">
        <select v-model="selected" aria-label="剪辑版本" :disabled="busy">
          <option v-for="(item, i) in review.cuts" :key="item.id" :value="item.id">
            第 {{ item.versionNo }} 版{{ i === 0 ? ' · 最新' : '' }}
          </option>
        </select>
        <span v-if="cut.approved" class="passed"><CircleCheck :size="16" />已通过</span>
        <span v-else class="muted">待发起人确认</span>
      </div>
      <div class="row">
        <button class="btn" aria-label="刷新版本和意见" title="刷新版本和意见" :disabled="busy" @click="request()">
          <RefreshCw :size="16" />
        </button>
        <button class="btn" :aria-expanded="showUpload" :disabled="busy" @click="showUpload = !showUpload">
          <Upload :size="16" />{{ showUpload ? '收起上传' : '上传新版' }}
        </button>
        <button v-if="film.ownerId === user.id && !cut.approved" class="btn primary"
                :disabled="busy || failed || !duration" @click="approve">
          <Check :size="16" />确认通过
        </button>
      </div>
    </header>

    <form v-show="showUpload || !cut" :key="film.id" ref="uploadForm" class="panel stack upload"
          @submit.prevent="upload" @change="uploadError = ''">
      <div>
        <h2><FilmIcon :size="21" />{{ cut ? '上传新版本' : '上传第一版剪辑' }}</h2>
        <p class="muted">仅剧组成员可以审看。每次上传保留旧版片源和意见，新版需单独确认。</p>
      </div>
      <div class="files">
        <label class="field">视频 · MP4，最大 100 MB
          <input type="file" name="video" required accept=".mp4,video/mp4" :disabled="busy">
        </label>
        <label class="field">字幕（可选）· 纯文本 WebVTT，最大 1 MB
          <input type="file" name="caption" accept=".vtt,text/vtt" :disabled="busy">
        </label>
        <button class="btn primary" :disabled="busy"><Upload :size="16" />{{ busy ? '提交中…' : '上传剪辑' }}</button>
      </div>
      <span v-if="uploadError" role="alert">{{ uploadError }}</span>
    </form>

    <div v-if="cut" class="workspace">
      <div class="panel screen">
        <video v-show="!failed" :key="cut.id" ref="player" :poster="covers[film.cover]" controls playsinline preload="metadata"
               :aria-label="`${film.title} 第 ${cut.versionNo} 版`" :src="`/api${base}/${cut.id}/video`"
               @timeupdate="updateTime" @loadedmetadata="updateTime" @durationchange="updateTime"
               @seeked="updateTime" @error="failed = true">
          <track v-if="cut.hasCaption" kind="captions" label="中文字幕" srclang="zh" default
                 :src="`/api${base}/${cut.id}/caption`" @error="captionFailed = true">
        </video>
        <div v-if="failed" class="empty">
          <p>暂时无法播放，请检查网络或视频编码。</p>
          <button class="btn" @click="failed = false; player?.load()">重试播放</button>
        </div>
        <div class="details">
          <div v-if="duration && !failed" class="timeline">
            <span>{{ clock(now) }}</span>
            <div class="ruler" aria-hidden="true">
              <i :style="{ width: Math.min(now / duration * 100, 100) + '%' }" />
              <b v-for="note in notes" :key="note.id" :class="{ done: note.resolved }"
                 :style="{ left: Math.min(note.timeMs / duration * 100, 100) + '%' }" />
            </div>
            <span>{{ clock(duration) }}</span>
          </div>
          <div class="row spread muted">
            <span>{{ cut.uploader }} 上传于 {{ cut.createdAt }}</span>
            <span>{{ !cut.hasCaption ? '无字幕' : captionFailed ? '字幕加载失败' : '可在播放器内切换字幕' }}</span>
          </div>
        </div>
        <form class="composer" @submit.prevent="comment">
          <textarea rows="3" maxlength="600" aria-label="审片意见" placeholder="在此处提意见，例如“伞扣声提前一点”"
                    :value="draft?.content ?? ''" :disabled="busy || !duration || failed"
                    @focus="player?.pause()" @input="editNote"></textarea>
          <div class="row spread">
            <div class="row">
              <span class="stamp"><Clock3 :size="15" />{{ clock(draft?.content ? draft.timeMs : now) }}</span>
              <button v-if="draft?.content && draft.timeMs !== now" class="action" type="button"
                      :disabled="busy || failed || !duration" @click="pin">改用当前时间</button>
            </div>
            <button class="btn primary" :disabled="busy || failed || !duration || !draft?.content.trim()">添加意见</button>
          </div>
        </form>
      </div>

      <aside class="panel notes">
        <div class="row spread heading">
          <h2>审片意见</h2>
          <span class="muted" aria-live="polite">{{ openCount }} 待解决 / 共 {{ notes.length }} 条</span>
        </div>
        <ElSegmented v-if="notes.length" v-model="filter" block class="filter" aria-label="筛选审片意见" :options="['全部','待解决','已解决']" />
        <div v-if="!visibleNotes.length" class="empty muted">{{ filter==='全部' ? '第 '+cut.versionNo+' 版还没有意见' : '暂无'+filter+'的意见' }}</div>
        <ol v-else>
          <li v-for="note in visibleNotes" :key="note.id">
            <div class="row spread">
              <button class="stamp" :disabled="!duration || failed" :aria-label="`定位到 ${clock(note.timeMs)}`"
                      @click="seek(note)"><Clock3 :size="14" />{{ clock(note.timeMs) }}</button>
              <span class="author">{{ note.author }}</span>
            </div>
            <p :class="{ muted: note.resolved }">{{ note.content }}</p>
            <div class="row spread">
              <span v-if="note.resolved" class="passed"><CircleCheck :size="14" />已解决</span>
              <span v-else class="muted">待解决</span>
              <button class="action" :disabled="busy" @click="resolve(note)">
                <RotateCcw v-if="note.resolved" :size="14" /><Check v-else :size="15" />
                {{ note.resolved ? '重新打开' : '标记解决' }}
              </button>
            </div>
          </li>
        </ol>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.review { min-width: 0; font-size: 14px; overflow-wrap: anywhere; }
.spread { justify-content: space-between; }
.version select { width: auto; font-weight: 600; }
h2, .stamp, .passed, .action { display: inline-flex; align-items: center; gap: 6px; }
h2 { margin: 0; font-size: 17px; }
p { margin: 8px 0; line-height: 1.65; }
.upload { padding: 24px; }
.files { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)) auto; align-items: end; gap: 16px; }
.field, input, .screen, .notes { min-width: 0; }
input { width: 100%; }
[role="alert"] { color: #a43b2d; }
.workspace { display: grid; grid-template-columns: minmax(0, 2fr) minmax(320px, 1fr); gap: 20px; align-items: start; }
.screen { overflow: hidden; }
video { display: block; width: 100%; aspect-ratio: 16 / 9; background: #101412; object-fit: contain; }
.details { padding: 16px 20px; }
.timeline, .stamp { font: 600 13px/1.5 Consolas, monospace; }
.timeline { display: flex; align-items: center; gap: 14px; margin-bottom: 12px; }
.ruler { position: relative; flex: 1; height: 4px; background: var(--line); }
.ruler i { display: block; height: 100%; background: var(--accent); }
.ruler b { position: absolute; top: -4px; width: 3px; height: 12px; background: #b16b1d; box-shadow: 0 0 0 1px var(--paper); }
.ruler .done { background: var(--muted); height: 7px; top: -2px; }
.composer, li { border-top: 1px solid var(--line); padding: 16px 20px; }
textarea { display: block; width: 100%; resize: vertical; margin-bottom: 12px; }
.muted, .passed, .action { font-size: 13px; }
.passed { color:#19674d; background:#e5f4eb; padding:3px 9px; border-radius:18px; animation:enter .2s ease-out; }
.filter { margin:0 16px 16px; }
.stamp, .action { color:var(--ink); }
.action, button.stamp { border: 0; cursor: pointer; min-height: 34px; }
.action { padding: 0 4px; background: transparent; font-weight: 600; }
button.stamp { padding: 0 9px; border-radius: 6px; background: #fdefe8; color: #a33616; }
.action:hover, button.stamp:hover { text-decoration: underline; }
button:disabled { cursor: not-allowed; opacity: .55; }
.heading { padding: 18px 20px; }
ol { list-style: none; padding: 0; margin: 0; max-height: 65vh; overflow: auto; }
.author { flex: 1; text-align: right; }
li p { white-space: pre-wrap; font-size: 15px; }
@media (max-width: 840px) {
  .workspace, .files { grid-template-columns: minmax(0, 1fr); }
  ol { max-height: none; }
  .upload, .composer, .details, li, .heading { padding: 14px; }
  .review .row { gap: 8px; }
  .action, button.stamp { min-height: 40px; }
  .review .btn { padding-inline: 12px; }
}
</style>
