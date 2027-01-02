<script setup>
import { onMounted, ref } from "vue";
import { api, identity } from "../../api/request";
import { url } from "../../router";
import { pic, cats } from "../../catalog";
const props = defineProps(["p"]),
  weights = ref([]);
onMounted(async () => {
  if (props.p && identity.value.token)
    weights.value = JSON.parse(
      (await api("browse", { id: props.p.id })).interest,
    );
});
</script>
<template>
  <a href="/">← 返回全部商品</a>
  <section class="detail" v-if="p">
    <img :src="pic(p.image)" />
    <div>
      <small>FIELD GOODS　 /　 {{ p.category }}</small>
      <h1>{{ p.title }}</h1>
      <p>{{ p.description }}</p>
      <h2>¥ {{ p.price }}</h2>
      <div class="card" v-if="identity.token">
        <b>{{ weights.length ? "浏览已同步 · 我的兴趣" : "同步兴趣中…" }}</b>
        <div v-for="(val, i) in weights" class="bar">
          {{ cats[i] }}<meter :value="val" :max="Math.max(...weights)"></meter
          >{{ val.toFixed(2) }}
        </div>
        <p>去媒体站看看，这次会推荐什么？</p>
        <div class="row">
          <a
            class="primary"
            target="_blank"
            rel="noopener noreferrer"
            :href="url('news')"
            >航线日报 ↗</a
          ><a
            class="pill"
            target="_blank"
            rel="noopener noreferrer"
            :href="url('feed')"
            >小岛社区 ↗</a
          >
        </div>
      </div>
    </div>
  </section>
  <h2 v-else>商品暂不可用</h2>
</template>
