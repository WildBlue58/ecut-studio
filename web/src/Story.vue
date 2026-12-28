<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { ArrowDown, ArrowUp, Clapperboard, FileText, Pencil, Plus, Sparkles, Volume2 } from 'lucide-vue-next'
import { api, covers, confirmAction, notify, type Film, type User } from './api'

type Scene = { id: number; title: string; script: string; revision: number; position: number }
type Frame = { description: string; framing: string; sound: string; seconds: number; still?: string }
type Shot = Frame & { id: number; sceneId: number; revision: number; position: number }
type Story = { scenes: Scene[]; shots: Shot[]; aiDestination: string | null }
type Proposal = {
  excerpt: string; sceneId: number; revision: number; destination: string
  state: 'preview' | 'waiting' | 'failed' | 'ready'
  frames: Frame[]
}
type Editor = { sceneId: number; frame: Frame; shot?: Shot; suggestion?: Frame }

const props = defineProps<{ film: Film; user: User }>()
const path = computed(() => '/films/' + props.film.id + '/story')
const story = ref<Story>()
const failed = ref(false)
const saving = ref(false)
const scene = ref<Scene>()
const title = ref('')
const script = ref('')
const page = ref<'script' | 'shots'>('script')
const paper = ref<HTMLTextAreaElement>()
const proposal = ref<Proposal>()
const selectionHint = ref('')
const editor = ref<Editor>()
const shots = computed(() => story.value?.shots.filter(s => s.sceneId === scene.value?.id) ?? [])
const duration = computed(() => shots.value.reduce((sum, s) => sum + s.seconds, 0))
const dirty = computed(() => title.value !== (scene.value?.title ?? '') || script.value !== (scene.value?.script ?? ''))
const stale = computed(() => dirty.value || scene.value?.revision !== proposal.value?.revision)
const number = (n: number) => String(n).padStart(2, '0')

function fillScene(next?: Scene) {
  scene.value = next
  title.value = next?.title ?? ''
  script.value = next?.script ?? ''
  selectionHint.value = ''
}

function selectScene(next?: Scene) {
  fillScene(next)
  proposal.value = undefined
  page.value = 'script'
}

async function changeScene(event?: Event) {
  const select = event?.target as HTMLSelectElement | undefined
  const next = story.value?.scenes.find(s => s.id === Number(select?.value))
  if ((dirty.value || proposal.value) && !await confirmAction('放弃当前修改？', '切换场次后，未保存的剧本和分镜建议将丢失。', '放弃并切换')) {
    if (select) select.value = String(scene.value?.id ?? '')
    return
  }
  selectScene(next)
}

let session = 0
async function load() {
  const current = ++session
  story.value = undefined
  editor.value = undefined
  failed.value = saving.value = false
  selectScene()
  try {
    const data = await api<Story>(path.value)
    if (current !== session) return
    story.value = data
    selectScene(data.scenes[0])
  } catch {
    if (current === session) failed.value = true
  }
}
watch(() => [props.film.id, props.user.id], load, { immediate: true })

async function write<T>(action: string, body: unknown, apply: (data: T) => void) {
  if (saving.value) return
  const current = session
  saving.value = true
  try {
    const data = await api<T>(path.value + action, body)
    if (current === session) apply(data)
  } catch {
    // api 已提示错误，保留当前草稿。
  } finally {
    if (current === session) saving.value = false
  }
}

function saveScene() {
  const id = scene.value?.id
  write<Scene[]>('/scene', { id, revision: scene.value?.revision, title: title.value, script: script.value }, rows => {
    story.value!.scenes = rows
    fillScene(id ? rows.find(s => s.id === id) : rows.at(-1))
    notify('场次已保存')
  })
}

function swap(kind: 'scene' | 'shot', index: number) {
  const isScene = kind === 'scene'
  const rows = isScene ? story.value!.scenes : shots.value
  const body = { sceneId: isScene ? null : scene.value!.id, first: rows[index].id, second: rows[index + 1].id }
  if (isScene) {
    write<Scene[]>('/swap', body, list => {
      story.value!.scenes = list
      fillScene(list.find(s => s.id === scene.value!.id))
    })
  } else {
    write<Shot[]>('/swap', body, list => { story.value!.shots = list })
  }
}

function edit(shot?: Shot, suggestion?: Frame) {
  const source = shot ?? suggestion
  const frame = source
    ? { description: source.description, framing: source.framing, sound: source.sound, seconds: source.seconds, still:source.still || '' }
    : { description: '', framing: '', sound: '', seconds: 5, still:'' }
  editor.value = { sceneId: scene.value!.id, shot, suggestion, frame }
}

function saveShot({ shot, sceneId, frame, suggestion }: Editor) {
  if (suggestion && stale.value) return
  const sourceRevision = suggestion ? proposal.value?.revision : undefined
  write<Shot[]>('/shot', { id: shot?.id, revision: shot?.revision, sceneId, frame, sourceRevision }, rows => {
    story.value!.shots = rows
    if (suggestion) dismiss(suggestion)
    editor.value = undefined
    notify(sceneId !== scene.value?.id ? '镜头已移至目标场次末尾' : '镜头已保存')
  })
}

function preview() {
  const input = paper.value!
  const excerpt = input.value.slice(input.selectionStart, input.selectionEnd)
  if (!excerpt.trim() || excerpt.length > 2000) {
    selectionHint.value = '请在剧本中选中 1 至 2000 字'
    input.focus()
    return
  }
  selectionHint.value = ''
  proposal.value = {
    excerpt, sceneId: scene.value!.id, revision: scene.value!.revision,
    destination: story.value!.aiDestination!, state: 'preview', frames: []
  }
}

async function generate() {
  const item = proposal.value!
  if (stale.value || item.state === 'waiting') return
  item.state = 'waiting'
  const { sceneId, revision, destination, excerpt } = item
  try {
    item.frames = await api<Frame[]>(path.value + '/suggest', { sceneId, revision, destination, excerpt, confirmed: true })
    item.state = 'ready'
  } catch {
    item.state = 'failed'
  }
}

function dismiss(frame: Frame) {
  const item = proposal.value!
  item.frames = item.frames.filter(f => f !== frame)
  if (!item.frames.length) proposal.value = undefined
}
</script>

<template>
  <div v-if="!story" class="panel empty" role="status">
    <template v-if="failed">未能加载剧本　<button class="btn" @click="load">重新加载</button></template>
    <template v-else>正在打开剧本…</template>
  </div>
  <section v-else class="story panel" aria-label="剧本与分镜">
    <header class="toolbar row">
      <select :value="scene?.id ?? ''" aria-label="选择场次" :disabled="saving || !story.scenes.length" @change="changeScene">
        <option v-if="!scene" value="">新场次</option>
        <option v-for="s in story.scenes" :key="s.id" :value="s.id">第 {{ number(s.position) }} 场　{{ s.title }}</option>
      </select>
      <div v-if="scene && story.scenes.length > 1" class="arrows">
        <button aria-label="上移场次" title="上移场次" :disabled="saving || dirty || scene.position === 1"
                @click="swap('scene', scene.position - 2)"><ArrowUp /></button>
        <button aria-label="下移场次" title="下移场次" :disabled="saving || dirty || scene.position === story.scenes.length"
                @click="swap('scene', scene.position - 1)"><ArrowDown /></button>
      </div>
      <button v-if="scene" class="btn" :disabled="saving" @click="changeScene()"><Plus />新场次</button>
      <button v-else-if="story.scenes.length" class="btn" :disabled="saving" @click="selectScene(story.scenes[0])">取消新建</button>
    </header>

    <div class="switch">
      <button :aria-pressed="page === 'script'" @click="page = 'script'"><FileText />剧本</button>
      <button :aria-pressed="page === 'shots'" @click="page = 'shots'"><Clapperboard />分镜 · {{ shots.length }}</button>
    </div>

    <div class="desk">
      <div class="sheet" :class="{ hidden: page !== 'script' }">
        <form @submit.prevent="saveScene">
          <div class="row heading">
            <h2><FileText />{{ scene ? '剧本' : '写下新场次' }}</h2>
            <small class="muted" role="status">{{ dirty ? '尚未保存' : scene ? '已保存' : '' }}</small>
            <button class="btn primary" :disabled="saving || !dirty || !title.trim()">保存场次</button>
          </div>
          <input v-model="title" class="scene-title" maxlength="80" required aria-label="场次标题"
                 placeholder="场次标题，如 教学楼连廊 · 日外" :disabled="saving">
          <textarea ref="paper" v-model="script" maxlength="15000" aria-label="剧本正文" class="paper"
                    placeholder="写下这一场的动作、对白和声音…" :disabled="saving" @select="selectionHint = ''" />
        </form>
        <div class="row foot">
          <small class="muted">{{ script.length }} 字</small>
          <small v-if="!story.aiDestination" class="muted">AI 未配置，可手工建镜</small>
          <template v-else-if="!proposal">
            <small class="muted" role="status">{{ dirty || !scene ? '保存场次后可选段' : selectionHint || '选中文字预览' }}</small>
            <button class="btn" :disabled="!scene || dirty || saving || !script" @click="preview"><Sparkles />拆成分镜</button>
          </template>
        </div>

        <section v-if="proposal" class="proposal stack" aria-label="选段分镜建议">
          <div class="row">
            <strong><Sparkles />{{ proposal.state === 'ready' ? '分镜建议' : '选段预览' }}</strong>
            <button class="link" :disabled="saving" @click="proposal = undefined">关闭</button>
          </div>
          <blockquote>{{ proposal.excerpt }}</blockquote>
          <small role="status">仅将以上选段发送至 {{ proposal.destination }}</small>
          <p v-if="stale" class="warning" role="alert">原文已变更。请对照上方选段，保存最新剧本并重新选段。</p>
          <template v-else-if="proposal.state === 'ready'">
            <article v-for="(frame, i) in proposal.frames" :key="i" class="idea">
              <strong>{{ frame.framing }} · {{ frame.seconds }} 秒</strong>
              <p>{{ frame.description }}</p>
              <div class="audio muted"><Volume2 />{{ frame.sound }}</div>
              <div class="row">
                <button class="link" :disabled="saving" @click="dismiss(frame)">忽略</button>
                <button class="btn" :disabled="saving" @click="edit(undefined, frame)">修改</button>
                <button class="btn primary" :disabled="saving"
                        @click="saveShot({ sceneId: proposal.sceneId, frame, suggestion: frame })">采纳</button>
              </div>
            </article>
          </template>
          <p v-else-if="proposal.state === 'waiting'" role="status">正在生成建议，可以继续手工建镜…</p>
          <template v-else>
            <p v-if="proposal.state === 'failed'" role="alert">没生成新分镜，原稿已保留。</p>
            <button class="btn primary" :disabled="saving" @click="generate">
              {{ proposal.state === 'failed' ? '确认重新发送' : '确认发送并生成' }}
            </button>
          </template>
        </section>
      </div>

      <div class="board" :class="{ hidden: page !== 'shots' }">
        <div class="row heading">
          <h2><Clapperboard />分镜</h2>
          <small class="muted">{{ shots.length }} 镜 · 预计 {{ duration }} 秒</small>
          <button v-if="scene" class="btn" :disabled="saving" @click="edit()"><Plus />手工建镜</button>
        </div>
        <div v-if="!shots.length" class="empty">
          <Clapperboard :size="36" :stroke-width="1.3" />
          <p>{{ scene ? '还没有镜头' : '先保存场次，再添加镜头' }}</p>
          <small v-if="scene">从一个动作开始，写下画面、景别和声音。</small>
          <button v-else class="btn back" @click="page = 'script'">去写剧本</button>
        </div>
        <article v-for="(shot, i) in shots" :key="shot.id" class="shot">
          <button class="photo" :aria-label="'编辑第 '+shot.position+' 镜参考图'" @click="edit(shot)">
            <img v-if="shot.still" :src="covers[shot.still]" loading="lazy" alt="">
            <span v-else>＋ 参考图</span>
            <small>{{ number(shot.position) }}</small>
          </button>
          <div>
            <div class="row">
              <strong>{{ shot.framing || '景别待定' }}</strong>
              <small class="muted">{{ shot.seconds }} 秒</small>
              <div class="arrows">
                <button :aria-label="'上移第 ' + shot.position + ' 镜'" title="上移镜头" :disabled="saving || i === 0"
                        @click="swap('shot', i - 1)"><ArrowUp /></button>
                <button :aria-label="'下移第 ' + shot.position + ' 镜'" title="下移镜头" :disabled="saving || i === shots.length - 1"
                        @click="swap('shot', i)"><ArrowDown /></button>
                <button :aria-label="'修改第 ' + shot.position + ' 镜'" title="修改镜头" :disabled="saving"
                        @click="edit(shot)"><Pencil /></button>
              </div>
            </div>
            <p>{{ shot.description }}</p>
            <div v-if="shot.sound" class="audio muted"><Volume2 />{{ shot.sound }}</div>
          </div>
        </article>
      </div>
    </div>

    <el-dialog :model-value="!!editor" width="min(480px, 92vw)" :close-on-click-modal="false"
               :title="editor?.shot ? '修改镜头' : editor?.suggestion ? '采纳分镜建议' : '手工建镜'"
               :show-close="!saving" :close-on-press-escape="!saving" @close="editor = undefined">
      <form v-if="editor" class="stack shot-form" @submit.prevent="saveShot(editor)">
        <label v-if="editor.shot && story.scenes.length > 1" class="field">所属场次
          <select v-model="editor.sceneId" :disabled="saving">
            <option v-for="s in story.scenes" :key="s.id" :value="s.id">第 {{ s.position }} 场　{{ s.title }}</option>
          </select>
        </label>
        <div class="field">镜头参考图
          <div class="refs">
            <button type="button" :aria-pressed="!editor.frame.still" @click="editor.frame.still=''">无图</button>
            <button v-for="(url,key) in covers" :key="key" type="button" :aria-pressed="editor.frame.still===key" @click="editor.frame.still=String(key)">
              <img :src="url" :alt="({night:'夜街',rain:'雨天',sea:'海边',campus:'主楼连廊'} as Record<string,string>)[key]">
            </button>
          </div>
        </div>
        <label class="field">画面与动作
          <textarea v-model="editor.frame.description" required maxlength="600" rows="4" :disabled="saving"
                    placeholder="手指按住伞扣，镜头停在手上。" />
        </label>
        <div class="pair">
          <label class="field">景别<input v-model="editor.frame.framing" maxlength="32" placeholder="近景" :disabled="saving"></label>
          <label class="field">预计片长（秒）<input v-model.number="editor.frame.seconds" type="number" min="1" max="3600" required :disabled="saving"></label>
        </div>
        <label class="field">声音<input v-model="editor.frame.sound" maxlength="200" placeholder="伞扣咔哒声，雨声渐弱" :disabled="saving"></label>
        <div class="row">
          <button class="btn" type="button" :disabled="saving" @click="editor = undefined">取消</button>
          <button class="btn primary" :disabled="saving || !editor.frame.description.trim()">
            {{ editor.suggestion ? '采纳并保存' : '保存镜头' }}
          </button>
        </div>
      </form>
    </el-dialog>
  </section>
</template>

<style scoped>
.story {
  min-width: 0;
  overflow-wrap: anywhere;
  font-variant-numeric: tabular-nums;
  --pad: clamp(16px, 2.1vw, 28px);
}
.toolbar, .heading, .foot { gap: 10px; }
.toolbar { padding: 14px var(--pad); border-bottom: 1px solid var(--line); }
.toolbar select { width: min(38%, 360px); min-width: 0; font-weight: 600; }
.toolbar .btn, .heading .btn, .shot .arrows, .proposal .link, .foot > :nth-child(2) { margin-left: auto; }
.desk { display: grid; grid-template-columns: 46% 54%; }
.sheet, .board { min-width: 0; padding: var(--pad); }
.sheet { border-right: 1px solid var(--line); }
.heading { min-height: 40px; margin-bottom: 20px; }
h2, .proposal strong, .audio, .arrows, .switch button {
  display: flex;
  align-items: center;
  gap: 8px;
}
h2 { font-size: 18px; margin: 0; }
small, .link { font-size: 13px; }
.story svg:not(.empty svg) { width: 17px; height: 17px; flex: none; }
h2 svg, .proposal strong, .link, .index { color: var(--accent); }
.story button:disabled { opacity: .45; cursor: not-allowed; }
.switch, .back { display: none; }
.link, .arrows button, .switch button {
  border: 0;
  background: transparent;
  font-family: inherit;
  cursor: pointer;
}
.arrows { gap: 2px; }
.arrows button { display: grid; place-items: center; width: 34px; height: 34px; border-radius: 6px; color: var(--muted); }
.arrows button:enabled:hover, .link:hover { background: var(--bg); color: var(--accent); }
.scene-title, .paper { width: 100%; border: 0; border-radius: 0; padding: 0; }
.scene-title { font-size: 18px; font-weight: 600; padding: 10px 0; border-bottom: 1px solid var(--line); }
.paper {
  margin-top: 12px;
  min-height: 280px;
  height: clamp(280px, 38vh, 520px);
  font-size: 16px;
  line-height: 34px;
  resize: vertical;
  background: repeating-linear-gradient(transparent 0 33px, var(--bg) 33px 34px);
}
.paper::selection { background: #cde7dc; }
.paper:focus-visible, .scene-title:focus-visible { outline: 2px solid var(--accent); outline-offset: 3px; }
.foot { margin-top: 16px; }
.proposal { margin-top: 20px; background: #eef5f1; padding: 16px; border-radius: 9px; gap: 12px; }
blockquote { margin: 0; padding-left: 12px; border-left: 2px solid var(--accent); max-height: 180px; overflow: auto; }
blockquote, .story p, .audio { white-space: pre-wrap; line-height: 1.75; }
.story p { margin: 6px 0; }
.idea { border-top: 1px solid var(--line); padding-top: 14px; }
.idea .row { margin-top: 8px; }
.warning { color: #914415; }
.shot {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr);
  gap: 16px;
  padding: 16px 0 20px;
  border-top: 1px solid var(--line);
}
.shot:last-child { padding-bottom: 0; }
.photo{width:clamp(124px,11vw,275px);aspect-ratio:1.53;background:#e9e8e0;position:relative;align-self:center;font-size:13px;overflow:hidden;border-radius:3px;color:#555}
.photo img,.refs img{width:100%;height:100%;object-fit:cover;display:block;transition:transform .3s}
.photo:hover img{transform:scale(1.06)}
.photo small{position:absolute;top:0;left:0;padding:4px 9px;color:white;background:#101010ae;font:600 12px Consolas,monospace}
.refs{display:flex;gap:5px}.refs button{width:20%;height:52px;padding:2px;border:2px solid transparent}
.refs [aria-pressed=true]{border-color:#e74b24}
@media(max-width:1050px) and (min-width:781px), (max-width:550px){.photo{width:100%;aspect-ratio:2.5}.shot{grid-template-columns:minmax(0,1fr)}}
.audio { align-items: flex-start; font-size: 14px; }
.audio svg { margin-top: 4px; }
.board .empty { padding: 70px 0; border-top: 1px solid var(--line); }
.empty p { color: var(--ink); font-weight: 600; }
.shot-form .row { justify-content: flex-end; }
.pair { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.shot-form .field, .shot-form input, .shot-form select { min-width: 0; width: 100%; }
@media (max-width: 780px) {
  .desk { display: block; }
  .sheet { border: 0; }
  .hidden { display: none; }
  .switch { display: flex; border-bottom: 1px solid var(--line); }
  .switch button { flex: 1; justify-content: center; padding: 12px 0; font-size: 15px; color: var(--muted); }
  .switch button[aria-pressed="true"] { box-shadow: inset 0 -2px var(--accent); font-weight: 600; color: var(--accent); }
  .toolbar select { flex: 1 1 120px; }
  .arrows button { width: 38px; height: 40px; }
  .back { display: inline-flex; margin-top: 8px; }
  .shot { gap: 10px; }
  .shot .row { gap: 6px; }
  .heading { margin-bottom: 12px; }
  .paper { min-height: 210px; height: 32vh; }
  .foot { gap: 8px; }
}
@media (max-width: 430px) {
  .toolbar select { flex-basis: 100%; }
  .board .heading small { order: 1; flex-basis: 100%; }
  .foot small:nth-child(2) { order: 1; width: 100%; }
  .foot .btn { margin-left: auto; }
}
</style>
