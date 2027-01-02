<script setup>
import { computed, ref } from "vue";
import { ArrowUpRight, ArrowRight, Search } from "lucide-vue-next";
import { cats, pic } from "../../catalog";
const props = defineProps(["rows"]),
  category = ref("全部"),
  q = ref("");
const items = computed(() =>
  props.rows.filter(
    (p) =>
      (category.value === "全部" || p.category === category.value) &&
      (p.title + p.description).includes(q.value.trim()),
  ),
);
</script>
<template>
  <section class="hero">
    <small>FIELD NOTES　 /　 VOL. 01</small>
    <h1>向山野，借一天。</h1>
    <p>从城市到山林，挑一件陪你出发的好物。</p>
    <a
      :href="
        '?p=' + (rows.find((p) => p.category === '户外')?.id || rows[0]?.id)
      "
      class="pill"
      >探索户外装备 <ArrowRight :size="17"
    /></a>
  </section>
  <div class="between shelf">
    <h2>
      精选好物 <sup>{{ items.length }}</sup>
    </h2>
    <label class="search"
      ><Search :size="17" /><input
        type="search"
        v-model="q"
        placeholder="搜索商品"
    /></label>
  </div>
  <div class="tabs">
    <button
      v-for="c in ['全部', ...cats]"
      @click="category = c"
      :class="{ chosen: c === category }"
    >
      {{ c }}
    </button>
  </div>
  <div class="grid goods">
    <a v-for="p in items" :href="'?p=' + p.id"
      ><div class="photo">
        <img :src="pic(p.image)" :alt="p.title" /><i
          ><ArrowUpRight :size="19"
        /></i>
      </div>
      <small>{{ p.category }}</small>
      <div class="between">
        <b>{{ p.title }}</b
        ><strong>¥{{ p.price }}</strong>
      </div></a
    >
  </div>
  <p v-if="!items.length">没有匹配的商品，试试其他关键词。</p>
</template>
