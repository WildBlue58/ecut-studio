<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ArrowUpRight, Plus } from 'lucide-vue-next'
import { api, covers, notify, type User, type Film } from './api'

const props = defineProps<{ user:User; create?:boolean }>()
const films = ref<Film[]>([])
const invites = ref<Pick<Film,'id'|'title'|'director'>[]>([])
const data = ref({title:'',synopsis:'',cover:'rain'})
const busy = ref(false)
const ready = ref(false)
const call = ref<{callId:number;filmId:number;startAt?:string;title:string;location:string}>()

async function load() {
  const home = await api<{films:Film[];invitations:typeof invites.value}>('/films')
  call.value = undefined
  films.value = home.films
  invites.value = home.invitations
  ready.value = true
  if (home.films.length) call.value = await api('/next-call')
}
onMounted(() => { if (!props.create) return load() })

async function answer(id:number,accept:boolean) {
  await api('/invitations/'+id,{accept})
  notify(accept ? '已加入剧组' : '已婉拒邀请')
  await load()
}

async function createFilm() {
  if (busy.value) return
  busy.value = true
  try {
    const film = await api<Film>('/films', data.value)
    location.hash = '/film/'+film.id
  } finally { busy.value = false }
}
</script>

<template>
  <form v-if="create" class="panel create stack" @submit.prevent="createFilm">
    <p class="eyebrow">PRIVATE　/　组内可见</p>
    <h1>发起影片</h1>
    <label class="field">片名<input v-model.trim="data.title" maxlength="80" required placeholder="给这个故事起个名字"></label>
    <label class="field">故事梗概<textarea rows="4" v-model="data.synopsis" maxlength="600" placeholder="可以先写一句话，或稍后直接写剧本"/></label>
    <div class="field">选择封面
      <div class="gallery">
        <button v-for="(url, key) in covers" :key="key" type="button" :aria-pressed="data.cover===key"
          @click="data.cover=String(key)"><img :src="url" :alt="({rain:'雨天',night:'夜街',sea:'海边',campus:'校园'} as Record<string,string>)[key]"></button>
      </div>
    </div>
    <div class="row"><button class="btn primary" :disabled="busy">创建并进入片场</button><a href="#/studio" class="btn">取消</a></div>
  </form>
  <section v-else class="stack library">
    <div class="campus">
      <p class="tech">ECUT STUDIO　 /　 {{ user.name }}</p>
      <h1>我的片场</h1>
      <a href="https://commons.wikimedia.org/wiki/File:ECUT_main_building_veranda.jpg" target="_blank" rel="noopener">东华理工大学主楼连廊　© Cooper Yang · CC BY-SA 4.0 ↗</a>
    </div>
    <div v-for="item in invites" :key="item.id" class="panel row invite">
      <p>{{ item.director }} 邀请你加入《{{ item.title }}》</p>
      <button class="btn primary" @click="answer(item.id,true)">接受邀请</button><button class="btn" @click="answer(item.id,false)">婉拒</button>
    </div>
    <a v-if="call?.startAt" class="invite panel row" :href="'#/film/'+call.filmId+'/shoot?call='+call.callId">
      <b>下次通告</b>{{ call.startAt }}　{{ call.title }} · {{ call.location }}<ArrowUpRight :size="16"/>
    </a>
    <div class="row" v-if="ready"><h2>我的影片</h2><span class="tech">{{ String(films.length).padStart(2,'0') }}</span></div>
    <div class="films" v-if="ready">
      <a v-for="f in films" :key="f.id" class="panel film" :href="'#/film/'+f.id">
        <img :src="covers[f.cover]" alt="">
        <div><span class="muted">{{ f.ownerId===user.id?'我发起的':'我参与的' }}</span>
          <h2>{{ f.title }} <ArrowUpRight :size="19"/></h2><p class="muted">{{ f.synopsis || '尚未填写故事梗概' }}</p>
        </div>
      </a>
      <a href="#/new" class="panel add"><Plus :size="22"/>发起影片</a>
    </div>
  </section>
</template>

<style scoped>
.campus{position:relative;margin:-40px calc(-100% / 18) 16px;padding:6vh 5vw 5vh;color:var(--cream);background:linear-gradient(90deg,#0b1414e6,#14181933 88%),linear-gradient(0deg,#181d1d83,transparent),url(/stills/campus.jpg) center 52%/cover}
.campus a{position:absolute;right:5vw;bottom:25px;font-size:12px}
.campus h1{margin-top:24px;font-size:clamp(48px,5vw,96px)}
.library{gap:26px}
.library .film{border-radius:5px;background:transparent;border:0}
.library .film div{padding:18px 0}
.library .film h2{font-size:clamp(23px,2vw,46px)}
.library .film img{border-radius:4px;transition:.35s}
.library .film:hover img{filter:brightness(.8)}
.library .film:hover h2{color:#be3d1a}
.library .add{border:1px dashed #9c9d95;border-radius:4px;background:transparent;align-self:start;aspect-ratio:1.85}
.library .invite{background:#202322;color:var(--cream);border-radius:4px}
.library .invite b{color:#ff8863}.library .invite .btn{color:var(--ink)}.library .invite .primary{background:var(--cream)}
@media(max-width:700px){.campus{margin-block:-24px 0;padding:36px 5vw 48px}.campus a{font-size:10px;bottom:10px}.library{gap:16px}}

.create{max-width:680px;margin:auto;padding:clamp(22px,4vw,44px);gap:22px}
.gallery,.films{display:grid;grid-template-columns:repeat(3,1fr);gap:16px}
.gallery{grid-template-columns:repeat(4,1fr)}
.gallery button{border:3px solid transparent;padding:2px;border-radius:9px}
.gallery button[aria-pressed=true]{border-color:var(--accent)}
img{display:block;width:100%;aspect-ratio:1.85;object-fit:cover}
.gallery img{border-radius:5px}
.film{overflow:hidden}.film div,.invite{padding:20px}.film h2{display:flex;justify-content:space-between;align-items:center;margin:5px 0 8px}.film p{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
.add{min-height:190px;border-style:dashed;display:flex;align-items:center;justify-content:center;gap:10px;color:var(--accent)}
.add:hover,.film:hover{border-color:var(--accent)}
.invite p{margin-right:auto}
@media(max-width:800px){.films{grid-template-columns:repeat(2,1fr)}}
@media(max-width:550px){.films{grid-template-columns:1fr}.gallery{gap:4px}}
</style>
