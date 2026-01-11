<!-- src/views/UploadArea.vue -->
<template>
  <div class="card">
    <h3>文件上传</h3>
    <input type="file" ref="files" @change="onFilesChange" accept="application/pdf" multiple />
    <div style="margin-top:8px">
      <!-- input v-model="folder" placeholder="parent folder (optional)" / -->
      <button @click="upload" :disabled="!filesList.length">上传 {{ filesList.length }} 个文件</button>
    </div>
    <div v-if="msg" style="margin-top:8px">{{ msg }}</div>
    <hr/>
  </div>


</template>

<script>
import api from '../api'
export default {
  data(){ return { filesList: [], folder:'', msg:'', pdfs: [] } },
  async created(){ await this.load() },
  methods:{
    onFilesChange(e){ this.filesList = Array.from(e.target.files) },
    async upload(){
      if(!this.filesList.length) return;
      try{
        const fd = new FormData();
        for(const f of this.filesList) fd.append('files', f); // 后端接受 'files' 数组
        if(this.folder) fd.append('parentFolderName', this.folder);
        const uid = localStorage.getItem('USER_UID') || '1'
        fd.append('uid' ,String(uid))

        const res = await api.pdf.upload(fd); // returns array of saved Pdfs
        this.msg = 'Uploaded ' + (Array.isArray(res.data) ? res.data.length : 1) + ' files';
        this.filesList = [];
        this.$refs.files.value = null;
        await this.load(); // 主动刷新列表
      } catch(e) {
        console.error('upload error', e);
        // 如果后端返回 json 错误，显示出来；否则显示通用错误
        this.msg = e?.response?.data?.error || e.message || 'Network error';
      }
    },
    async load(){
      try{
        const res = await api.pdf.list();
        this.pdfs = Array.isArray(res.data) ? res.data : (res.data?.data || []);
      }catch(e){
        console.error('load pdf list failed', e);
        this.pdfs = [];
      }
    }

  }
}
</script>

<style scoped>
.btn { display:inline-flex; align-items:center; gap:8px; padding:8px 12px; border-radius:10px; border:none; cursor:pointer; font-weight:600; background:linear-gradient(180deg,#2563eb,#1e40af); color:#fff; }
.btn.secondary { background: transparent; border: 1px solid rgba(255,255,255,0.06); color:#1776f3; }
</style>
