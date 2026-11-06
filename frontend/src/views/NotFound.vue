<template>
  <div class="wrap">
    <h1>404</h1>
    <p>页面不存在，或者你没有权限访问该页面。</p>
    <router-link to="/" class="btn">返回首页</router-link>
  </div>
</template>

<script setup></script>

<style scoped>
.wrap {
  min-height: 70vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}
h1 {
  font-size: 56px;
  color: #2f7d4f;
  margin: 0;
}
p {
  color: #8a94a6;
  font-size: 14px;
  margin: 10px 0 20px;
}
.btn {
  background: #2f7d4f;
  color: #fff;
  padding: 9px 22px;
  border-radius: 6px;
  text-decoration: none;
  font-size: 14px;
}
</style>
