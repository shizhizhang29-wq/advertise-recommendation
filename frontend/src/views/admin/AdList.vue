<script setup>
import { ref, computed } from "vue";
import { pic, money } from "../../catalog";
const props = defineProps(["data", "admin"]),
  emit = defineEmits(["act"]);
const filter = ref("全部"),
  ads = computed(() =>
    props.data.filter(
      (a) => filter.value === "全部" || filter.value === a.state,
    ),
  );
function review(a, state) {
  const note = state === "已拒绝" ? prompt("请填写拒绝原因") : "";
  if (state === "已拒绝" && !note) return;
  emit("act", "review", { id: a.id, state, note });
}
</script>
<template>
  <div class="tabs">
    <button
      v-for="f in ['全部', '待审核', '投放中', '已暂停', '已拒绝', '预算不足']"
      :class="{ chosen: filter === f }"
      @click="filter = f"
    >
      {{ f }}
    </button>
  </div>
  <div class="card table">
    <table>
      <thead>
        <tr>
          <th>广告 / 素材</th>
          <th>状态</th>
          <th>已用 / 预算</th>
          <th>CPM / CPC</th>
          <th>计费曝光 / 点击</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="a in ads">
          <td>
            <img :src="pic(a.image)" /><b>{{ a.title }}</b
            ><small>{{ a.copy }}</small>
          </td>
          <td>
            <span class="badge">{{ a.state }}</span
            ><small>{{ a.note }}</small>
          </td>
          <td>
            {{ money(a.spent) }} / {{ a.budget }}<br /><progress
              :value="a.spent"
              :max="a.budget"
            ></progress
            ><small v-if="a.warning" style="color: #b43e13"
              >预算已用 ≥ 80%</small
            >
          </td>
          <td>{{ a.cpm }} / {{ a.cpc }}</td>
          <td>{{ a.impressions }} / {{ a.clicks }}</td>
          <td>
            <template v-if="admin && a.state === '待审核'"
              ><button @click="review(a, '投放中')">通过</button
              ><button @click="review(a, '已拒绝')">拒绝</button></template
            >
            <button
              v-if="a.state === '投放中'"
              @click="emit('act', 'pause', { id: a.id, state: '已暂停' })"
            >
              暂停
            </button>
            <button
              v-if="admin && a.state === '已暂停'"
              @click="review(a, '投放中')"
            >
              恢复
            </button>
          </td>
        </tr>
      </tbody>
    </table>
    <p v-if="!ads.length">此状态下暂无广告</p>
  </div>
</template>
