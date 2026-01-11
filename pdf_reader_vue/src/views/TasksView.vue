<template>
  <div>
    <h3>任务列表</h3>
    <table style="width:100%;border-collapse:collapse">
      <thead><tr><th>论文名称</th><th>上传时间</th><th>状态</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="t in tasks" :key="t.pdfId">
          <th>{{ t.name }}</th>
          <th>{{ formatDate(t.uploadTime) }}</th>
          <th>{{ t.status || t.taskState || '—' }}</th>
          <th>
            <button class="btn" @click="previewPdf(t)">报告预览</button>
            <button class="btn" @click="generateMarkdown(t)">markdown生成</button>
            <button class="btn" @click="generateReport(t)" :disabled="t.chatId && t.taskState==='已生成'">报告生成</button>
            <button class="btn ghost" @click="deletePdf(t)" style="color:red">删除</button>
          </th>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script>
import api from '../api'
export default {
  data(){ return { tasks: [] } },
  created(){ this.load() },
  methods:{
    async load(){ 
      try{ 
        const uid = localStorage.getItem('USER_UID') || '1'
        const res = await api.tasks.list(uid); 
        this.tasks = res.data 
      }catch(e){ 
        console.error(e) 
      }
    },
    formatDate(d){ return d ? new Date(d).toLocaleString() : '' },
    previewPdf(t){ this.$emit('openPreview', { pdfId: t.pdfId, chatId: t.chatId }) },
    async generateMarkdown(t){
      try{ await api.pdf.generateMarkdown(t.pdfId); alert('已完成markdown生成'); this.load() }catch(e){ alert('err: '+ (e?.response?.data?.error||e.message)) }
    },
    async generateReport(t){
      try{
        // create chat session if none
        let chatId = t.chatId
        if(!chatId){
          const res = await api.chat.createSession(t.pdfId, "Report: "+t.name)
          chatId = res.data.chat_id || res.data.chatId || res.data.id
        }
        // trigger report generation
        await api.report.generate(chatId)
        alert('已完成报告生成')
        this.load()
        this.$emit('reportGenerated', { chatId })
      }catch(e){ alert('err: '+(e?.response?.data?.error||e.message)) }
    },
    async deletePdf(t){
      if(!confirm('Delete '+t.name+'?')) return
      try{ await api.pdf.delete(t.pdfId); this.load() }catch(e){ alert('删除失败: '+(e?.response?.data?.error||e.message)) }
    }
  }
}
</script>


<style scoped>
.btn { display:inline-flex; align-items:center; gap:8px; padding:8px 12px; border-radius:10px; border:none; cursor:pointer; font-weight:600; background:linear-gradient(180deg,#2563eb,#1e40af); color:#fff; }
.btn.secondary { background: transparent; border: 1px solid rgba(255,255,255,0.06); color:#1776f3; }
.btn.ghost { background: transparent; border: none; color:#f87171; }
</style>