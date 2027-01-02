import { defineConfig } from "vite";
import vue from "@vitejs/plugin-vue";
import { fileURLToPath } from "node:url";
export default defineConfig(({ mode }) => {
  const sites = {
    platform: "AdminLayout",
    shop: "ShopLayout",
    news: "MediaLayout",
    feed: "MediaLayout",
  };
  const site = sites[mode] ? mode : "shop";
  return {
    plugins: [vue()],
    resolve: {
      alias: {
        "@site": fileURLToPath(
          new URL("./src/layouts/" + sites[site] + ".vue", import.meta.url),
        ),
      },
    },
    define: { __SITE__: JSON.stringify(site) },
    build: { outDir: "dist/" + site },
    server: {
      port: 5173,
      proxy: {
        "/api": "http://127.0.0.1:" + (9410 + Object.keys(sites).indexOf(site)),
      },
    },
  };
});
