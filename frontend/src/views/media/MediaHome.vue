<script setup>
import { ref, onMounted } from "vue";
import { api } from "../../api/request";
import { site } from "../../router";
import { pic } from "../../catalog";
import Ad from "./Ad.vue";
import { Heart, ArrowRight } from "lucide-vue-next";
const list = ref([]),
  opened = ref(null),
  news = site === "news",
  liked = ref([]);
async function read() {
  list.value = await api("list");
}
async function like(p) {
  await api("like", { id: p.id });
  liked.value.push(p.id);
  read();
}
onMounted(read);
</script>
<template>
  <div class="media-body">
    <div>
      <div class="between">
        <h2>{{ news ? "今日要闻" : "岛上动态" }}</h2>
        <small>{{ news ? "本地编辑部 · 模拟报道" : "发现生活里的小事" }}</small>
      </div>
      <Ad slot="banner" />
      <template v-for="(p, i) in list" :key="p.id">
        <article :class="{ lead: i === 0 && news }">
          <button v-if="news" @click="opened = p" class="story">
            <img :src="pic(p.image)" />
            <div>
              <small>{{ p.section }}　 /　 {{ p.author }}</small>
              <h2>{{ p.title }}</h2>
              <p>
                {{
                  p.body
                    .replaceAll(String.fromCharCode(92) + "n", " ")
                    .slice(0, 55)
                }}…
              </p>
              <b>阅读全文 <ArrowRight :size="15" /></b>
            </div>
          </button>
          <template v-else
            ><div class="row">
              <i>{{ p.author[0] }}</i
              ><b>{{ p.author }}</b
              ><small># {{ p.section }}</small>
            </div>
            <h3>{{ p.title }}</h3>
            <p>{{ p.body }}</p>
            <img :src="pic(p.image)" /><button class="row" @click="like(p)">
              <Heart
                :size="18"
                :fill="liked.includes(p.id) ? 'coral' : 'none'"
              />
              {{ p.total }}
            </button></template
          >
        </article>
        <Ad v-if="!i" slot="stream" />
      </template>
    </div>
    <section class="side card">
      <b>{{ news ? "阅读排行" : "热门话题" }}</b
      ><button v-for="(p, i) in list" @click="opened = p">
        <strong>0{{ i + 1 }}</strong
        >{{ news ? p.title : "# " + p.section }}
      </button>
    </section>
  </div>
  <div class="veil" v-if="opened" @click.self="opened = null">
    <section class="card editor">
      <button @click="opened = null">← 返回</button>
      <h2>{{ opened.title }}</h2>
      <small>{{ opened.author }}　 /　 {{ opened.section }}</small
      ><img
        :src="pic(opened.image)"
        style="width: 100%; max-height: 300px; object-fit: cover"
      />
      <p style="white-space: pre-line">
        {{
          opened.body.replaceAll(
            String.fromCharCode(92) + "n",
            String.fromCharCode(10),
          )
        }}
      </p>
    </section>
  </div>
</template>
