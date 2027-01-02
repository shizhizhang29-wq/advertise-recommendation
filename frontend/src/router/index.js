export const site = __SITE__;
export const names = {
  platform: "经纬广告",
  shop: "原野商店",
  news: "航线日报",
  feed: "小岛社区",
};
export const sites = ["platform", "shop", "news", "feed"];
const base = Number(
  import.meta.env.VITE_BASE_PORT ||
    (location.port >= 9440 && location.port <= 9443 ? 9440 : 9410),
);
export const origins = sites.map(
  (_, i) => location.protocol + "//" + location.hostname + ":" + (base + i),
);
export const url = (s, path = "") => origins[sites.indexOf(s)] + "/" + path;
