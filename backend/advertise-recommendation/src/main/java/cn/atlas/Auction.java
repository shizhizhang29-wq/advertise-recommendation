package cn.atlas;

import static cn.atlas.Api.require;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "SITE", havingValue = "platform")
class Auction {

  final JdbcTemplate db;

  Auction(JdbcTemplate db) {
    this.db = db;
  }

  Map<String, Object> match(String v, String media, String slot) {
    if (
      !Boolean.TRUE.equals(
        db.queryForObject(
          "select exists(select from slots where media=? and slot=? and enabled)",
          Boolean.class,
          media,
          slot
        )
      )
    ) return Map.of();
    // 精确余弦召回。保留与最佳分相差 0.12 以内的相关广告；无匹配时冷启动。
    var rows = db.queryForList(
      """
      with candidates as (
       select a.id,a.product,a.title,a.copy,a.image,a.category,
        coalesce(1-(embedding <=> p.interest),0) as similarity,
        (clicks+2.0)/(impressions+100.0) ctr, 0.5*cpm+500*cpc*(clicks+2.0)/(impressions+100.0) as ecpm
       from ads a join members m on m.name=a.owner_name and m.enabled
       left join profiles p on p.visitor=?
       where state='投放中' and budget-spent>=cpm/2000
      ), ranked as (select *,max(similarity) over() best from candidates)
      select * from ranked where best<0.25 or similarity>=greatest(0.25,best-0.12)
      order by ecpm desc,similarity desc,id limit 5
      """,
      v
    );
    if (rows.isEmpty()) return Map.of();
    var r = rows.get(0);
    r.put(
      "bids",
      rows
        .stream()
        .map(x ->
          Map.of(
            "title",
            x.get("title"),
            "similarity",
            x.get("similarity"),
            "ecpm",
            x.get("ecpm"),
            "ctr",
            x.get("ctr")
          )
        )
        .toList()
    );
    UUID ticket = UUID.randomUUID();
    String reason =
      ((Number) r.remove("best")).doubleValue() < 0.25
        ? "冷启动 · 收益优先"
        : "兴趣匹配 · 竞价胜出";
    db.update(
      "insert into deliveries(id,visitor,media,slot,ad,similarity,ecpm,reason) values(?,?,?,?,?,?,?,?)",
      ticket,
      v,
      media,
      slot,
      r.get("id"),
      r.get("similarity"),
      r.get("ecpm"),
      reason
    );
    r.put("delivery", ticket);
    r.put("reason", reason);
    return r;
  }

  Map<String, Object> bill(String v, String media, UUID ticket, String kind) {
    boolean view = kind.equals("view");
    require(view || kind.equals("click"), "不支持的事件");
    // 同一广告按行串行化，锁后重新检查去重、预算，全部和流水在一次事务内提交。
    var row = db.queryForMap(
      """
       select a.* from deliveries d join ads a on d.ad=a.id
       where d.id=? and d.visitor=? and d.media=? and d.created>now()-interval '30 minutes'
       for update of a
      """,
      ticket,
      v,
      media
    );
    var ad = row.get("id");
    if (
      db.queryForObject(
        "select exists(select from events where delivery=? and kind=?)",
        Boolean.class,
        ticket,
        kind
      )
    ) return Map.of("fee", 0, "reason", "重复回执");
    if (!view) require(
      db.queryForObject(
        "select exists(select from events where delivery=? and kind='view')",
        Boolean.class,
        ticket
      ),
      "需要先上报曝光"
    );
    boolean duplicate = db.queryForObject(
      "select exists(select from events where visitor=? and ad=? and kind=? and fee>0 and created>clock_timestamp()-interval '60 seconds')",
      Boolean.class,
      v,
      ad,
      kind
    );
    BigDecimal fee = ((BigDecimal) row.get(view ? "cpm" : "cpc")).divide(
      BigDecimal.valueOf(view ? 2000 : 2)
    );
    BigDecimal left = ((BigDecimal) row.get("budget")).subtract(
      (BigDecimal) row.get("spent")
    );
    String reason = duplicate
      ? "60 秒去重"
      : !"投放中".equals(row.get("state"))
        ? "已停投"
        : fee.compareTo(left) > 0
          ? "剩余预算不足"
          : "已结算";
    if (!reason.equals("已结算")) fee = BigDecimal.ZERO;
    if (fee.signum() > 0) db.update(
      "update ads set spent=spent+?,impressions=impressions+?,clicks=clicks+?,state=case when budget-spent-?<cpm/2000 then '预算不足' else state end where id=?",
      fee,
      view ? 1 : 0,
      view ? 0 : 1,
      fee,
      ad
    );
    db.update(
      "insert into events(delivery,visitor,media,ad,kind,fee,reason) values(?,?,?,?,?,?,?)",
      ticket,
      v,
      media,
      ad,
      kind,
      fee,
      reason
    );
    return Map.of("fee", fee, "reason", reason);
  }
}
