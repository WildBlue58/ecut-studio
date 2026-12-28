<script setup lang="ts">
import { computed, ref, watch, type Component } from 'vue'
import { ArrowLeft, Plus, UserRound, UserPlus } from 'lucide-vue-next'
import { api, covers, notify, setViewer, type Film, type User } from './api'
import Account from './Account.vue'
import Story from './Story.vue'
import Crew from './Crew.vue'
import Jobs from './Jobs.vue'
import Shoot from './Shoot.vue'
import Review from './Review.vue'
import Screen from './Screen.vue'
import Festival from './Festival.vue'
import Desk from './Desk.vue'

const stages: Record<string, [string, Component]> = {
  story: ['剧本与分镜', Story],
  crew: ['剧组招募', Crew],
  shoot: ['拍摄', Shoot],
  review: ['审片', Review],
  screen: ['展映与署名', Screen],
}
const hash = ref(location.hash)
const parts = computed(() => hash.value.split('?')[0].split('/').slice(1))
const page = computed(() => parts.value[0] || 'show')
const stage = computed(() => Object.hasOwn(stages, parts.value[2]) ? parts.value[2] : Object.keys(stages)[0])
const user = ref<User | null>(null)
const film = ref<Film>()
const loaded = ref(false)
const failure = ref('')
const inviting = ref(false)
const username = ref('')
const dark = computed(() => ['show','watch','author'].includes(page.value))

window.addEventListener('hashchange', () => {
  hash.value = location.hash
  window.scrollTo(0,0)
})
window.addEventListener('session-expired', () => {
  location.reload()
})

const identity = new BroadcastChannel('studio-account')
identity.onmessage = () => location.reload()
function changeAccount(account: User|null) {
  if (account?.id !== user.value?.id) identity.postMessage('change')
  user.value = account
}
watch(user, setViewer, { flush: 'sync' })

async function boot() {
  failure.value = ''
  try {
    user.value = await api<User|null>('/me')
    loaded.value = true
  } catch { failure.value = '无法连接片场，请检查服务是否启动' }
}
boot()

watch([hash, loaded], async () => {
  if (!loaded.value) return
  const url = hash.value
  failure.value = ''
  inviting.value = false
  username.value = ''
  if (!user.value && ['film','studio','new','profile'].includes(page.value)) {
    location.hash = '/login?next=' + encodeURIComponent(url.slice(2) || 'studio')
    return
  }
  if (page.value !== 'film') { film.value = undefined; return }
  const id = Number(parts.value[1])
  if (film.value?.id === id) return
  film.value = undefined
  try {
    const data = await api<Film>('/films/' + id)
    if (url === hash.value) film.value = data
  } catch { if (url === hash.value) failure.value = '影片不存在或你还未加入剧组' }
})

async function invite() {
  await api('/films/' + film.value!.id + '/invite', { username: username.value })
  notify('邀请已发送，对方可在「我的片场」接收')
  inviting.value = false
  username.value = ''
}
</script>

<template>
  <div class="site" :class="{ dark: dark || page==='jobs', cinema: page==='show'||page==='jobs', [page]:true }">
    <header class="top">
      <div class="bar">
        <a class="brand" href="#/"><img src="/mark.svg" alt="">东理片场<small>ECUT STUDIO</small></a>
        <nav aria-label="主导航">
          <a href="#/" :class="{active: dark}" aria-label="展映">展映</a>
          <a href="#/jobs" :class="{active: page==='jobs'}">招募</a>
          <a href="#/studio" :class="{active: ['film','studio'].includes(page)}">我的片场</a>
        </nav>
        <a :href="user ? '#/profile' : '#/login'" class="who"><UserRound :size="17"/>{{ user?.name || '登录' }}</a>
        <a href="#/new" class="btn primary"><Plus :size="16"/>发起影片</a>
      </div>
    </header>
    <main class="wrap" :class="{ festival: dark || page==='jobs' }">
      <div v-if="failure" class="empty">{{ failure }}　<a class="btn" href="#/studio" v-if="loaded">返回片场</a><button v-else class="btn" @click="boot">重新连接</button></div>
      <p v-else-if="!loaded" class="empty">正在进入片场…</p>
      <Festival v-else-if="dark" :page="page" :id="parts[1]" :key="hash"/>
      <Jobs v-else-if="page==='jobs'" :user="user" :key="hash"/>
      <Account v-else-if="page==='login'||page==='profile'" :user="user" :key="hash" @change="changeAccount"/>
      <Desk v-else-if="user && (page==='studio'||page==='new')" :user="user" :create="page==='new'" :key="page"/>
      <template v-else-if="page==='film' && user && film">
        <div class="workspace masthead">
          <img class="film-back" :src="covers[film.cover]" alt="">
          <a class="row muted" href="#/studio"><ArrowLeft :size="15"/>我的片场</a>
          <div class="row"><h1>{{ film.title }}</h1>
            <button v-if="film.ownerId===user.id" class="btn" @click="inviting=true"><UserPlus :size="16"/>邀请搭档</button>
          </div>
          <nav aria-label="影片工作台">
            <a v-for="([label], key, i) in stages" :key="key" :class="{active: stage===key}" :href="'#/film/'+film.id+'/'+key"><small>0{{ i+1 }}</small>{{ label }}</a>
          </nav>
        </div>
        <component :is="stages[stage][1]" :film="film" :user="user" :key="stage==='shoot' ? hash : film.id+'-'+stage"/>
        <el-dialog v-model="inviting" title="邀请搭档" width="min(420px, 92vw)">
          <form class="stack" @submit.prevent="invite">
            <label class="field">对方的片场账号<input v-model.trim="username" required maxlength="32" placeholder="请输入已注册的账号"></label>
            <p class="muted">对方接受后即可查看组内剧本、通告和剪辑。</p>
            <button class="btn primary">发送邀请</button>
          </form>
        </el-dialog>
      </template>
    </main>
  </div>
</template>
