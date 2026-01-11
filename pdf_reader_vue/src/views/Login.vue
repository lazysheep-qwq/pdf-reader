<template>
  <div class="auth-page">
    <div class="card">
      <h2 class="title">登录</h2>

      <div class="form">
        <label class="label">用户名</label>
        <input v-model="username" class="input" placeholder="请输入用户名" />

        <label class="label">密码</label>
        <div class="pwd-row">
          <input :type="showPwd ? 'text' : 'password'" v-model="password" class="input" placeholder="请输入密码" />
          <button class="link-btn" @click="showPwd = !showPwd">{{ showPwd ? '隐藏' : '显示' }}</button>
        </div>

        <div v-if="err" class="err">{{ err }}</div>

        <button class="btn primary" @click="login" :disabled="loading">
          <span v-if="loading">登录中…</span>
          <span v-else>登录</span>
        </button>

        <div class="foot">
          还没有账号？
          <router-link to="/register" class="link">去注册</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import api from '../api'

export default {
  name: 'Login',
  data() {
    return {
      username: '',
      password: '',
      showPwd: false,
      err: '',
      loading: false
    }
  },
  methods: {
    async login() {
      this.err = ''
      if (!this.username || !this.password) {
        this.err = '用户名和密码不能为空'
        return
      }
      this.loading = true
      try {
        const res = await api.auth.login(this.username, this.password)
        // adapt to your backend response shape:
        const token = res.data?.token || res.data?.accessToken || res.data?.tokenValue || ''
        if (token) {
          localStorage.setItem('TOKEN', token)
          localStorage.setItem('USERNAME', this.username)
          // if backend returns uid, you may store USER_UID too
          if (res.data?.uid) localStorage.setItem('USER_UID', String(res.data.uid))
          this.$router.push('/')
        } else {
          // if backend responds with 200 but no token, show message
          this.err = res.data?.error || '登录失败'
        }
      } catch (e) {
        console.error('login error', e)
        this.err = e?.response?.data?.error || e?.message || '网络或服务器错误'
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
/* page layout */
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0ea5e9 0%, #2595eb 50%, #0ea5e9 100%);
  padding: 24px;
  box-sizing: border-box;
}

/* white card */
.card {
  width: 420px;
  max-width: calc(100vw - 40px);
  background: #ffffff;
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 10px 30px rgba(2,6,23,0.35);
  color: #0b1220;
}

/* title */
.title {
  margin: 0 0 18px 0;
  font-size: 22px;
  text-align: center;
  color: #0f1724;
}

/* form */
.form { display:flex; flex-direction:column; gap:10px; }
.label { font-size:13px; color:#334155; margin-top:6px; }
.input {
  height:40px;
  padding:8px 12px;
  border-radius:8px;
  border:1px solid rgba(15,23,36,0.08);
  background: #fff;
  outline:none;
  font-size:14px;
}
.input:focus { box-shadow:0 4px 14px rgba(37,99,235,0.12); border-color:#2563eb; }

.pwd-row { display:flex; gap:8px; align-items:center; }
.link-btn {
  border:none;
  background:transparent;
  color:#2563eb;
  cursor:pointer;
  font-weight:600;
  padding:6px 8px;
  border-radius:8px;
}

/* error */
.err { color:#ef4444; font-size:13px; margin-top:6px; }

/* buttons */
.btn {
  margin-top:8px;
  height:44px;
  border-radius:10px;
  border:none;
  cursor:pointer;
  font-weight:700;
  font-size:15px;
}
.btn.primary {
  background: linear-gradient(180deg,#2563eb,#1e40af);
  color: #fff;
  box-shadow: 0 8px 20px rgba(37,99,235,0.18);
}
.btn[disabled] { opacity:0.65; cursor:not-allowed; transform:none; }

/* footer text */
.foot { margin-top:10px; font-size:13px; color:#475569; text-align:center; }
.link { color:#2563eb; font-weight:700; margin-left:6px; text-decoration:none; }
.link:hover { text-decoration:underline; }
</style>