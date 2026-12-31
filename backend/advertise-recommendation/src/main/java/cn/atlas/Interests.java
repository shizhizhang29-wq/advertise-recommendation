package cn.atlas;

import static cn.atlas.Api.require;

import java.util.*;

/** 六维可解释文本向量。类别提供先验，词典提供跨类别信号。 */
class Interests {

  static final List<String> categories = List.of(
    "摄影",
    "音频",
    "运动",
    "咖啡",
    "户外",
    "腕表"
  );
  static final String[] words = {
    "相机 镜头 微单 胶片 摄影 人像 快门",
    "耳机 音响 音乐 降噪 音频 监听",
    "运动 跑鞋 训练 跑步 健身 篮球",
    "咖啡 手冲 烘焙 拿铁 浓缩",
    "户外 背包 露营 登山 徒步 帐篷",
    "腕表 手表 表盘 指针 机械表",
  };

  static void validate(String cat, String img) {
    require(categories.contains(cat), "未知类别");
    require(
      img.matches("(camera|headphones|beans|shoe|watch|pack)2?") ||
        img.matches("https://[^\\s]+"),
      "使用内置素材或 HTTPS 图片地址"
    );
  }

  static String encode(String cat, String text) {
    double[] v = new double[6];
    double norm = 0;
    for (int i = 0; i < 6; i++) {
      v[i] = categories.get(i).equals(cat) ? 3 : 0;
      for (String word : words[i].split(" ")) if (text.contains(word)) v[i]++;
      norm += v[i] * v[i];
    }
    for (int i = 0; i < 6; i++) v[i] /= Math.sqrt(norm);
    return Arrays.toString(v);
  }
}
