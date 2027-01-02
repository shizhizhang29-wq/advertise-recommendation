import { createApp } from "vue";
import App from "./App.vue";
import "./style.css";
import { identify } from "./api/request";
import { origins, site } from "./router";
if (site === "platform" && location.search === "?identity") {
  window.addEventListener("message", async (e) => {
    if (
      !origins.includes(e.origin) ||
      e.source !== parent ||
      !["get", "new"].includes(e.data)
    )
      return;
    try {
      const id = await identify(e.data === "new");
      e.source.postMessage({ identity: id }, e.origin);
    } catch {
      e.source.postMessage({ error: true }, e.origin);
    }
  });
} else createApp(App).mount("#app");
