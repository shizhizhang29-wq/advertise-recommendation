export const cats = ["摄影", "音频", "运动", "咖啡", "户外", "腕表"];
export const images = [
  "camera",
  "headphones",
  "shoe",
  "beans",
  "pack",
  "watch",
];
export const pic = (k) => (k?.startsWith("https://") ? k : "/" + k + ".webp");
export const money = (n) =>
  "¥" +
  Number(n)
    .toFixed(6)
    .replace(/(\.\d{2}.*?)0+$/, "$1");
export const date = (s) =>
  new Date(s).toLocaleString("zh-CN", { hour12: false });
