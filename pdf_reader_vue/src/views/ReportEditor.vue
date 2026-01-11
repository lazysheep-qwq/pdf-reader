<template>
  <div class="row">
    <div class="col" style="max-width:420px;">
      <h4>报告编辑</h4>
      <textarea v-model="prompt" rows="8" style="width:100%"></textarea>
      <div style="margin-top:8px">
        <button @click="applyEdit">提交修改 (LLM)</button>
      </div>
    </div>

    <div class="col">
      <h4>预览</h4>
      <div>
        <button @click="load">刷新</button>
      </div>
      <div v-html="html" style="margin-top:8px"></div>
    </div>
  </div>
</template>

<script>
import api from '../api'
import { marked } from 'marked'

export default {
  props:['selectedChat'],
  data(){ return { chatId:null, prompt:'', md:'', html:'' } },
  watch:{ selectedChat: { immediate:true, handler(val){ this.chatId = val?.chatId || val } } },
  methods:{
    async load(){
      if(!this.chatId) return
      try{ const res = await api.report.get(this.chatId); this.md = res.data.content || ''; this.html = marked.parse(this.md) }catch(e){ console.error(e) }
    },
    async applyEdit(){
      if(!this.chatId) { alert('select a chat'); return }
      try{
        const res = await api.report.edit(this.chatId, this.prompt)
        this.md = res.data.content || ''
        this.html = marked.parse(this.md)
      }catch(e){ alert('LLM edit failed: '+(e?.response?.data?.error||e.message)) }
    },
    saveLocal(){ /* no-op: file auto saved when saved by backend */ }
  },
  mounted(){ this.load() }
}
</script>
