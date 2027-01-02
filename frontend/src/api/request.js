import { ref } from "vue";
import { site, origins } from "../router";
export const identity = ref({}),
  member = ref(JSON.parse(sessionStorage.member || "null")),
  toast = ref("");
let timer;
export function notify(s) {
  toast.value = s;
  clearTimeout(timer);
  timer = setTimeout(() => (toast.value = ""), 3500);
}
export async function api(action, body = {}, operator = false) {
  const token = operator ? member.value?.token : identity.value.token;
  let r;
  try {
    r = await fetch("/api/" + action, {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Session": token || "" },
      body: JSON.stringify(body),
      signal: AbortSignal.timeout(10000),
    });
  } catch {
    notify("暂时无法访问服务，请检查连接");
    throw Error("offline");
  }
  const d = await r.json();
  if (!r.ok) {
    if (operator && [401, 403].includes(r.status)) logout();
    notify(d.error || "请求未完成");
    throw Error(d.error);
  }
  return d;
}
export function logout() {
  member.value = null;
  sessionStorage.removeItem("member");
}
export async function identify(fresh = false) {
  const get = async () => {
    let id = JSON.parse(localStorage.atlasVisitor || "null");
    if (fresh || !id || id.until < Date.now()) {
      id = { ...(await api("guest")), until: Date.now() + 23 * 3600000 };
      localStorage.atlasVisitor = JSON.stringify(id);
    }
    return id;
  };
  if (site === "platform")
    return navigator.locks ? navigator.locks.request("visitor", get) : get();
  return new Promise((resolve, reject) => {
    const el = document.createElement("iframe");
    el.hidden = true;
    function done(v) {
      clearTimeout(wait);
      window.removeEventListener("message", recv);
      el.remove();
      v ? resolve(v) : reject(Error("访客服务未连接，请检查平台是否启动"));
    }
    function recv(e) {
      if (e.source === el.contentWindow && e.origin === origins[0])
        done(e.data.identity);
    }
    const wait = setTimeout(() => done(), 4500);
    window.addEventListener("message", recv);
    el.onload = () =>
      el.contentWindow.postMessage(fresh ? "new" : "get", origins[0]);
    el.src = origins[0] + "/?identity";
    document.body.append(el);
  });
}
