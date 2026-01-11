<template>
  <div>
    <h3>报告预览</h3>
    <div v-if="!chatId">请先在任务列表中进行报告生成</div>
    <div v-else>
      <div style="margin-bottom:8px">
        <button @click="load">刷新</button>
        <button @click="download">下载报告</button>
      </div>
      <div v-html="html"></div>
    </div>
  </div>
</template>

<script>
import api from '../api'
import { marked } from 'marked'

export default {
  props:['selectedChat','selectedPdf','selectedChat'],
  data(){ return { chatId:null, md:'', html:'' } },
  watch:{ selectedChat: { immediate:true, handler(val){ if(val) this.chatId = val.chatId || val } } },
  methods:{
    async load(){
      if(!this.chatId) return
      try{
        const res = await api.report.get(this.chatId)
        this.md = res.data.content || ''
        this.html = marked.parse(this.md)
      }catch(e){ alert('load failed: '+(e?.response?.data?.error||e.message)) }
    },
    async download(){
        if(!this.chatId) return
        const base = import.meta.env.VITE_API_BASE_URL || 'http://10.19.178.27:8080'
        const url = `${base}/api/report/download/${this.chatId}`
    // 打开后端地址，强制浏览器向后端请求（不会触发前端路由）
        window.open(url, '_blank')
    }
  },
  mounted(){ if(this.chatId) this.load() }
}
</script>
