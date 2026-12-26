import json, urllib.request, urllib.parse, datetime, pathlib, sys
url = "https://raw.githubusercontent.com/openphish/public_feed/refs/heads/main/feed.txt"
req = urllib.request.Request(url, headers={"User-Agent":"ADULT-HUB-SecurityFeed/1.0"})
with urllib.request.urlopen(req, timeout=30) as response:
    raw = response.read().decode("utf-8", "replace")
urls = sorted({line.strip() for line in raw.splitlines() if line.strip().startswith(("http://","https://"))})
if not urls:
    raise SystemExit("OpenPhish feed returned no URLs; refusing to overwrite last known good feed")
hosts = sorted({urllib.parse.urlsplit(u).hostname.lower() for u in urls if urllib.parse.urlsplit(u).hostname})
data = {"source":"OpenPhish Community Feed","sourceUrl":"https://github.com/openphish/public_feed","updated":datetime.datetime.now(datetime.timezone.utc).isoformat(),"urls":urls,"hosts":hosts}
pathlib.Path("app/src/main/assets/threats.json").write_text(json.dumps(data, ensure_ascii=False, separators=(",",":"))+"\n", encoding="utf-8")
print(f"Updated phishing feed: {len(urls)} URLs, {len(hosts)} hosts")