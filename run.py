"""Start only the selected site, or supervise all four on loopback."""

import subprocess as sp, os, sys, json, time, signal
from pathlib import Path

os.chdir(Path(__file__).resolve().parent)
config = json.loads(Path(".local/config.json").read_text())
sites = ["platform", "shop", "news", "feed"]
procs = []


def start(site):
    env = {
        k: v
        for k, v in os.environ.items()
        if not k.startswith(("PGPASSWORD", "JWT_SECRET", "KEY_", "DB_PASS", "SITE_KEY"))
    }
    env.update(
        SITE=site,
        SITE_PORT=str(9410 + sites.index(site)),
        PGPORT=config["port"],
        DB_PASS=config["db"][site],
    )
    if site == "platform":
        env.update(
            JWT_SECRET=config["jwt"],
            **{"KEY_" + k.upper(): v for k, v in config["keys"].items()},
        )
    else:
        env.update(SITE_KEY=config["keys"][site])
    jar = next(
        Path("backend/advertise-recommendation/target").glob(
            "advertise-recommendation-*.jar"
        )
    )
    log = open(".local/" + site + ".log", "ab")
    procs.append(
        sp.Popen(
            [
                "java",
                "-Dfile.encoding=UTF-8",
                "-XX:+UseSerialGC",
                "-XX:ActiveProcessorCount=2",
                "-Xms24m",
                "-Xmx96m",
                "-jar",
                str(jar.resolve()),
            ],
            env=env,
            stdout=log,
            stderr=log,
        )
    )
    print(site, "http://127.0.0.1:" + env["SITE_PORT"], flush=True)


signal.signal(signal.SIGTERM, lambda *_: sys.exit(0))
try:
    for s in sys.argv[1:] or sites:
        start(s)
    while any(p.poll() is None for p in procs):
        time.sleep(1)
    raise SystemExit("A service stopped. Check .local/*.log")
finally:
    for p in procs:
        if p.poll() is None:
            p.terminate()
