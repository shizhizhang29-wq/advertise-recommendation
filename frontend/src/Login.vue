<script setup>
import { ref } from "vue";
import { site } from "./router";
import { api, member } from "./api/request";
import { LockKeyhole } from "lucide-vue-next";
const origin = new URLSearchParams(location.search).get("login");
const publisher = ["news", "feed"].includes(origin) ? origin : null;
const name = ref(site === "shop" ? "shop" : publisher || "admin"),
  password = ref(""),
  loading = ref(false);
async function login() {
  loading.value = true;
  try {
    member.value = await api("login", {
      name: name.value,
      password: password.value,
    });
    sessionStorage.member = JSON.stringify(member.value);
  } finally {
    loading.value = false;
  }
}
</script>
<template>
  <form class="card login" @submit.prevent="login">
    <LockKeyhole />
    <h2>
      {{
        site === "shop"
          ? "商家登录"
          : publisher === "news"
            ? "航线日报 · 媒体登录"
            : publisher === "feed"
              ? "小岛社区 · 媒体登录"
              : "登录工作台"
      }}
    </h2>
    <label
      >会员账号<input v-model.trim="name" autocomplete="username" required
    /></label>
    <label
      >密码<input
        v-model="password"
        type="password"
        autocomplete="current-password"
        required
    /></label>
    <button class="primary" :disabled="loading">
      {{ loading ? "登录中…" : "登录" }}
    </button>
    <small v-if="site !== 'shop'"
      >管理员 admin · 投放商 shop · 媒体 news / feed</small
    >
  </form>
</template>
