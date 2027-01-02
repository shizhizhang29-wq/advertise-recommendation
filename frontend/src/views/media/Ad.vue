<script setup>
import { onMounted, onBeforeUnmount, ref } from "vue";
import { api, identity } from "../../api/request";
import { pic, money } from "../../catalog";
import { url } from "../../router";
import { ArrowUpRight } from "lucide-vue-next";
const props = defineProps(["slot"]),
  ad = ref(),
  box = ref(),
  status = ref("尚未曝光"),
  busy = ref(false);
let receipt, observer;
function view() {
  if (!receipt)
    receipt = api("event", { kind: "view", delivery: ad.value.delivery })
      .then((d) => (status.value = d.reason + " " + money(d.fee)))
      .catch((e) => {
        receipt = null;
        throw e;
      });
  return receipt;
}
async function click() {
  if (busy.value) return;
  busy.value = true;
  try {
    await view();
    await api("event", { kind: "click", delivery: ad.value.delivery });
    location.href = url("shop", "?p=" + ad.value.product);
  } finally {
    busy.value = false;
  }
}
onMounted(async () => {
  if (!identity.value.token) return;
  const data = await api("match", { slot: props.slot });
  if (!data.delivery) return;
  ad.value = data;
  observer = new IntersectionObserver(
    (entries) => {
      if (entries.some((e) => e.isIntersecting && e.intersectionRatio >= 0.5)) {
        observer.disconnect();
        view();
      }
    },
    { threshold: 0.5 },
  );
  if (box.value) observer.observe(box.value);
});
onBeforeUnmount(() => observer?.disconnect());
</script>
<template>
  <div ref="box">
    <aside v-if="ad" class="ad" :class="slot">
      <button class="promo" @click="click" :disabled="busy">
        <img :src="pic(ad.image)" />
        <div>
          <small>广告　/　原野商店</small>
          <h3>{{ ad.title }}</h3>
          <span>{{ ad.copy }}</span>
        </div>
        <ArrowUpRight />
      </button>
      <details>
        <summary>为什么看到这条广告？</summary>
        {{ ad.reason }} · 余弦相似度 {{ (+ad.similarity).toFixed(3) }} · eCPM
        ¥{{ (+ad.ecpm).toFixed(2) }} · 曝光{{ status }}
        <div class="bids">
          <b>本次入围 · 按 eCPM 排序</b>
          <div v-for="(bid, i) in ad.bids">
            {{ i + 1 }}. {{ bid.title }}　相似度
            {{ bid.similarity.toFixed(3) }}　预估点击率
            {{ (bid.ctr * 100).toFixed(2) }}%　¥{{ bid.ecpm.toFixed(2) }}
          </div>
        </div>
      </details>
    </aside>
  </div>
</template>
