"""Create four dedicated databases, refusing to overwrite unrelated data."""

from pathlib import Path
import subprocess as sp, os, json, getpass, secrets, shutil

root = Path(__file__).resolve().parents[1]
os.chdir(root)
cfg = Path(".local/config.json")
pg = shutil.which("psql") or r"D:\Program Files\PostgreSQL\19\bin\psql.exe"
os.environ["PGCLIENTENCODING"] = "UTF8"
os.environ["PGPASSWORD"] = os.getenv("PGPASSWORD") or getpass.getpass(
    "PostgreSQL administrator password: "
)
port = os.getenv("PGPORT", "5432")
sites = ["platform", "shop", "news", "feed"]


def run(sql, db="postgres"):
    return sp.run(
        [
            pg,
            "-X",
            "-qAtw",
            "-v",
            "ON_ERROR_STOP=1",
            "-h",
            "127.0.0.1",
            "-p",
            port,
            "-U",
            os.getenv("PGUSER", "postgres"),
            "-d",
            db,
        ],
        input=sql,
        encoding="utf8",
        stdout=sp.PIPE,
        check=True,
    ).stdout.strip()


def token():
    return secrets.token_hex(24)


def q(v):
    return "'" + str(v).replace("'", "''") + "'"


if not cfg.exists():
    assert not run(
        "select datname from pg_database where datname in ('atlas_shop','atlas_news','atlas_feed','atlas_platform') union select rolname from pg_roles where rolname in ('atlas_shop','atlas_news','atlas_feed','atlas_platform');"
    ), "Existing atlas databases or roles found. Stop."
    assert (
        run(
            "select name from pg_available_extensions where name in ('vector','pgcrypto') order by name;"
        )
        == "pgcrypto\nvector"
    ), "Install pgvector and pgcrypto"
    cfg.parent.mkdir(exist_ok=True)
    cfg.write_text(
        json.dumps(
            dict(
                port=port,
                jwt=token(),
                db={s: token() for s in sites},
                keys={s: token() for s in sites[1:]},
                accounts={s: secrets.token_urlsafe(9) for s in ["admin"] + sites[1:]},
            ),
            indent=2,
        )
    )
    cfg.chmod(0o600)
c = json.loads(cfg.read_text())
assert port == c["port"]


def read(name):
    return Path("db", name).read_text(encoding="utf-8-sig")


catalog = json.loads(read("catalog.json"))
for site in sites:
    name = "atlas_" + site
    if not run("select 1 from pg_roles where rolname=" + q(name) + ";"):
        run("CREATE ROLE " + name + " LOGIN PASSWORD " + q(c["db"][site]) + ";")
    if not run("select 1 from pg_database where datname=" + q(name) + ";"):
        run("CREATE DATABASE " + name + " ENCODING 'UTF8' TEMPLATE template0;")
    run(
        f"REVOKE ALL ON DATABASE {name} FROM PUBLIC; GRANT CONNECT ON DATABASE {name} TO {name};"
    )
    if run("select to_regclass('public.atlas_version');", name):
        print(site, "already initialized")
        continue
    sql = "BEGIN;\n"
    if site == "platform":
        sql += "CREATE EXTENSION IF NOT EXISTS vector; CREATE EXTENSION IF NOT EXISTS pgcrypto;\n"
        for user, pw in c["accounts"].items():
            sql += "\\set " + user + " " + pw + "\n"
    sql += read(site + ".sql" if site in sites[:2] else "media.sql")
    if site in sites[:2]:
        for i, (category, title, body, price, image) in enumerate(catalog):
            if site == "shop":
                sql += f"INSERT INTO products(title,description,category,image,price) VALUES({q(title)},{q(body)},{q(category)},{q(image)},{price});\n"
            else:
                vec = [int(j == i % 6) for j in range(6)]
                sql += f"INSERT INTO ads(owner_name,product,title,copy,image,category,embedding,budget,cpm,cpc,state) VALUES('shop',{i + 1},{q(title)},{q(body)},{q(image)},{q(category)},{q(vec)},100,{18 + i},{0.6 + i % 4 * 0.1},'投放中');\n"
    else:
        sql += read(site + ".sql")
    sql += f"CREATE TABLE atlas_version(v int); INSERT INTO atlas_version VALUES(1); GRANT USAGE ON SCHEMA public TO {name}; GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO {name}; GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO {name}; COMMIT;"
    run(sql, name)
    print(name, "created")
