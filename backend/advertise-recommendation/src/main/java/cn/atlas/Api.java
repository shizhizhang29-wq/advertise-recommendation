package cn.atlas;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
class Api {

  final JdbcTemplate db;
  final Environment env;
  final Platform platform;
  final String site;
  final RestClient client;

  Api(JdbcTemplate db, Environment env, Optional<Platform> platform) {
    this.db = db;
    this.env = env;
    this.platform = platform.orElse(null);
    site = env.getRequiredProperty("SITE");
    client = RestClient.create(env.getProperty("HUB", "http://127.0.0.1:9410"));
  }

  static void require(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  static String field(Map<String, Object> b, String key, int max) {
    String v = Objects.toString(b.get(key), "").trim();
    require(!v.isEmpty() && v.length() <= max, key + " 为空或过长");
    return v;
  }

  static int id(Map<String, Object> b) {
    return Integer.parseInt(field(b, "id", 9));
  }

  static BigDecimal money(Map<String, Object> b, String key) {
    BigDecimal x = new BigDecimal(field(b, key, 12)).stripTrailingZeros();
    require(
      x.signum() > 0 && x.scale() <= 2 && x.doubleValue() <= 1000000,
      "金额必须大于 0，最多两位小数、上限一百万"
    );
    return x;
  }

  Map<String, Object> relay(
    String action,
    Map<String, Object> b,
    String token
  ) {
    return client
      .post()
      .uri("/api/" + action)
      .header("X-Site", site)
      .header("X-Key", env.getRequiredProperty("SITE_KEY"))
      .header("X-Session", token)
      .body(b)
      .retrieve()
      .body(Map.class);
  }

  @GetMapping(value = "/", produces = "text/html;charset=UTF-8")
  public org.springframework.core.io.Resource index() {
    return new org.springframework.core.io.FileSystemResource(
      "frontend/dist/" + site + "/index.html"
    );
  }

  @PostMapping("/api/{action}")
  Object route(
    @PathVariable String action,
    @RequestBody Map<String, Object> b,
    @RequestHeader(value = "X-Session", defaultValue = "") String t,
    @RequestHeader(value = "X-Site", defaultValue = "") String source,
    @RequestHeader(value = "X-Key", defaultValue = "") String key
  ) {
    if (platform != null) return platform.handle(action, b, t, source, key);
    if (action.equals("guest")) return relay(action, Map.of(), "");
    if (site.equals("shop")) return shop(action, b, t);
    return media(action, b, t);
  }

  Object shop(String action, Map<String, Object> b, String t) {
    if (action.equals("list")) return db.queryForList(
      "select * from products where active order by id"
    );
    if (action.equals("login")) return relay("login", b, "");
    if (action.equals("browse")) {
      var row = db.queryForMap(
        "select * from products where active and id=?",
        id(b)
      );
      var r = relay("browse", row, t);
      db.update(
        "insert into history(visitor,product) values(?,?)",
        r.get("visitor"),
        id(b)
      );
      return r;
    }
    var me = relay("me", Map.of(), t);
    require("shop".equals(me.get("name")), "请使用商家账号");
    if (action.equals("manage")) return db.queryForList(
      "select p.*,(select count(*) from history where product=p.id) views from products p order by id desc"
    );
    if (action.equals("save")) {
      String title = field(b, "title", 48),
        desc = field(b, "description", 220),
        cat = field(b, "category", 10),
        image = field(b, "image", 400);
      Interests.validate(cat, image);
      if (b.get("id") == null) db.update(
        "insert into products(title,description,category,image,price) values(?,?,?,?,?)",
        title,
        desc,
        cat,
        image,
        money(b, "price")
      );
      else db.update(
        "update products set title=?,description=?,category=?,image=?,price=? where id=?",
        title,
        desc,
        cat,
        image,
        money(b, "price"),
        id(b)
      );
      return Map.of();
    }
    if (action.equals("toggle")) {
      boolean active = db.queryForObject(
        "update products set active=not active where id=? returning active",
        Boolean.class,
        id(b)
      );
      if (!active) relay("withdraw", b, t);
      return Map.of("active", active);
    }
    if (action.equals("submit")) {
      var row = db.queryForMap(
        "select * from products where active and id=?",
        id(b)
      );
      b.put("category", row.get("category"));
      return relay("submit", b, t);
    }
    throw new IllegalArgumentException();
  }

  Object media(String action, Map<String, Object> b, String t) {
    if (action.equals("list")) return db.queryForList(
      "select s.*,s.likes+(select count(*) from reactions where story=s.id) total from stories s order by id"
    );
    if (action.equals("like")) {
      var visitor = relay("me", Map.of(), t).get("visitor");
      db.update(
        "insert into reactions values(?,?) on conflict do nothing",
        visitor,
        id(b)
      );
      return Map.of();
    }
    require(Set.of("match", "event").contains(action), "无效请求");
    var r = relay(action, b, t);
    if (action.equals("event")) db.update(
      "insert into receipts(delivery,kind,fee) values(?::uuid,?,?) on conflict do nothing",
      b.get("delivery"),
      b.get("kind"),
      r.get("fee")
    );
    return r;
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<?> err(Exception e) {
    if (
      e instanceof RestClientResponseException r
    ) return ResponseEntity.status(r.getStatusCode())
      .contentType(MediaType.APPLICATION_JSON)
      .body(r.getResponseBodyAsByteArray());
    int code = 400;
    String message = "输入无效或记录不存在";
    if (e instanceof ResponseStatusException r) {
      code = r.getStatusCode().value();
      message = r.getReason();
    } else if (e instanceof ResourceAccessException) {
      code = 503;
      message = "广告平台暂时无法连接";
    } else if (
      !(
        e instanceof IllegalArgumentException ||
        e instanceof org.springframework.dao.EmptyResultDataAccessException
      )
    ) {
      e.printStackTrace();
      code = 500;
      message = "请求处理失败";
    }
    return ResponseEntity.status(code).body(Map.of("error", message));
  }
}
