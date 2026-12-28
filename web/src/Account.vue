<script setup lang="ts">
import { ref } from 'vue'
import { api, notify, type User } from './api'

const props = defineProps<{user:User|null}>()
const emit = defineEmits<{change:[User|null]}>()
const registering = ref(false)
const busy = ref(false)
const data = ref({ name:props.user?.name || '', username:props.user?.username || '', bio:props.user?.bio || '', password:'' })

async function save() {
  if (busy.value) return
  busy.value = true
  try {
    const endpoint = props.user ? '/profile' : registering.value ? '/register' : '/login'
    const {name, username, bio, password} = data.value
    const account = await api<User>(endpoint, props.user ? {name,bio} : {name,username,password})
    emit('change', account)
    notify(props.user ? '资料已更新' : '欢迎来到东理片场')
    const next = new URLSearchParams(location.hash.split('?')[1]).get('next')
    location.hash = '/' + (next || 'studio')
  } finally { busy.value = false }
}

async function logout() {
  await api('/logout', {})
  emit('change',null)
  location.hash = '/'
}
</script>

<template>
  <section class="account panel">
    <div class="poster"><span>东理片场　/　ECUT STUDIO</span><strong>从一页剧本，<br>到片尾署名。</strong><a href="https://commons.wikimedia.org/wiki/File:ECUT_main_building_veranda.jpg" target="_blank" rel="noopener">东理主楼连廊 · Cooper Yang / CC BY-SA 4.0 ↗</a></div>
    <form class="stack" @submit.prevent="save">
      <p class="eyebrow">{{ user ? '@'+user.username : '东华理工大学 · 校园电影工作室' }}</p>
      <h1>{{ user ? '个人资料' : registering ? '创建账号' : '登录片场' }}</h1>
      <label v-if="!user" class="field">账号<input required v-model.trim="data.username" maxlength="32" autocomplete="username" placeholder="字母、数字、下划线或短横线"></label>
      <label v-if="user||registering" class="field">昵称<input required v-model.trim="data.name" maxlength="32" autocomplete="nickname"></label>
      <label v-if="user" class="field">组内简介<textarea rows="4" maxlength="300" v-model="data.bio" placeholder="你在剧组擅长做什么？"/></label>
      <label v-else class="field">密码<input required v-model="data.password" type="password" minlength="8" :autocomplete="registering?'new-password':'current-password'" placeholder="至少 8 个字符"></label>
      <button class="btn primary" :disabled="busy">{{ user ? '保存资料' : registering ? '注册并进入' : '登录' }}</button>
      <button v-if="user" type="button" class="btn" @click="logout">退出登录</button>
      <button v-else type="button" class="link" @click="registering=!registering">{{ registering ? '已有账号，去登录' : '第一次来？注册账号' }}</button>
    </form>
  </section>
</template>

<style scoped>
.account{margin:5vh auto;max-width:960px;display:grid;grid-template-columns:1.1fr 1fr;overflow:hidden}
.poster{padding:38px;color:white;display:flex;flex-direction:column;justify-content:space-between;min-height:510px;background:linear-gradient(#0006,#0005,#0009),url(/stills/campus.jpg) center/cover}
.poster a{font-size:12px}.poster span{font-size:12px;letter-spacing:2px}.poster strong{font:600 42px/1.35 'STSong',serif}
form{align-content:center;padding:clamp(24px,5vw,62px)}
@media(max-width:700px){.account{margin:0 auto;grid-template-columns:1fr}.poster{min-height:156px;padding:20px}.poster strong{font-size:24px}}
</style>
