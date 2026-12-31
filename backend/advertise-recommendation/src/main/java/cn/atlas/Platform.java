package cn.atlas;

import static cn.atlas.Api.*;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@ConditionalOnProperty(name = "SITE", havingValue = "platform")
public class Platform {

  final JdbcTemplate db;
  final SecretKey signing;
  final Environment env;
  final Auction auction;

  Platform(JdbcTemplate db, Environment env, Auction auction) {
    this.db = db;
    this.env = env;
    this.auction = auction;
    signing = Keys.hmacShaKeyFor(
      env.getRequiredProperty("JWT_SECRET").getBytes(StandardCharsets.UTF_8)
    );
  }

  String issue(String sub) {
    return Jwts.builder()
      .subject(sub)
      .issuer("atlas")
      .expiration(new Date(System.currentTimeMillis() + 86400000L))
      .signWith(signing)
      .compact();
  }

  String verify(String token) {
    try {
      return Jwts.parser()
        .verifyWith(signing)
        .requireIssuer("atlas")
        .build()
        .parseSignedClaims(token)
        .getPayload()
        .getSubject();
    } catch (Exception e) {
      throw new ResponseStatusException(
        HttpStatus.UNAUTHORIZED,
        "请重新登录或切换访客"
      );
    }
  }

  Map<String, Object> member(String name) {
    var rows = db.queryForList(
      "select name,role,label from members where name=? and enabled",
      name
    );
    if (rows.isEmpty()) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "会员已停用或不存在"
    );
    return rows.get(0);
  }

  @Transactional
  public Object handle(
    String a,
    Map<String, Object> b,
    String t,
    String source,
    String key
  ) {
    if (!source.isBlank()) {
      require(
        Set.of("shop", "news", "feed").contains(source) &&
          env.getRequiredProperty("KEY_" + source.toUpperCase()).equals(key),
        "站点认证失败"
      );
      member(source);
    }
    if (a.equals("guest")) {
      String v = "v-" + UUID.randomUUID();
      return Map.of("visitor", v, "token", issue(v));
    }
    if (a.equals("login")) {
      String n = field(b, "name", 30);
      require(
        db.queryForObject(
          "select exists(select from members where name=? and password=crypt(?,password))",
          Boolean.class,
          n,
          field(b, "password", 64)
        ),
        "账号或密码错误"
      );
      var m = member(n);
      require(source.isEmpty() || source.equals(n), "请使用对应站点的会员账号");
      m.put("token", issue(n));
      return m;
    }
    String user = verify(t);
    if (user.startsWith("v-")) {
      if (a.equals("me")) return Map.of("visitor", user);
      if (a.equals("browse") && source.equals("shop")) {
        String title = field(b, "title", 48),
          category = field(b, "category", 10);
        String vec = Interests.encode(
          category,
          title + field(b, "description", 220)
        );
        db.update(
          """
          insert into profiles(visitor,interest,latest) values(?,?::vector,?)
          on conflict(visitor) do update set
          interest=profiles.interest * array_fill((0.55*exp(-greatest(0,extract(epoch from now()-profiles.updated))/86400))::real,array[6])::vector + excluded.interest,
          latest=excluded.latest,views=profiles.views+1,updated=now()
          """,
          user,
          vec,
          title
        );
        return Map.of(
          "visitor",
          user,
          "interest",
          db.queryForObject(
            "select interest::text from profiles where visitor=?",
            String.class,
            user
          )
        );
      }
      require(source.equals("news") || source.equals("feed"), "仅限媒体站");
      if (a.equals("match")) return auction.match(
        user,
        source,
        field(b, "slot", 12)
      );
      if (a.equals("event")) return auction.bill(
        user,
        source,
        UUID.fromString(field(b, "delivery", 36)),
        field(b, "kind", 8)
      );
      throw new IllegalArgumentException();
    }
    var m = member(user);
    String role = (String) m.get("role");
    if (a.equals("me")) return m;
    if (a.equals("dashboard")) return dashboard(user, role);
    if (role.equals("admin")) {
      switch (a) {
        case "review" -> {
          String state = field(b, "state", 10);
          if (state.equals("投放中")) {
            int product = db.queryForObject(
              "select product from ads where id=?",
              Integer.class,
              id(b)
            );
            require(
              Arrays.stream(catalog()).anyMatch(p ->
                p.get("id").equals(product)
              ),
              "关联商品已下架"
            );
          }
          require(
            Set.of("投放中", "已拒绝", "已暂停").contains(state),
            "状态不合法"
          );
          String note = state.equals("已拒绝") ? field(b, "note", 120) : "";
          require(
            db.update(
              "update ads set state=?,note=? where id=? and state not in ('预算不足','已拒绝') and (state='待审核' or ? in ('投放中','已暂停'))",
              state,
              note,
              id(b),
              state
            ) == 1,
            "无法审核"
          );
        }
        case "rename" -> require(
          db.update(
            "update members set label=? where name=? and role<>'admin'",
            field(b, "label", 32),
            field(b, "name", 30)
          ) == 1,
          "无法修改"
        );
        case "member" -> require(
          db.update(
            "update members set enabled=not enabled where role<>'admin' and name=?",
            field(b, "name", 30)
          ) == 1,
          "无法更改该会员"
        );
        case "profile" -> {
          String v = field(b, "visitor", 48);
          if (b.get("category") == null) db.update(
            "delete from profiles where visitor=?",
            v
          );
          else {
            String cat = field(b, "category", 10);
            require(Interests.categories.contains(cat), "无效兴趣");
            db.update(
              "update profiles set interest=?::vector,latest=?,updated=now() where visitor=?",
              Interests.encode(cat, ""),
              "人工校正 · " + cat,
              v
            );
          }
        }
        default -> throw new IllegalArgumentException();
      }
      return Map.of();
    }
    if (role.equals("publisher") && a.equals("slot")) {
      db.update(
        "update slots set enabled=not enabled where media=? and slot=?",
        user,
        field(b, "slot", 12)
      );
      return Map.of();
    }
    require(role.equals("merchant"), "此账号无操作权限");
    if (a.equals("catalog") || a.equals("submit")) {
      var products = catalog();
      if (a.equals("catalog")) return products;
      var product = Arrays.stream(products)
        .filter(p -> p.get("id").equals(id(b)))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException());
      b.put("category", product.get("category"));
    }
    if (a.equals("submit")) {
      String title = field(b, "title", 48),
        copy = field(b, "copy", 220),
        category = field(b, "category", 12),
        image = field(b, "image", 400);
      Interests.validate(category, image);
      var budget = money(b, "budget");
      var cpm = money(b, "cpm");
      var cpc = money(b, "cpc");
      require(
        budget.doubleValue() >= cpm.doubleValue() / 2000,
        "预算无法覆盖首次曝光"
      );
      db.update(
        "insert into ads(owner_name,product,title,copy,image,category,embedding,budget,cpm,cpc) values(?,?,?,?,?,?,?::vector,?,?,?)",
        user,
        id(b),
        title,
        copy,
        image,
        category,
        Interests.encode(category, title + copy),
        budget,
        cpm,
        cpc
      );
    } else if (a.equals("pause")) db.update(
      "update ads set state='已暂停' where id=? and owner_name=? and state='投放中'",
      id(b),
      user
    );
    else if (a.equals("withdraw") && source.equals("shop")) db.update(
      "update ads set state='已暂停' where product=? and owner_name=? and state='投放中'",
      id(b),
      user
    );
    else throw new IllegalArgumentException();
    return Map.of();
  }

  Map[] catalog() {
    return org.springframework.web.client.RestClient.create(
      env.getProperty("SHOP_URL", "http://127.0.0.1:9411")
    )
      .post()
      .uri("/api/list")
      .body(Map.of())
      .retrieve()
      .body(Map[].class);
  }

  Object dashboard(String user, String role) {
    var out = new HashMap<String, Object>();
    boolean admin = role.equals("admin"),
      publisher = role.equals("publisher");
    if (admin) {
      out.put(
        "members",
        db.queryForList(
          "select name,role,label,enabled from members order by name"
        )
      );
      out.put(
        "profiles",
        db.queryForList(
          "select visitor,interest::text,views,latest,updated from profiles order by updated desc limit 200"
        )
      );
    }
    if (publisher) out.put(
      "slots",
      db.queryForList("select * from slots where media=?", user)
    );
    else out.put(
      "ads",
      db.queryForList(
        "select id,owner_name,product,title,copy,image,category,budget,spent,cpm,cpc,impressions,clicks,state,note,spent>=budget*0.8 warning from ads where ? or owner_name=? order by id desc",
        admin,
        user
      )
    );
    String scope = admin ? "true" : publisher ? "e.media=?" : "a.owner_name=?";
    Object[] params = admin ? new Object[0] : new Object[] { user };
    String join =
      " from events e join ads a on a.id=e.ad join deliveries d on d.id=e.delivery where " +
      scope;
    out.put(
      "totals",
      db.queryForMap(
        "select count(*) filter(where e.kind='view' and e.fee>0) views,count(*) filter(where e.kind='click' and e.fee>0) clicks,coalesce(sum(e.fee),0) cost,count(*) filter(where e.fee=0) ignored" +
          join,
        params
      )
    );
    out.put(
      "events",
      db.queryForList(
        "select a.title,e.media,e.created,e.kind,e.fee,e.reason,d.slot,d.similarity,d.ecpm" +
          join +
          " order by e.id desc limit 100",
        params
      )
    );
    return out;
  }
}
