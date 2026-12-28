<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { Check, Clapperboard, MapPin, Pencil, Plus, RefreshCw, RotateCcw } from 'lucide-vue-next'
import { ElSegmented } from 'element-plus'
import { api, covers, notify, type Film, type User } from './api'

const props = defineProps<{ film: Film, user: User }>()
const owner = computed(() => props.user.id === props.film.ownerId)
const path = computed(() => '/films/' + props.film.id + '/shoot')

interface Call {
  id: number
  title: string
  startAt: string
  location: string
  sceneInfo: string
  note: string | null
  revision: number
  version: number
}
interface Shot {
  id: number
  sceneId: number
  sceneTitle: string
  sceneNo: number
  shotNo: number
  description: string
  still: string
}
interface Take { shotId: number, takeNo: number, note: string | null, chosen: number }
interface Board {
  calls: Call[]
  members: Pick<User, 'id' | 'name' | 'username'>[]
  attendees: { callId: number, userId: number, confirmedVersion: number | null }[]
  shots: Shot[]
  takes: Take[]
}

const board = ref<Board>()
const busy = ref(false)
const failed = ref(false)
const callId = ref<number>()
const call = computed(() => board.value?.calls.find(c => c.id === callId.value))
const roster = computed(() => {
  const people = board.value?.attendees.filter(a => a.callId === callId.value) ?? []
  return people.map(a => ({
    ...a,
    member: board.value?.members.find(m => m.id === a.userId),
    confirmed: a.confirmedVersion === call.value?.version
  }))
})
const mine = computed(() => roster.value.find(a => a.userId === props.user.id))
const editing = ref(false)
const draft = ref({ id: undefined as number | undefined, revision: 0, title: '', startAt: '',
  location: '', sceneInfo: '', note: '', userIds: [] as number[] })

function editCall(current?: Call) {
  draft.value = {
    id: current?.id, revision: current?.revision ?? 0, title: current?.title ?? '',
    startAt: current?.startAt ?? '', location: current?.location ?? '',
    sceneInfo: current?.sceneInfo ?? '', note: current?.note ?? '',
    userIds: current ? roster.value.map(a => a.userId) : board.value!.members.map(m => m.id)
  }
  editing.value = true
}

const filter = ref('全部')
const shots = computed(() => {
  const byShot = new Map<number, Take[]>()
  for (const take of board.value?.takes ?? []) {
    if (!byShot.has(take.shotId)) byShot.set(take.shotId, [])
    byShot.get(take.shotId)!.push(take)
  }
  return (board.value?.shots ?? []).map(shot => {
    const takes = byShot.get(shot.id) ?? []
    return { ...shot, takes, chosen: takes.find(t => t.chosen) }
  })
})
const done = computed(() => shots.value.filter(s => s.chosen).length)
const reshoots = computed(() => shots.value.filter(s => s.takes.length && !s.chosen).length)
const visible = computed(() => shots.value.filter(s => filter.value === '全部'
  || (filter.value === '未完成' ? !s.chosen : !!s.chosen)))
const recording = ref(false)
const target = ref<Shot>()
const take = ref({ note: '', chosen: false })

function newTake(shot: Shot) {
  target.value = shot
  take.value = { note: '', chosen: false }
  recording.value = true
}

async function refresh() {
  const url = path.value
  busy.value = true
  try {
    const data = await api<Board>(url)
    if (url !== path.value) return
    board.value = data
    if (!data.calls.some(c => c.id === callId.value)) callId.value = data.calls[0]?.id
    failed.value = false
  } catch {
    if (url === path.value) failed.value = true
  } finally {
    if (url === path.value) busy.value = false
  }
}

async function save(endpoint: string, body: unknown, message: string) {
  if (busy.value) return
  const url = path.value
  busy.value = true
  try {
    const result = await api<{ id?: number }>(url + endpoint, body)
    if (url !== path.value) return
    if (result.id) callId.value = result.id
    editing.value = recording.value = false
    notify(message)
    await refresh()
  } catch {
    // api 已提示失败，保留表单内容供修正或重试。
    if (url === path.value) busy.value = false
  }
}

function choose(shotId: number, takeNo: number) {
  save('/shots/' + shotId + '/choice', { takeNo }, takeNo ? '已选用第 ' + takeNo + ' 条' : '已标记补拍')
}

watch(path, () => {
  board.value = undefined
  callId.value = Number(new URLSearchParams(location.hash.split('?')[1]).get('call')) || undefined
  target.value = undefined
  editing.value = false
  recording.value = false
  filter.value = '全部'
  failed.value = false
  refresh()
}, { immediate: true })
</script>

<template>
  <div class="shoot">
    <div v-if="failed" class="panel empty" role="alert">
      未能加载最新拍摄安排
      <button class="btn" :disabled="busy" @click="refresh">重新加载</button>
    </div>
    <div v-else-if="!board" class="empty" role="status">正在读取拍摄安排…</div>
    <div v-else class="workspace" :aria-busy="busy">
      <section class="panel">
        <header class="sheet-head row">
          <h2>现场通告</h2>
          <button class="btn" :disabled="busy" aria-label="刷新拍摄安排" title="刷新拍摄安排" @click="refresh">
            <RefreshCw :size="16" />
          </button>
          <button v-if="owner" class="btn" :class="{ primary: !call }" :disabled="busy" @click="editCall()">
            <Plus :size="16" />发布通告
          </button>
        </header>
        <div v-if="call" class="sheet stack">
          <select v-if="board.calls.length > 1" v-model="callId" aria-label="切换通告">
            <option v-for="item in board.calls" :key="item.id" :value="item.id">
              {{ item.startAt.replace('T', ' ') }}　{{ item.title }}
            </option>
          </select>
          <div class="row">
            <h3>{{ call.title }}</h3>
            <button v-if="owner" class="btn" :disabled="busy" @click="editCall(call)">
              <Pencil :size="15" />修改
            </button>
          </div>
          <div class="schedule">
            <time :datetime="call.startAt">
              <strong>{{ call.startAt.slice(11) }}</strong> {{ call.startAt.slice(0, 10) }} 集合
            </time>
            <div class="place"><MapPin :size="18" />{{ call.location }}</div>
          </div>
          <p v-if="call.version > 1" class="warning">
            集合安排已变更，请以本次时间和地点为准。{{ mine && !mine.confirmed ? '请重新确认到场。' : '' }}
          </p>
          <p><span class="muted">拍摄场次　</span>{{ call.sceneInfo }}</p>
          <p v-if="call.note" class="note">{{ call.note }}</p>
          <button v-if="mine && !mine.confirmed" class="btn primary" :disabled="busy"
                  @click="save('/calls/' + call.id + '/confirm', { version: call.version }, '已确认到场')">
            <Check :size="18" />{{ mine.confirmedVersion ? '重新确认到场' : '确认到场' }}
          </button>
          <div v-else-if="mine" class="row selected"><Check :size="18" />你已确认到场</div>
          <p v-else class="muted">本次无需你到场</p>
          <details :key="call.id" class="attendance">
            <summary>已确认到场　{{ roster.filter(a => a.confirmed).length }} / {{ roster.length }} 人</summary>
            <div v-for="person in roster" :key="person.userId" class="row">
              <span>{{ person.member?.name }} <small class="muted">@{{ person.member?.username }}</small></span>
              <span :class="person.confirmed ? 'selected' : 'muted'">
                {{ person.confirmed ? '已确认' : person.confirmedVersion ? '待重新确认' : '待确认' }}
              </span>
            </div>
          </details>
        </div>
        <div v-else class="empty">{{ owner ? '还没有通告，发布第一份拍摄安排吧。' : '片主还未发布拍摄通告。' }}</div>
      </section>

      <section class="panel">
        <header class="sheet-head row">
          <h2>拍摄清单</h2>
          <ElSegmented v-if="shots.length" v-model="filter" aria-label="筛选镜头" :options="['全部','未完成','已选用']" />
        </header>
        <div v-if="!shots.length" class="empty">
          <Clapperboard :size="28" />
          <p>有了分镜，就能逐镜记录条次。</p>
          <a class="btn" :href="'#/film/' + film.id + '/story'">前往分镜</a>
        </div>
        <template v-else>
          <div class="progress" aria-live="polite">
            <div class="row">
              <b class="selected">已选用 {{ done }} / {{ shots.length }} 镜</b>
              <span>未拍 {{ shots.length - done - reshoots }}</span>
              <span :class="{ warning: reshoots }">需补拍 {{ reshoots }}</span>
            </div>
            <progress :max="shots.length" :value="done" aria-label="已选用镜头进度"></progress>
          </div>
          <div v-if="!visible.length" class="empty">{{ filter==='已选用' ? '还没有选用的镜头' : '所有镜头都已选用素材' }}</div>
          <template v-for="(shot, index) in visible" :key="shot.id">
            <h3 v-if="shot.sceneId !== visible[index - 1]?.sceneId" class="scene">
              第 {{ shot.sceneNo }} 场　{{ shot.sceneTitle }}
            </h3>
            <article class="shot">
              <img v-if="shot.still" :src="covers[shot.still]" class="still" alt="" loading="lazy">
              <div class="row">
                <b class="number">第 {{ String(shot.shotNo).padStart(2, '0') }} 镜</b>
                <span v-if="shot.chosen" class="selected">选用第 {{ shot.chosen.takeNo }} 条</span>
                <span v-else-if="shot.takes.length" class="warning">需补拍</span>
                <span v-else class="muted">未拍</span>
                <button class="btn" :disabled="busy" @click="newTake(shot)"><Plus :size="16" />记条次</button>
              </div>
              <p>{{ shot.description }}</p>
              <details v-if="shot.takes.length">
                <summary>已拍 {{ shot.takes.length }} 条　查看与选用</summary>
                <div v-for="item in shot.takes" :key="item.takeNo" class="row log">
                  <b class="number">第 {{ item.takeNo }} 条</b>
                  <span class="note"><b v-if="item.chosen" class="selected">已选用　</b>{{ item.note || '无备注' }}</span>
                  <button v-if="item.chosen" class="btn" :disabled="busy" @click="choose(shot.id, 0)">
                    <RotateCcw :size="14" />标记补拍
                  </button>
                  <button v-else class="btn" :disabled="busy" @click="choose(shot.id, item.takeNo)">选用此条</button>
                </div>
              </details>
            </article>
          </template>
        </template>
      </section>
    </div>

    <el-dialog v-model="editing" :title="draft.id ? '修改通告' : '发布通告'" width="min(520px, 94vw)"
               top="6vh" :close-on-click-modal="false">
      <form class="stack" @submit.prevent="save('/calls', draft, draft.id ? '通告已更新' : '已发布通告')">
        <label class="field">通告标题<input v-model="draft.title" required maxlength="80" placeholder="如 雨停之前 · 连廊外景"></label>
        <label class="field">集合时间<input v-model="draft.startAt" required type="datetime-local"></label>
        <label class="field">集合地点<input v-model="draft.location" required maxlength="160" placeholder="校区、楼栋和具体入口"></label>
        <p v-if="draft.id" class="warning">修改时间或地点后，到场人员需要重新确认。</p>
        <label class="field">拍摄场次<input v-model="draft.sceneInfo" required maxlength="200" placeholder="如 第 2 场 连廊、第 3 场 楼梯间"></label>
        <fieldset>
          <legend>到场人员（已选 {{ draft.userIds.length }} 人）</legend>
          <label v-for="m in board?.members" :key="m.id" class="check">
            <input v-model="draft.userIds" type="checkbox" :value="m.id">{{ m.name }} <small class="muted">@{{ m.username }}</small>
          </label>
        </fieldset>
        <label class="field">补充说明（选填）<textarea v-model="draft.note" rows="2" maxlength="500" placeholder="器材、服装或天气提醒"></textarea></label>
        <div class="row actions">
          <button type="button" class="btn" :disabled="busy" @click="editing = false">取消</button>
          <button class="btn primary" :disabled="busy || !draft.userIds.length">{{ draft.id ? '保存修改' : '发布通告' }}</button>
        </div>
      </form>
    </el-dialog>

    <el-dialog v-model="recording" title="记录条次" width="min(460px, 94vw)" :close-on-click-modal="false">
      <form v-if="target" class="stack" @submit.prevent="save('/shots/' + target.id + '/takes', take, '已记录条次')">
        <p>第 {{ target.sceneNo }} 场 · 第 {{ target.shotNo }} 镜　{{ target.description }}</p>
        <label class="field">现场备注（选填）<textarea v-model="take.note" rows="3" maxlength="300" placeholder="如 伞扣声清晰，结尾有风噪"></textarea></label>
        <label class="check"><input v-model="take.chosen" type="checkbox">选用这一条</label>
        <p class="muted">没有选用条次的已拍镜头会标为需补拍。</p>
        <div class="row actions">
          <button type="button" class="btn" :disabled="busy" @click="recording = false">取消</button>
          <button class="btn primary" :disabled="busy">保存条次</button>
        </div>
      </form>
    </el-dialog>
  </div>
</template>

<style scoped>
.shoot { overflow-wrap: anywhere; color: var(--ink); font-size: 14px; line-height: 1.6; }
.workspace { display: grid; grid-template-columns: minmax(320px, 0.8fr) minmax(0, 1.5fr); align-items: start; gap: 20px; }
.panel, .sheet > *, form > *, input, select { min-width: 0; }
.sheet-head, .sheet, .progress, .shot { padding: 18px 22px; }
.sheet-head { min-height: 72px; border-bottom: 1px solid var(--line); gap: 8px; }
h2, h3, p, fieldset { margin: 0; }
h2 { font-size: 18px; margin-right: auto; }
h3 { flex: 1 1 140px; font-size: 17px; line-height: 1.45; }
.sheet select { width: 100%; }
.schedule { border-left: 3px solid var(--flare); padding: 2px 0 2px 16px; }
.number, time, .progress { font-variant-numeric: tabular-nums; }
.number, time { font-family: ui-monospace, Consolas, monospace; }
time { display: flex; align-items: baseline; flex-wrap: wrap; gap: 0 12px; color: var(--muted); }
time strong { font-size: 36px; letter-spacing: -0.04em; line-height: 1.2; color: var(--accent); }
.place { display: flex; align-items: start; gap: 7px; margin-top: 8px; font-size: 16px; font-weight: 600; }
.place svg { flex: none; margin-top: 4px; }
.note { white-space: pre-wrap; }
.warning { color: #954410; font-weight: 600; }
.selected { color: var(--accent); font-weight: 600; }
.attendance { border-top: 1px solid var(--line); padding-top: 8px; }
.attendance .row { justify-content: space-between; padding: 5px 0; }
summary { cursor: pointer; padding: 8px 0; color: var(--muted); }
summary:hover, summary:focus-visible { color: var(--accent); }
.progress .row { justify-content: end; }
.progress b { margin-right: auto; }
progress { display:block; appearance:none; width:100%; height:6px; margin-top:14px; accent-color:#26745a; border:none; }
progress::-webkit-progress-bar { background:#edede7; border-radius:6px; }
progress::-webkit-progress-value { background:#26745a; border-radius:6px; transition:width .22s; }
.still { float:left; width:clamp(90px,8vw,160px); aspect-ratio:1.55; object-fit:cover; border-radius:5px; margin-right:20px; }
.shot { display:flow-root; }
.shot details { clear:both; }
.shot>.row>span { font-size:13px; padding:2px 9px; border-radius:20px; background:#f0f0eb; }
.shot>.row>.warning { background:#fff0dd; }
.shot>.row>.selected { color:#19674d; background:#e2f3ea; animation:enter .22s ease-out; }
@media(max-width:650px){
  .still { width:78px; margin:0 12px 6px 0; }
  .shot { position:relative; }
  .shot>.row { min-height:46px; padding-right:84px; }
  .shot>.row>.btn { position:absolute; right:14px; top:15px; padding:6px 9px; }
  .shot p { clear:both; }
}
.scene { padding: 10px 22px; background: var(--bg); font-size: 15px; }
.shot + .shot, .log { border-top: 1px solid var(--line); }
.shot p { font-size: 15px; margin-top: 6px; white-space: pre-wrap; }
.shot .btn { margin-left: auto; }
.log { padding: 9px 0; }
.log .note { flex: 1 1 100px; }
.empty p { margin: 10px 0 16px; }
fieldset { border: 1px solid var(--line); border-radius: 8px; padding: 6px 12px; max-height: 180px; overflow-y: auto; }
.check { display: flex; align-items: center; gap: 7px; min-height: 36px; cursor: pointer; }
.check input { width: 17px; height: 17px; min-height: 0; padding: 0; margin: 0; flex: none; accent-color: var(--accent); }
.actions { justify-content: end; }
@media (max-width: 820px) {
  .workspace { grid-template-columns: minmax(0, 1fr); gap: 16px; }
  .sheet-head, .sheet, .progress, .shot, .scene { padding: 14px 16px; }
  .sheet { gap: 12px; }
  .btn, .check, summary { min-height: 42px; }
  .shot .row, .progress .row { gap: 8px; }
  .progress b { flex-basis: 100%; }
  .progress .row { justify-content: start; }
  .log .note { order: 1; flex-basis: 100%; }
  input, select, textarea { max-width: 100%; font-size: 16px; }
}
</style>
