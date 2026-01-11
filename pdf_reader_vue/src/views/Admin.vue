<template>
  <div class="admin-page container">
    <div class="card row" style="align-items:center; justify-content:space-between;">
      <div>
        <h2>管理员页面</h2>
        <div class="muted">查看所有用户及其上传论文（可删除用户或其任务）。</div>
      </div>
      <div>
        <button class="btn secondary" @click="backHome">返回主页</button>
        <button class="btn" @click="reload" :disabled="loading">刷新列表</button>
      </div>
    </div>

    <div v-if="error" class="card">
      <div style="color:tomato">{{ error }}</div>
    </div>

    <div v-if="users.length === 0 && !loading" class="card">
      <div>无用户。</div>
    </div>

    <div v-if="loading" class="card">
      <div class="muted">正在加载用户与任务…</div>
    </div>

    <div v-for="u in users" :key="u.uid" class="card">
      <div class="row" style="align-items:center;">
        <div>
          <div style="font-weight:700">{{ u.username }} <small class="muted">#{{ u.uid }}</small></div>
          <div class="muted">Papers: {{ u.pdfCount || 0 }}</div>
        </div>

        <div class="right" style="display:flex; gap:8px;">
          <button class="btn secondary" @click="toggleExpand(u.uid)">{{ expanded[u.uid] ? '收起' : '展开' }}</button>

          <button
            class="btn"
            @click="deleteAllUserTasks(u.uid)"
            :disabled="deletingUser[u.uid]"
          >
            <span v-if="deletingUser[u.uid]">删除中…</span>
            <span v-else>删除该用户所有任务</span>
          </button>

          <button
            class="btn ghost"
            style="color:#f87171"
            @click="deleteUser(u.uid, u.username)"
            :disabled="deletingAccount[u.uid]"
          >
            <span v-if="deletingAccount[u.uid]">删除用户中…</span>
            <span v-else>删除用户</span>
          </button>
        </div>
      </div>

      <div v-if="expanded[u.uid]" style="margin-top:12px">
        <table class="table">
          <thead><tr><th>论文</th><th>上传时间</th><th>状态</th><th>操作</th></tr></thead>
          <tbody>
            <tr v-for="p in u.pdfs" :key="p.pdfId">
              <td style="max-width:480px; overflow:hidden; text-overflow:ellipsis;">{{ p.name }}</td>
              <td class="muted">{{ formatDate(p.uploadTime) }}</td>
              <td>
                <span v-if="p.taskState === 'done' || p.taskState === '已生成'" class="badge success">已完成</span>
                <span v-else-if="p.taskState === 'failed'" class="badge error">失败</span>
                <span v-else class="badge info">{{ p.taskState || '—' }}</span>
              </td>
              <td>

                <button
                  class="btn ghost"
                  style="color:#f87171"
                  @click="deleteSinglePdf(p.pdfId)"
                  :disabled="deletingPdf[p.pdfId]"
                >
                  <span v-if="deletingPdf[p.pdfId]">删除中…</span>
                  <span v-else>删除</span>
                </button>
              </td>
            </tr>
          </tbody>
        </table>

        <div class="helper" style="margin-top:8px">注：删除操作会级联删除相关的任务与文件（若后端实现了级联）。</div>
      </div>
    </div>
  </div>
</template>

<script>
import api from '../api'

export default {
  data() {
    return {
      users: [],
      expanded: {},
      deletingUser: {},     // track deleting all tasks for a user
      deletingAccount: {},  // track deleting user account
      deletingPdf: {},      // track deleting single pdf
      error: '',
      loading: false
    }
  },
  created() {
    this.load()
  },
  methods: {
    async load() {
      this.error = ''
      this.loading = true
      try {
        const pw = sessionStorage.getItem('ADMIN_PW') || localStorage.getItem('ADMIN_PW') || ''
        const res = await api.admin.listUsersWithTasks(pw)
        if (res.status === 200) {
          // expect res.data = [ { uid, username, pdfCount, pdfs: [...] }, ... ]
          this.users = Array.isArray(res.data) ? res.data : (res.data?.data || [])
        } else {
          this.error = res.data?.error || '获取用户列表失败'
          if (res.status === 401) {
            sessionStorage.removeItem('ADMIN_PW'); localStorage.removeItem('ADMIN_PW')
            this.$router.push('/')
          }
        }
      } catch (e) {
        console.error('admin load error', e)
        if (e?.response?.status === 401) {
          sessionStorage.removeItem('ADMIN_PW'); localStorage.removeItem('ADMIN_PW')
          this.$router.push('/')
          return
        }
        this.error = e?.response?.data?.error || e?.message || '网络或服务器错误'
      } finally {
        this.loading = false
      }
    },

    formatDate(d) {
      return d ? new Date(d).toLocaleString() : ''
    },

    toggleExpand(uid) {
      // toggle expanded state
      if (this.$set) {
        this.$set(this.expanded, uid, !this.expanded[uid])
      } else {
        this.expanded[uid] = !this.expanded[uid]
      }
    },

    previewPdf(p) {
      // 如果你有预览逻辑（例如 emit 或路由切换），替换下面这一行
      // 这里示例：跳回主页并带 query 触发预览
      this.$router.push({ path: '/', query: { previewPdfId: p.pdfId } })
    },

    async deleteSinglePdf(pdfId) {
      if (!confirm('确定删除该论文？此操作会同时删除相关任务及文件（若后端实现）。')) return
      try {
        this.$set ? this.$set(this.deletingPdf, pdfId, true) : (this.deletingPdf[pdfId] = true)
        const res = await api.pdf.delete(pdfId)
        if (res.status === 200) {
          // reload user list
          await this.load()
        } else {
          alert('删除失败：' + JSON.stringify(res.data))
        }
      } catch (e) {
        console.error('delete pdf error', e)
        alert('删除失败：' + (e?.response?.data?.error || e?.message))
      } finally {
        this.$set ? this.$set(this.deletingPdf, pdfId, false) : (this.deletingPdf[pdfId] = false)
      }
    },

    async deleteAllUserTasks(uid) {
      if (!confirm('确定删除该用户所有论文与相关任务？此操作不可恢复。')) return
      try {
        this.$set ? this.$set(this.deletingUser, uid, true) : (this.deletingUser[uid] = true)
        const pw = sessionStorage.getItem('ADMIN_PW') || localStorage.getItem('ADMIN_PW') || ''
        const res = await api.admin.deleteUserTasks(uid, pw)
        if (res.status === 200 && res.data?.ok) {
          await this.load()
        } else {
          alert('批量删除未成功：' + JSON.stringify(res.data))
        }
      } catch (e) {
        console.error('delete user tasks error', e)
        alert('操作失败：' + (e?.response?.data?.error || e?.message))
      } finally {
        this.$set ? this.$set(this.deletingUser, uid, false) : (this.deletingUser[uid] = false)
      }
    },

    async deleteUser(uid, username) {
      if (!confirm('删除用户 ' + username + '？此操作会删除账户，且会删除其所有任务及文件。')) return
      try {
        this.$set ? this.$set(this.deletingAccount, uid, true) : (this.deletingAccount[uid] = true)
        const pw = sessionStorage.getItem('ADMIN_PW') || localStorage.getItem('ADMIN_PW') || ''
        const res = await api.admin.deleteUser(uid, pw)
        await api.admin.deleteUserTasks(uid, pw)
        if (res.status === 200 && res.data?.ok) {
          this.users = this.users.filter(u => u.uid !== uid)
          if (username == localStorage.getItem('USERNAME')) { localStorage.removeItem('TOKEN'); localStorage.removeItem('USERNAME');  }
        } else {
          alert('删除用户失败：' + JSON.stringify(res.data))
        }
      } catch (e) {
        console.error('delete user error', e)
        alert('删除失败：' + (e?.response?.data?.error || e?.message))
      } finally {
        this.$set ? this.$set(this.deletingAccount, uid, false) : (this.deletingAccount[uid] = false)
      }
    },

    backHome() {
      // 清除 admin 登录凭证，返回主页
      sessionStorage.removeItem('ADMIN_PW')
      localStorage.removeItem('ADMIN_PW')
      this.$router.push('/')
    },

    reload() {
      this.load()
    }
  }
}
</script>

<style scoped>
.admin-page { padding: 20px }
.muted { color: #9aa4b2; font-size: 13px; }
.helper { color: #9aa4b2; font-size: 12px; margin-top:8px; }
.card { background: linear-gradient(180deg, rgba(255,255,255,0.02), rgba(255,255,255,0.015)); border-radius: 12px; padding: 14px; margin-bottom: 12px; }
.row { display:flex; gap:12px; align-items:center; }
.right { margin-left:auto; display:flex; gap:8px; align-items:center; }
.table { width:100%; border-collapse: collapse; }
.table th, .table td { text-align:left; padding:10px 8px; border-bottom:1px solid rgba(255,255,255,0.03); }
.btn { display:inline-flex; align-items:center; gap:8px; padding:8px 12px; border-radius:10px; border:none; cursor:pointer; font-weight:600; background:linear-gradient(180deg,#2563eb,#1e40af); color:#fff; }
.btn.secondary { background: transparent; border: 1px solid rgba(255,255,255,0.06); color:#1776f3; }
.btn.ghost { background: transparent; border: none; color:#f87171; }
.badge { display:inline-block; padding:4px 8px; border-radius:999px; font-size:12px; font-weight:700; }
.badge.info { background: rgba(37,99,235,0.14); color: #207def; }
.badge.success { background: rgba(39, 255, 107, 0.12); color: #31f777; }
.badge.error { background: rgba(239,68,68,0.12); color: #fecaca; }
.helper { font-size:12px; color:#9aa4b2; }
</style>