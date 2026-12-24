<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../api'
import { setUser, notify } from '../store'
const mode=ref('login'), loading=ref(false), error=ref('')
const form=ref({username:'demo',password:'123456',name:'',college:'计算机学院',studentNo:''})
const router=useRouter(), route=useRoute()
async function submit(){
  error.value=''; loading.value=true
  try { const {data}=await api.post(`/auth/${mode.value}`,form.value); setUser(data); notify(mode.value==='login'?'登录成功':'注册成功'); router.push(data.role==='ADMIN'?'/admin':(route.query.redirect||'/')) }
  catch(e){error.value=e.message}finally{loading.value=false}
}
</script>

<template>
  <section class="auth-page">
    <div class="auth-copy"><p class="eyebrow">WELCOME</p><h1>把校园生活<br/>装进自己的日程</h1><p>报名状态跨页面同步，刷新后仍可恢复。活动与个人资料均由后端持久化保存。</p><ul><li>搜索与多条件筛选</li><li>报名、取消与个人计划</li><li>最近浏览与兴趣推荐</li></ul></div>
    <form v-reveal class="auth-form" @submit.prevent="submit">
      <div class="tabs"><button type="button" :class="{active:mode==='login'}" @click="mode='login'">登录</button><button type="button" :class="{active:mode==='register'}" @click="mode='register'">注册</button></div>
      <h2>{{ mode==='login'?'欢迎回来':'创建校园账号' }}</h2>
      <label>用户名<input v-model.trim="form.username" required minlength="3" maxlength="40" /></label>
      <label>密码<input v-model="form.password" type="password" required minlength="6" maxlength="60" /></label>
      <template v-if="mode==='register'"><label>姓名<input v-model.trim="form.name" required maxlength="40" /></label><label>学院<input v-model.trim="form.college" maxlength="80" /></label><label>学号<input v-model.trim="form.studentNo" maxlength="40" /></label></template>
      <p v-if="error" class="form-error">{{ error }}</p>
      <button class="button wide" :disabled="loading">{{ loading?'请稍候...':(mode==='login'?'登录':'注册并登录') }}</button>
      <p class="demo-tip">学生：demo / 123456<br/>管理员：admin / aDMIN@123456<br/>注册的新账号为学生身份</p>
    </form>
  </section>
</template>

