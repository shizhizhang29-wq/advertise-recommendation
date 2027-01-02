<script setup>
import { computed, ref, watch } from "vue";
import { member, logout, api, notify } from "../api/request";
import { money, cats, date } from "../catalog";
import { url } from "../router";
import { ChartNoAxesCombined, RefreshCw, LogOut } from "lucide-vue-next";
import Login from "../Login.vue";
import AdList from "../views/admin/AdList.vue";
import Editor from "../Editor.vue";
const d = ref(),
  tab = ref(""),
  products = ref(null);
const role = computed(() => member.value?.role),
  admin = computed(() => role.value === "admin");
const tabs = computed(() => [
  ...(admin.value
    ? ["广告管理", "会员管理", "兴趣档案"]
    : role.value === "publisher"
      ? ["广告位"]
      : ["广告管理"]),
  "结算流水",
]);
function rename(m) {
  const label = prompt("会员显示名称", m.label);
  if (label?.trim()) act("rename", { name: m.name, label });
}
async function load() {
  d.value = await api("dashboard", {}, true);
}
async function create() {
  const rows = await api("catalog", {}, true);
  if (!rows.length) return notify("商店暂无在售商品");
  products.value = rows;
}
async function act(action, body) {
  if (
    action === "profile" &&
    !body.category &&
    !confirm("确定清除此访客的兴趣向量？")
  )
    return;
  await api(admin.value && action === "pause" ? "review" : action, body, true);
  await load();
  notify("更改已保存");
}
watch(
  member,
  (m) => {
    if (m) {
      tab.value = tabs.value[0];
      load();
    } else d.value = null;
  },
  { immediate: true },
);
</script>
<template>
  <div class="hub">
    <div class="wrap">
      <header class="between">
        <a href="/" class="brand"
          ><ChartNoAxesCombined /> 经纬广告 <small>ATLAS ADS</small></a
        ><button v-if="member" @click="logout" class="row">
          {{ member.label }} · 退出 <LogOut :size="16" />
        </button>
      </header>
      <div v-if="!member" class="welcome">
        <div>
          <small>ATLAS　 /　 AD NETWORK</small>
          <h1>看见每一次<br />兴趣的流动。</h1>
          <p>从商品浏览到媒体曝光，追踪广告的匹配与结算。</p>
        </div>
        <Login />
      </div>
      <template v-else-if="d">
        <div class="between">
          <h1>{{ member.label }}</h1>
          <div class="row">
            <button class="pill" @click="load">
              <RefreshCw :size="15" /> 刷新</button
            ><button class="primary" v-if="role === 'merchant'" @click="create">
              ＋ 新建广告
            </button>
          </div>
        </div>
        <div class="stats grid">
          <div
            class="card"
            v-for="(label, k) in {
              views: '计费曝光',
              clicks: '计费点击',
              cost: role === 'publisher' ? '媒体收益' : '结算金额',
              ignored: '未扣费事件',
            }"
          >
            <small>{{ label }}</small>
            <h2>{{ k === "cost" ? money(d.totals[k]) : d.totals[k] }}</h2>
          </div>
        </div>
        <div class="navtabs">
          <button
            v-for="name in tabs"
            :class="{ active: name === tab }"
            @click="tab = name"
          >
            {{ name }}
          </button>
        </div>
        <AdList
          v-if="tab === '广告管理'"
          :data="d.ads"
          :admin="admin"
          @act="act"
        />
        <div v-if="tab === '会员管理'" class="card">
          <div class="record between" v-for="m in d.members">
            <b>{{ m.label }} · {{ m.name }}</b
            ><span>{{
              {
                admin: "管理员",
                merchant: "投放商",
                publisher: "广告位提供者",
              }[m.role]
            }}</span
            ><button v-if="m.role !== 'admin'" @click="rename(m)">
              修改名称</button
            ><button
              v-if="m.role !== 'admin'"
              class="pill"
              @click="act('member', { name: m.name })"
            >
              {{ m.enabled ? "停用" : "启用" }}
            </button>
          </div>
        </div>
        <div v-if="tab === '兴趣档案'" class="profiles grid">
          <div class="card" v-for="p in d.profiles">
            <b>访客 {{ p.visitor.slice(2, 8) }} · {{ p.views }} 次浏览</b>
            <p>{{ p.latest }}</p>
            <div v-for="(v, i) in JSON.parse(p.interest)" class="bar">
              {{ cats[i]
              }}<meter
                :value="v"
                :max="Math.max(...JSON.parse(p.interest))"
              ></meter
              >{{ v.toFixed(2) }}
            </div>
            <small>{{ date(p.updated) }}</small>
            <div class="row">
              <select
                @change="
                  act('profile', {
                    visitor: p.visitor,
                    category: $event.target.value,
                  });
                  $event.target.value = '';
                "
              >
                <option value="" disabled selected>校正兴趣</option>
                <option v-for="c in cats">{{ c }}</option></select
              ><button @click="act('profile', { visitor: p.visitor })">
                清空
              </button>
            </div>
          </div>
          <p v-if="!d.profiles.length">暂无浏览记录</p>
        </div>
        <div v-if="tab === '广告位'" class="card">
          <a :href="url(member.name)">前往我的媒体站 ↗</a>
          <div class="between record" v-for="s in d.slots">
            <b>{{ s.slot === "banner" ? "顶部横幅 Banner" : "信息流广告" }}</b
            ><span>{{ s.enabled ? "展示中" : "已关闭" }}</span
            ><button class="pill" @click="act('slot', { slot: s.slot })">
              {{ s.enabled ? "关闭" : "开启" }}
            </button>
          </div>
        </div>
        <div v-if="tab === '结算流水'" class="table card">
          <p>
            最近 100 条 · 曝光按 CPM ÷ 2000，点击按 CPC ÷
            2，同一访客对同一广告的同类事件 60 秒内只计费一次。
          </p>
          <table>
            <thead>
              <tr>
                <th>时间</th>
                <th>媒体 / 位置</th>
                <th>广告</th>
                <th>相似度</th>
                <th>eCPM</th>
                <th>事件</th>
                <th>费用</th>
                <th>结果</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="e in d.events">
                <td>{{ date(e.created) }}</td>
                <td>
                  {{ e.media === "news" ? "航线日报" : "小岛社区" }} /
                  {{ e.slot }}
                </td>
                <td>{{ e.title }}</td>
                <td>{{ e.similarity.toFixed(3) }}</td>
                <td>{{ e.ecpm.toFixed(2) }}</td>
                <td>{{ e.kind === "view" ? "曝光" : "点击" }}</td>
                <td>{{ money(e.fee) }}</td>
                <td>{{ e.reason }}</td>
              </tr>
            </tbody>
          </table>
          <p v-if="!d.events.length">尚无结算记录</p>
        </div>
        <Editor
          v-if="products"
          ad
          :products="products"
          :row="products[0]"
          @close="products = null"
          @done="
            products = null;
            load();
          "
        />
      </template>
    </div>
  </div>
</template>
