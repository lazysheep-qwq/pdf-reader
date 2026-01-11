<!-- src/views/Home.vue -->
<template>
  <div class="app layout">
    <aside class="sidebar">
      <h2>论文分析&报告生成</h2>
      <nav>
        <button :class="{active: page==='upload'}" @click="page='upload'">文件上传</button>
        <button :class="{active: page==='tasks'}" @click="page='tasks'">任务列表</button>
        <button :class="{active: page==='preview'}" @click="page='preview'" :disabled="!selectedChat">报告预览</button>
        <button :class="{active: page==='editor'}" @click="page='editor'">报告编辑</button>
      </nav>
      <div class="user"> {{ username }} <button @click="logout">登出</button></div>
      <!-- 假设 sidebar 中 -->
      <div class="admin-entry" style="position:absolute; bottom:16px; left:16px; right:16px;">
        <input v-model="adminPasswordInput" placeholder="管理员密码" type="password" style="width:130px" />
        <button @click="tryAdminLogin">管理员模式</button>
        <span v-if="adminError" style="color:tomato;margin-left:6px">{{ adminError }}</span>
      </div>
    </aside>

    <main class="main">
      <UploadArea v-if="page==='upload'" @onUploaded="onUploaded" @onSelectPdf="onSelectPdf"/>
      <TasksView v-if="page==='tasks'" @openPreview="openPreview" @reportGenerated="onReportGenerated" @startChat="startChat"/>
      <ReportPreview v-if="page==='preview'" :selectedChat="selectedChat" />
      <ReportEditor v-if="page==='editor'" :selectedChat="selectedChat" />
    </main>
  </div>
</template>

<script>
import api from '../api'
import UploadArea from '../views/UploadArea.vue'
import TasksView from '../views/TasksView.vue'
import ReportPreview from '../views/ReportPreview.vue'
import ReportEditor from '../views/ReportEditor.vue'

export default {
  components: { UploadArea, TasksView, ReportPreview, ReportEditor },
  data(){ return { page:'upload', selectedPdf:null, selectedChat:null, adminPasswordInput: '', adminError: '' } },
  created(){ this.load() },
  computed:{
    username(){ return localStorage.getItem('USERNAME') || 'Guest' }
  },
  methods: {
    logout(){ localStorage.removeItem('TOKEN'); localStorage.removeItem('USERNAME'); this.$router.push('/login') },
    onUploaded(pdf){ this.selectedPdf = pdf; this.page = 'tasks' },
    onSelectPdf(pdf){ this.selectedPdf = pdf; this.page='tasks' },
    openPreview(chat){ this.selectedChat = chat; this.page='preview' },
    startChat(chat){ this.selectedChat = chat; this.page='editor' },
    onReportGenerated(chat){ this.selectedChat = chat; this.page='preview' },
    async tryAdminLogin() {
      this.adminError = ''
      if (!this.adminPasswordInput) { this.adminError = 'enter password'; return }
      try {
        const res = await api.admin.auth(this.adminPasswordInput)
        if (res.status === 200 && res.data?.ok) {
          // store password in memory (or localStorage if you want persistence)
          // for demo we use localStorage
          sessionStorage.setItem('ADMIN_PW', this.adminPasswordInput)
          // redirect to admin page
          this.$router.push('/admin')
        } else {
          this.adminError = res.data?.error || 'password false'
        }
      } catch (e) {
        this.adminError = e?.response?.data?.error || 'auth failed'
      }
    },
    load(){
      if(!localStorage.getItem('USERNAME')){ this.$router.push('/login') }
    }
  }
}
</script>

<style>
.layout{ display:flex; height:100vh }
.sidebar{ width:220px; background:#111827; color:#fff; padding:20px; box-sizing:border-box }
.sidebar nav button{ display:block; width:100%; margin:6px 0; padding:8px; border:none; background:transparent; color:inherit; text-align:left; cursor:pointer }
.sidebar nav button.active{ background:#374151 }
.main{ flex:1; padding:20px; overflow:auto }
</style>
