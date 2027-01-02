<script setup>
import { ref, onMounted } from "vue";
import { api, member, logout } from "../api/request";
import { pic, money } from "../catalog";
import { Mountain, Store, ArrowLeft } from "lucide-vue-next";
import ProductList from "../views/shop/ProductList.vue";
import ProductDetail from "../views/shop/ProductDetail.vue";
import Editor from "../Editor.vue";
import Login from "../Login.vue";
const rows = ref([]),
  edit = ref(),
  id = new URLSearchParams(location.search).get("p");
const manage = location.search === "?manage";
async function load() {
  edit.value = null;
  if (manage && !member.value) return;
  rows.value = await api(manage ? "manage" : "list", {}, manage);
}
async function toggle(p) {
  await api("toggle", { id: p.id }, true);
  load();
}
onMounted(load);
</script>
<template>
  <div class="shop wrap">
    <header class="between">
      <a class="brand" href="/"
        ><Mountain :size="33" stroke-width="2.5" /> 原野商店
        <small>FIELD GOODS</small></a
      >
      <div class="row">
        <button v-if="manage && member" @click="logout">退出</button
        ><a
          class="pill"
          v-if="manage || member"
          :href="manage ? '/' : '?manage'"
          ><component :is="manage ? ArrowLeft : Store" :size="16" />{{
            manage ? "回到商店" : "商家管理"
          }}</a
        >
      </div>
    </header>
    <template v-if="manage">
      <Login v-if="!member" @vue:unmounted="load" />
      <template v-else
        ><div class="between">
          <h1>商品管理</h1>
          <button class="primary" @click="edit = { row: {} }">
            ＋ 发布商品
          </button>
        </div>
        <div class="card table">
          <table>
            <thead>
              <tr>
                <th>商品</th>
                <th>分类</th>
                <th>售价</th>
                <th>浏览</th>
                <th>状态</th>
                <th>管理</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in rows">
                <td><img :src="pic(p.image)" />{{ p.title }}</td>
                <td>{{ p.category }}</td>
                <td>{{ money(p.price) }}</td>
                <td>{{ p.views }}</td>
                <td>{{ p.active ? "在售" : "已下架" }}</td>
                <td>
                  <button @click="edit = { row: p }">编辑</button
                  ><button @click="toggle(p)">
                    {{ p.active ? "下架" : "上架" }}</button
                  ><button v-if="p.active" @click="edit = { row: p, ad: true }">
                    创建广告
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div></template
      >
      <Editor v-if="edit" v-bind="edit" @close="edit = null" @done="load" />
    </template>
    <ProductDetail
      v-else-if="id && rows.length"
      :p="rows.find((p) => p.id == id)"
    />
    <ProductList v-else-if="!id" :rows="rows" />
  </div>
</template>
