"""Private single-user AeroDataBox gateway. Run behind an HTTPS reverse proxy.
No persistent provider cache, user analytics, or request logging.
"""
import datetime as dt
import hmac
import json
import os
import re
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlsplit, parse_qs
from urllib.request import Request, build_opener, HTTPRedirectHandler
from urllib.error import HTTPError

HOST = "aerodatabox.p.rapidapi.com"
MAX_BYTES = 512 * 1024

def validate(number, date):
    number = number.upper().replace(" ", "")
    if not re.fullmatch(r"[A-Z0-9]{2}[0-9]{1,4}[A-Z]?", number) or not any(c.isalpha() for c in number[:2]):
        raise ValueError("number")
    if not re.fullmatch(r"[0-9]{4}-[0-9]{2}-[0-9]{2}", date):
        raise ValueError("date")
    dt.date.fromisoformat(date)
    return number, date

def obj(value):
    return value if isinstance(value, dict) else {}

def text(value):
    return value[:100] if isinstance(value, str) else None

def movement_time(movement, key, local=True):
    value = obj(movement.get(key))
    return text(value.get("local" if local else "utc"))

def delay(movement):
    try:
        a = dt.datetime.fromisoformat(movement_time(movement, "scheduledTime", False))
        b = dt.datetime.fromisoformat(movement_time(movement, "revisedTime", False))
        if a.tzinfo is None or b.tzinfo is None:
            return None
        return round((b-a).total_seconds()/60)
    except (ValueError, TypeError):
        return None

def normalize(raw, number, date):
    if not isinstance(raw, list) or len(raw)>12:
        raise ValueError("unexpected results")
    flights = []
    for flight in raw:
        if not isinstance(flight, dict):
            raise ValueError("flight")
        if str(flight.get("number", "")).replace(" ", "").upper() != number:
            continue
        dep, arr = obj(flight.get("departure")), obj(flight.get("arrival"))
        scheduled = movement_time(dep, "scheduledTime")
        if not scheduled or scheduled[:10] != date:
            continue
        flights.append({
            "origin": text(obj(dep.get("airport")).get("iata")),
            "destination": text(obj(arr.get("airport")).get("iata")),
            "status": text(flight.get("status")),
            "departureScheduled": scheduled,
            "departureRevised": movement_time(dep, "revisedTime"),
            "arrivalScheduled": movement_time(arr, "scheduledTime"),
            "arrivalRevised": movement_time(arr, "revisedTime"),
            "terminal": text(dep.get("terminal")),
            "gate": text(dep.get("gate")),
            "departureDelayMinutes": delay(dep),
            "updated": text(flight.get("lastUpdatedUtc")),
        })
    return {"number":number,"date":date,"source":"AeroDataBox",
            "fetchedAt":dt.datetime.now(dt.timezone.utc).isoformat(timespec="seconds").replace("+00:00","Z"),
            "flights":flights}

class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None

def fetch(number,date,key):
    url = f"https://{HOST}/flights/number/{number}/{date}?dateLocalRole=Departure&withLocation=false&withAircraftImage=false"
    req = Request(url, headers={"X-RapidAPI-Key":key,"X-RapidAPI-Host":HOST,"Accept":"application/json"})
    try:
        with build_opener(NoRedirect()).open(req,timeout=10) as response:
            if response.status==204:
                return normalize([],number,date)
            data=response.read(MAX_BYTES+1)
            if len(data)>MAX_BYTES:
                raise ValueError("response size")
            return normalize(json.loads(data),number,date)
    except HTTPError as exc:
        if exc.code==404:
            return normalize([],number,date)
        raise

class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args):
        pass
    def reply(self,status,body):
        data=json.dumps(body,ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type","application/json; charset=utf-8")
        self.send_header("Content-Length",str(len(data)))
        self.send_header("Cache-Control","no-store")
        self.end_headers()
        self.wfile.write(data)
    def do_GET(self):
        if not hmac.compare_digest(self.headers.get("Authorization","").encode(),("Bearer "+self.server.token).encode()):
            self.reply(401,{"error":"unauthorized"});return
        try:
            parsed=urlsplit(self.path)
            args=parse_qs(parsed.query,strict_parsing=True,max_num_fields=2)
            if parsed.path!="/v1/flights" or set(args)!={"number","date"} or any(len(v)!=1 for v in args.values()):
                raise ValueError()
            number,date=validate(args["number"][0],args["date"][0])
        except ValueError:
            self.reply(400,{"error":"invalid query"});return
        now=time.monotonic()
        if now-self.server.last_attempt<30:
            self.reply(429,{"error":"wait 30 seconds"});return
        self.server.last_attempt=now
        try:
            result=fetch(number,date,self.server.provider_key)
        except Exception:
            self.reply(502,{"error":"provider unavailable"});return
        self.reply(200,result)

def main():
    token=os.environ["RICEFISH_FLIGHT_TOKEN"]
    key=os.environ["AERODATABOX_RAPIDAPI_KEY"]
    if not re.fullmatch(r"[A-Za-z0-9_-]{32,128}",token) or not key:
        raise SystemExit("Configure private credentials")
    server=HTTPServer(("127.0.0.1",8088),Handler)
    server.token=token
    server.provider_key=key
    server.last_attempt=-float("inf")
    server.serve_forever()

if __name__=="__main__":
    main()
