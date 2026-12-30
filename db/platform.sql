CREATE TABLE members (
 name text PRIMARY KEY, label text NOT NULL, role text NOT NULL CHECK(role IN ('admin','merchant','publisher')),
 password text NOT NULL, enabled boolean NOT NULL DEFAULT true
);
CREATE TABLE profiles (
 visitor text PRIMARY KEY, interest vector(6) NOT NULL, views int DEFAULT 1,
 latest text NOT NULL, updated timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE ads (
 id serial PRIMARY KEY, owner_name text REFERENCES members(name), product int NOT NULL,
 title text NOT NULL, copy text NOT NULL, image text NOT NULL, category text NOT NULL, embedding vector(6) NOT NULL,
 budget numeric(14,6) NOT NULL CHECK(budget>0), spent numeric(14,6) NOT NULL DEFAULT 0 CHECK(spent>=0 AND spent<=budget),
 cpm numeric(10,2) NOT NULL CHECK(cpm>0), cpc numeric(10,2) NOT NULL CHECK(cpc>0),
 impressions int DEFAULT 0, clicks int DEFAULT 0, state text DEFAULT '待审核' CHECK(state IN ('待审核','投放中','已拒绝','已暂停','预算不足')),
 note text DEFAULT '', created timestamptz DEFAULT now()
);
CREATE INDEX ads_cos ON ads USING hnsw (embedding vector_cosine_ops);
CREATE TABLE deliveries (
 id uuid PRIMARY KEY, visitor text NOT NULL, media text REFERENCES members(name), slot text NOT NULL, ad int REFERENCES ads,
 similarity float8, ecpm float8, reason text, created timestamptz DEFAULT now()
);
CREATE TABLE events (
 id bigserial PRIMARY KEY, delivery uuid REFERENCES deliveries, visitor text NOT NULL, media text REFERENCES members(name),
 ad int REFERENCES ads, kind text CHECK(kind IN ('view','click')), fee numeric(14,6) NOT NULL CHECK(fee>=0),
 reason text, created timestamptz DEFAULT clock_timestamp(), UNIQUE(delivery,kind)
);
CREATE INDEX recent ON events(visitor,ad,kind,created DESC);
CREATE TABLE slots(media text REFERENCES members(name),slot text,enabled boolean DEFAULT true, PRIMARY KEY(media,slot));
INSERT INTO members(name,label,role,password) VALUES
('admin','平台管理员','admin',crypt(:'admin',gen_salt('bf',10))),
('shop','原野商店','merchant',crypt(:'shop',gen_salt('bf',10))),
('news','航线日报','publisher',crypt(:'news',gen_salt('bf',10))),
('feed','小岛社区','publisher',crypt(:'feed',gen_salt('bf',10)));
INSERT INTO slots VALUES ('news','banner',true),('news','stream',true),('feed','banner',true),('feed','stream',true);
