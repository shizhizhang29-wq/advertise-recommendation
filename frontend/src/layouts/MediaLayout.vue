<script setup>
import MediaHome from "../views/media/MediaHome.vue";
import { site, names } from "../router";
import { Newspaper, Waves } from "lucide-vue-next";
</script>
<template>
  <div :class="site">
    <div class="wrap">
      <header class="between">
        <a class="brand" href="/"
          ><component :is="site === 'news' ? Newspaper : Waves" :size="30" />{{
            names[site]
          }}</a
        ><span
          >{{ site === "news" ? "HORIZON DAILY" : "ISLAND SOCIAL" }}　 /　
          {{ new Date().toLocaleDateString("zh-CN") }}</span
        >
      </header>
      <MediaHome />
    </div>
  </div>
</template>
