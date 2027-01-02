<script setup>
import { onMounted, ref } from "vue";
import { names, site, url } from "./router";
import { toast, identity, identify, member } from "./api/request";
import Site from "@site";
import { Orbit, RefreshCw, ArrowUpRight, LogIn } from "lucide-vue-next";
const others = ["shop", "news", "feed", "platform"].filter((k) => k !== site);
const loginUrl =
  site === "shop"
    ? "?manage"
    : site === "platform"
      ? "?login=admin"
      : url("platform", "?login=" + site);
const error = ref("");
document.title = names[site] + " · Atlas";
async function init(fresh = false) {
  try {
    identity.value = await identify(fresh);
    if (fresh) location.assign("/");
  } catch (e) {
    error.value = e.message;
  }
}
onMounted(() => init());
window.addEventListener("pageshow", async (e) => {
  if (e.persisted) location.reload();
});
</script>
<template>
  <div class="suite">
    <nav class="wrap">
      <b><Orbit :size="17" /> ATLAS</b>
      <a class="active" href="./" aria-current="page">{{ names[site] }}</a>
      <button
        v-if="identity.visitor"
        @click="init(true)"
        title="生成全新的访客身份"
      >
        <RefreshCw :size="13" /> 换访客 · {{ identity.visitor.slice(2, 8) }}
      </button>
      <a class="login-link" :href="loginUrl"
        ><LogIn :size="15" />{{ member ? "工作台" : "登录" }}</a
      >
    </nav>
  </div>
  <div v-if="error" class="wrap">{{ error }} <a href="/">重试</a></div>
  <Site v-if="identity.token || error" />
  <div v-else class="wrap pad">正在连接访客服务…</div>
  <footer class="atlas-foot">
    <div class="wrap">
      <div class="foot-brand">
        <b><Orbit :size="36" /> ATLAS</b><small>{{ names[site] }}</small>
      </div>
      <nav aria-label="其他产品">
        <span>其他产品</span>
        <a
          v-for="k in others"
          :key="k"
          :href="url(k)"
          target="_blank"
          rel="noopener noreferrer"
          >{{ names[k] }} <ArrowUpRight :size="14"
        /></a>
      </nav>
    </div>
  </footer>
  <div class="toast" v-if="toast">{{ toast }}</div>
</template>
