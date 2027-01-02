<script setup>
import { reactive, ref } from "vue";
import { cats, pic, images } from "./catalog";
import { api, notify } from "./api/request";
import { site } from "./router";
import { X } from "lucide-vue-next";
const props = defineProps(["row", "ad", "products"]),
  emit = defineEmits(["close", "done"]);
const form = reactive({
  category: cats[0],
  image: "camera",
  budget: 100,
  cpm: 28,
  cpc: 1.2,
  ...props.row,
  copy: props.row?.description || props.row?.copy || "",
});
const busy = ref(false);
function select(e) {
  const p = props.products.find((p) => p.id == e.target.value);
  Object.assign(form, p, { copy: p.description });
}
async function submit() {
  busy.value = true;
  try {
    await api(props.ad ? "submit" : "save", form, true);
    notify(props.ad ? "广告已提交，等待管理员审核" : "商品已保存");
    emit("done");
  } finally {
    busy.value = false;
  }
}
</script>
<template>
  <div class="veil" @click.self="emit('close')">
    <form class="card editor" @submit.prevent="submit">
      <div class="between">
        <h2>{{ ad ? "提交广告" : form.id ? "编辑商品" : "发布商品" }}</h2>
        <button type="button" @click="emit('close')"><X /></button>
      </div>
      <label v-if="products"
        >关联商品<select :value="form.id" @change="select">
          <option v-for="p in products" :value="p.id">{{ p.title }}</option>
        </select></label
      >
      <label
        >{{ ad ? "广告标题" : "商品名称"
        }}<input required v-model="form.title" maxlength="48"
      /></label>
      <label v-if="ad"
        >广告文案<textarea
          required
          v-model="form.copy"
          maxlength="220"
        ></textarea>
      </label>
      <label v-else
        >商品简介<textarea
          required
          v-model="form.description"
          maxlength="220"
        ></textarea>
      </label>
      <div v-if="!ad" class="row">
        <label
          >分类<select v-model="form.category">
            <option v-for="c in cats">{{ c }}</option>
          </select></label
        >
        <label
          >售价（元）<input
            type="number"
            step=".01"
            min=".01"
            v-model="form.price"
            required
        /></label>
      </div>
      <label
        >素材 · 点选或填写 HTTPS 图片地址<input
          v-model.trim="form.image"
          required
      /></label>
      <div class="swatches">
        <button
          type="button"
          v-for="k in images"
          :class="{ chosen: k === form.image }"
          @click="form.image = k"
        >
          <img :src="pic(k)" />
        </button>
      </div>
      <div class="row" v-if="ad">
        <label
          v-for="(label, k) in { budget: '预算 ¥', cpm: 'CPM ¥', cpc: 'CPC ¥' }"
          >{{ label
          }}<input
            type="number"
            step=".01"
            min=".01"
            max="1000000"
            v-model="form[k]"
            required
        /></label>
      </div>
      <small v-if="ad"
        >每次有效曝光 ¥{{ +(form.cpm / 2000).toFixed(6) }} · 每次有效点击 ¥{{
          form.cpc / 2
        }}</small
      >
      <button class="primary" :disabled="busy">
        {{ ad ? "提交审核" : "保存商品" }}
      </button>
    </form>
  </div>
</template>
