-- 在 pgAdmin 的 atlas_platform 数据库中运行。只读，不会扣费。
SELECT current_database(), extname, extversion FROM pg_extension WHERE extname='vector';

-- 用最近浏览的访客复算下一次投放，配置相同但点击率可以随时间变化
WITH recent AS (
 SELECT * FROM profiles ORDER BY updated DESC LIMIT 1
), candidates AS (
 SELECT left(p.visitor,8) AS visitor,p.latest,p.interest,a.title,a.category,a.embedding,
  1-(a.embedding <=> p.interest) AS similarity,
  (a.clicks+2.0)/(a.impressions+100.0) AS ctr,
  a.cpm/2+500*a.cpc*(a.clicks+2.0)/(a.impressions+100.0) AS ecpm
 FROM ads a JOIN members m ON m.name=a.owner_name CROSS JOIN recent p
 WHERE m.enabled AND a.state='投放中' AND a.budget-a.spent>=a.cpm/2000
), ranked AS (SELECT *,max(similarity) OVER() best FROM candidates)
SELECT * FROM ranked WHERE best<0.25 OR similarity>=greatest(0.25,best-0.12)
ORDER BY ecpm DESC,similarity DESC;

-- 正常时以下对账结果应为空
SELECT a.id,a.spent,coalesce(sum(e.fee),0) AS ledger_total FROM ads a
LEFT JOIN events e ON e.ad=a.id GROUP BY a.id
HAVING a.spent<>coalesce(sum(e.fee),0) OR a.spent>a.budget;
