<template>
  <div class="auth-page">
    <div class="card">
      <h2 class="title">注册</h2>

      <div class="form">
        <label class="label">用户名</label>
        <input v-model="username" class="input" placeholder="请输入用户名" />

        <label class="label">密码</label>
        <div class="pwd-row">
          <input :type="showPwd ? 'text' : 'password'" v-model="password" class="input" placeholder="请输入至少 6 位密码" />
          <button class="link-btn" @click="showPwd = !showPwd">{{ showPwd ? '隐藏' : '显示' }}</button>
        </div>

        <div v-if="msg" class="msg">{{ msg }}</div>
        <div v-if="err" class="err">{{ err }}</div>

        <button class="btn primary" @click="register" :disabled="loading">
          <span v-if="loading">注册中…</span>
          <span v-else>注册</span>
        </button>

        <div class="foot">
          已有账号？
          <router-link to="/login" class="link">去登录</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import api from '../api'

export default {
  name: 'Register',
  data() {
    return {
      username: '',
      password: '',
      showPwd: false,
      msg: '',
      err: '',
      loading: false
    }
  },
  methods: {
    async register() {
      this.err = ''
      this.msg = ''
      if (!this.username || !this.password) {
        this.err = '用户名和密码不能为空'
        return
      }
      if (this.password.length < 6) {
        this.err = '密码至少 6 位'
        return
      }
      this.loading = true
      try {
        const res = await api.auth.register(this.username, this.password)
        // 假定后端返回 200 表示注册成功
        if (res.status === 200) {
          this.msg = '注册成功，请登录'
          // 自动跳转到登录页，保留提示
          setTimeout(() => { this.$router.push('/login') }, 900)
        } else {
          this.err = res.data?.error || '注册失败'
        }
      } catch (e) {
        console.error('register error', e)
        this.err = e?.response?.data?.error || e?.message || '网络或服务器错误'
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
/* reuse same styles as Login.vue for consistent look */
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0ea5e9 0%, #2595eb 50%, #0ea5e9 100%);
  padding: 24px;
  box-sizing: border-box;
}
.card {
  width: 420px;
  max-width: calc(100vw - 40px);
  background: #ffffff;
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 10px 30px rgba(2,6,23,0.35);
  color: #0b1220;
}
.title { margin: 0 0 18px 0; font-size: 22px; text-align: center; color: #0f1724; }
.form { display:flex; flex-direction:column; gap:10px; }
.label { font-size:13px; color:#334155; margin-top:6px; }
.input { height:40px; padding:8px 12px; border-radius:8px; border:1px solid rgba(15,23,36,0.08); background: #fff; outline:none; font-size:14px; }
.input:focus { box-shadow:0 4px 14px rgba(37,99,235,0.12); border-color:#2563eb; }
.pwd-row { display:flex; gap:8px; align-items:center; }
.link-btn { border:none; background:transparent; color:#2563eb; cursor:pointer; font-weight:600; padding:6px 8px; border-radius:8px; }
.msg { color:#059669; font-size:13px; }
.err { color:#ef4444; font-size:13px; margin-top:6px; }
.btn { margin-top:8px; height:44px; border-radius:10px; border:none; cursor:pointer; font-weight:700; font-size:15px; }
.btn.primary { background: linear-gradient(180deg,#2563eb,#1e40af); color: #fff; box-shadow: 0 8px 20px rgba(37,99,235,0.18); }
.foot { margin-top:10px; font-size:13px; color:#475569; text-align:center; }
.link { color:#2563eb; font-weight:700; margin-left:6px; text-decoration:none; }
.link:hover { text-decoration:underline; }
</style>