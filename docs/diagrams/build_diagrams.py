"""Builds the Week 10 draw.io diagrams and their edit links.

Run:  python docs/diagrams/build_diagrams.py
Writes one .drawio file per diagram next to this script, plus LINKS.md with a
https://app.diagrams.net/#R... link for each (opens the diagram ready to edit).

Edit the diagrams in draw.io afterwards; this script is only the first draft.
"""
import base64
import os
import urllib.parse
import zlib
from xml.sax.saxutils import escape

HERE = os.path.dirname(os.path.abspath(__file__))

# Colours (draw.io defaults, so they stay readable when printed)
UI = "fillColor=#dae8fc;strokeColor=#6c8ebf;"
VM = "fillColor=#d5e8d4;strokeColor=#82b366;"
REPO = "fillColor=#fff2cc;strokeColor=#d6b656;"
DATA = "fillColor=#f5f5f5;strokeColor=#666666;"
FB = "fillColor=#ffe6cc;strokeColor=#d79b00;"
EXT = "fillColor=#e1d5e7;strokeColor=#9673a6;"
BG = "fillColor=#f8cecc;strokeColor=#b85450;"
TODO = "dashed=1;fillColor=#ffffff;strokeColor=#b85450;fontColor=#b85450;"
BOX = "rounded=1;whiteSpace=wrap;html=1;fontSize=12;"
GROUP = ("rounded=1;whiteSpace=wrap;html=1;verticalAlign=top;align=left;"
         "spacingLeft=8;fontStyle=1;fontSize=13;arcSize=3;")
ARROW = "endArrow=block;html=1;rounded=0;fontSize=11;"
DASHED_ARROW = ARROW + "dashed=1;strokeColor=#b85450;fontColor=#b85450;"


class Diagram:
    def __init__(self, name):
        self.name = name
        self.cells = []
        self.n = 0

    def _id(self):
        self.n += 1
        return f"c{self.n}"

    def box(self, label, x, y, w, h, style=BOX + UI, parent="1"):
        cid = self._id()
        self.cells.append(
            f'<mxCell id="{cid}" value="{escape(label, {chr(34): "&quot;"})}" '
            f'style="{style}" vertex="1" parent="{parent}">'
            f'<mxGeometry x="{x}" y="{y}" width="{w}" height="{h}" as="geometry"/></mxCell>')
        return cid

    def group(self, label, x, y, w, h, colour):
        return self.box(label, x, y, w, h, GROUP + colour)

    def text(self, label, x, y, w, h, style=""):
        return self.box(label, x, y, w, h,
                        "text;html=1;whiteSpace=wrap;align=left;verticalAlign=top;fontSize=12;" + style)

    def edge(self, src, dst, label="", style=ARROW, points=None):
        cid = self._id()
        pts = ""
        if points:
            pts = '<Array as="points">' + "".join(
                f'<mxPoint x="{px}" y="{py}"/>' for px, py in points) + "</Array>"
        self.cells.append(
            f'<mxCell id="{cid}" value="{escape(label, {chr(34): "&quot;"})}" style="{style}" '
            f'edge="1" parent="1" source="{src}" target="{dst}">'
            f'<mxGeometry relative="1" as="geometry">{pts}</mxGeometry></mxCell>')
        return cid

    def line(self, x1, y1, x2, y2, label="", style=ARROW):
        """A free arrow between two points (used for sequence messages)."""
        cid = self._id()
        self.cells.append(
            f'<mxCell id="{cid}" value="{escape(label, {chr(34): "&quot;"})}" '
            f'style="{style}verticalAlign=bottom;" edge="1" parent="1">'
            f'<mxGeometry relative="1" as="geometry">'
            f'<mxPoint x="{x1}" y="{y1}" as="sourcePoint"/>'
            f'<mxPoint x="{x2}" y="{y2}" as="targetPoint"/></mxGeometry></mxCell>')
        return cid

    def xml(self):
        body = "".join(self.cells)
        model = ('<mxGraphModel grid="1" gridSize="10" page="0"><root>'
                 '<mxCell id="0"/><mxCell id="1" parent="0"/>' + body +
                 '</root></mxGraphModel>')
        return (f'<mxfile host="app.diagrams.net"><diagram id="{self.name}" '
                f'name="{escape(self.name)}">{model}</diagram></mxfile>')

    def link(self):
        # draw.io "#R" format: base64(deflateRaw(encodeURIComponent(xml)))
        encoded = urllib.parse.quote(self.xml(), safe="-_.!~*'()")
        comp = zlib.compressobj(9, zlib.DEFLATED, -15)
        raw = comp.compress(encoded.encode()) + comp.flush()
        return "https://app.diagrams.net/#R" + urllib.parse.quote(
            base64.b64encode(raw).decode(), safe="")


def legend(d, x, y):
    d.text("<b>Legend</b>", x, y, 200, 20)
    items = [("UI (Activity / Fragment, XML)", UI), ("ViewModel + LiveData", VM),
             ("Repository / logic (pure Java)", REPO), ("Local storage on phone", DATA),
             ("Firebase", FB), ("External API", EXT), ("Background job", BG),
             ("Not wired yet (Week 10 to-do)", TODO)]
    for i, (label, colour) in enumerate(items):
        d.box(label, x, y + 25 + i * 32, 220, 26, BOX + colour + "fontSize=11;")


# ---------------------------------------------------------------------------
# 1. System architecture (Zi Hao, Week 10: "architecture diagram for the video")
# ---------------------------------------------------------------------------
def architecture():
    d = Diagram("1 System architecture")
    d.text("<font style='font-size:20px'><b>CuacaUM: system architecture (MVVM + repositories)</b></font>",
           20, 0, 900, 30)

    # UI layer
    d.group("UI layer: Activities & Fragments (Java + XML)", 20, 40, 1380, 130, UI)
    ui = {}
    names = [("signin", "SignInActivity\n(Google / guest)"), ("onb", "OnboardingActivity"),
             ("home", "HomeFragment\nstatus banner, tip card"),
             ("fc", "ForecastFragment\nDailyForecastFragment"),
             ("route", "RouteFragment\nosmdroid map"), ("report", "ReportHazardFragment"),
             ("tips", "TipsActivity"), ("settings", "Settings / Profile /\nLanguage fragments"),
             ("emerg", "EmergencyInfo\n(offline, tap-to-call)")]
    for i, (k, label) in enumerate(names):
        ui[k] = d.box(label.replace("\n", "<br>"), 35 + i * 151, 80, 140, 70, BOX + UI)

    # ViewModel layer
    d.group("ViewModel layer (one per screen, LiveData)", 20, 200, 1380, 100, VM)
    vm = {}
    vms = [("signin", "SignInViewModel", 35), ("weather", "WeatherViewModel", 337),
           ("route", "RouteViewModel", 639), ("tips", "TipsViewModel", 941),
           ("settings", "SettingsViewModel<br>ProfileViewModel", 1092)]
    for k, label, x in vms:
        vm[k] = d.box(label, x, 235, 140, 50, BOX + VM)

    # Repository / logic layer
    d.group("Repository & logic layer (pure Java, unit tested)", 20, 330, 1380, 170, REPO)
    r = {}
    repos = [("auth", "AuthRepository", 35, 365), ("user", "UserRepository", 35, 430),
             ("weather", "WeatherRepository<br>(cache first, then live)", 190, 365),
             ("classifier", "WeatherClassifier<br>Normal / Rain / Thunderstorm /<br>Heat / Haze", 340, 365),
             ("graph", "GraphRepository", 530, 365),
             ("finder", "RouteFinder (Dijkstra)<br>RouteMode + WeightedCost", 680, 365),
             ("rules", "RuleTipLibrary<br>(fallback tips)", 870, 365),
             ("ai", "AiTipRepository<br>+ TipGuardrail", 1020, 365),
             ("tipcache", "TipCacheRepository", 1020, 430),
             ("hazard", "HazardRepository", 1180, 365)]
    for k, label, x, y in repos:
        w = 170 if k in ("classifier", "finder") else 140
        r[k] = d.box(label, x, y, w, 55, BOX + REPO)

    # Data sources
    d.group("Local storage (works offline)", 20, 540, 430, 110, DATA)
    local = {
        "wcache": d.box("WeatherCache<br>(SharedPreferences)", 35, 575, 130, 55, BOX + DATA),
        "graphjson": d.box("assets/<br>campus_graph.json", 175, 575, 125, 55, BOX + DATA),
        "tipjson": d.box("assets/<br>rule_tips_v1.json", 310, 575, 125, 55, BOX + DATA),
    }
    d.group("External APIs (no key)", 470, 540, 300, 110, EXT)
    ext = {
        "fc": d.box("Open-Meteo<br>Forecast API", 485, 575, 130, 55, BOX + EXT),
        "aq": d.box("Open-Meteo<br>Air Quality API", 625, 575, 130, 55, BOX + EXT),
    }
    d.group("Firebase project", 790, 540, 610, 110, FB)
    fb = {
        "auth": d.box("Auth", 805, 575, 80, 55, BOX + FB),
        "fs": d.box("Firestore<br>users · hazard_reports<br>· tips_cache", 895, 575, 150, 55, BOX + FB),
        "st": d.box("Storage", 1055, 575, 70, 55, BOX + FB),
        "fcm": d.box("Cloud<br>Messaging", 1135, 575, 80, 55, BOX + FB),
        "gem": d.box("AI Logic<br>(Gemini)", 1225, 575, 80, 55, BOX + FB),
        "ac": d.box("App<br>Check", 1315, 575, 70, 55, BOX + FB),
    }

    # Background
    d.group("Background (M2 alerts)", 20, 680, 760, 90, BG)
    worker = d.box("AlertCheckWorker<br>WorkManager, every 15 min", 35, 710, 190, 50, BOX + BG)
    msg = d.box("AlertMessagingService<br>(FCM push)", 240, 710, 170, 50, BOX + BG)
    notif = d.box("AlertNotifier<br>(prefs + quiet hours)", 425, 710, 170, 50, BOX + BG)

    # Main arrows
    d.edge(ui["signin"], vm["signin"])
    d.edge(vm["signin"], r["auth"])
    d.edge(ui["home"], vm["weather"])
    d.edge(ui["fc"], vm["weather"])
    d.edge(ui["route"], vm["route"])
    d.edge(ui["tips"], vm["tips"])
    d.edge(ui["settings"], vm["settings"])
    d.edge(vm["weather"], r["weather"])
    d.edge(r["weather"], r["classifier"])
    d.edge(vm["route"], r["graph"])
    d.edge(vm["route"], r["finder"])
    d.edge(vm["tips"], r["rules"])
    d.edge(vm["tips"], r["ai"])
    d.edge(vm["settings"], r["user"])
    d.edge(ui["report"], r["hazard"])
    d.edge(r["ai"], r["tipcache"])
    d.edge(r["weather"], local["wcache"])
    d.edge(r["weather"], ext["fc"])
    d.edge(r["weather"], ext["aq"])
    d.edge(r["graph"], local["graphjson"])
    d.edge(r["rules"], local["tipjson"])
    d.edge(r["auth"], fb["auth"])
    d.edge(r["user"], fb["fs"])
    d.edge(r["tipcache"], fb["fs"])
    d.edge(r["hazard"], fb["fs"])
    d.edge(r["hazard"], fb["st"])
    d.edge(r["ai"], fb["gem"])
    d.edge(worker, notif)
    d.edge(msg, notif)
    d.edge(fb["fcm"], msg, "push")
    d.edge(worker, ext["fc"], "hourly forecast")

    legend(d, 1430, 40)
    d.text("All Firebase calls are protected by App Check. Gemini goes through "
           "Firebase AI Logic, so there is no API key in the app.", 1430, 340, 220, 80,
           "fontSize=11;")
    return d


# ---------------------------------------------------------------------------
# 2. Integration: one weather state drives every module (Week 8/10 integration)
# ---------------------------------------------------------------------------
def integration():
    d = Diagram("2 Weather state integration")
    d.text("<font style='font-size:20px'><b>How one weather state drives alerts, tips and routing</b></font>",
           20, 0, 900, 30)

    api = d.box("Open-Meteo Forecast +<br>Air Quality APIs", 20, 80, 160, 60, BOX + EXT)
    repo = d.box("WeatherRepository", 230, 80, 150, 60, BOX + REPO)
    cache = d.box("WeatherCache<br>(last data + 'last updated')", 230, 190, 150, 60, BOX + DATA)
    cls = d.box("<b>WeatherClassifier</b><br>Rain: rain chance ≥ 70%<br>Thunderstorm: weather_code ≥ 95"
                "<br>Heat: feels-like ≥ 38 °C<br>Haze: US AQI ≥ 101 (≥ 151 unhealthy)"
                "<br><i>thresholds: docs/weather_rules.md</i>",
                430, 55, 230, 120, BOX + REPO + "align=left;spacingLeft=6;")
    state = d.box("<b>Current state(s)</b><br>most severe wins", 720, 80, 150, 60,
                  "rhombus;whiteSpace=wrap;html=1;fontSize=12;" + REPO)
    d.edge(api, repo, "live (≤ 5 s target)")
    d.edge(repo, cache, "save")
    d.edge(cache, repo, "offline / launch (≤ 2 s target)",
           points=[(200, 220), (200, 125)])
    d.edge(repo, cls)
    d.edge(cls, state)

    # four consumers
    home = d.box("<b>M1 Home</b><br>status banner + colour", 960, 40, 200, 50, BOX + UI)
    alert = d.box("<b>M2 Alerts</b><br>AlertCheckWorker: rain soon / heat / haze", 960, 200, 220, 55, BOX + BG)
    gate = d.box("Alert type on?<br>Outside quiet hours?", 1230, 195, 150, 65,
                 "rhombus;whiteSpace=wrap;html=1;fontSize=11;" + BG)
    push = d.box("Notification", 1430, 205, 110, 45, BOX + BG)
    d.edge(state, home)
    d.edge(state, alert)
    d.edge(alert, gate)
    d.edge(gate, push, "yes")

    tips = d.box("<b>M3 Tips</b><br>show rule tips at once", 960, 320, 200, 50, BOX + VM)
    tc = d.box("tips_cache hit?", 1230, 315, 130, 60, "rhombus;whiteSpace=wrap;html=1;fontSize=11;" + FB)
    gem = d.box("Gemini via<br>Firebase AI Logic<br>(5 s timeout)", 1230, 420, 130, 60, BOX + FB)
    guard = d.box("TipGuardrail<br>passes?", 1430, 415, 120, 70, "rhombus;whiteSpace=wrap;html=1;fontSize=11;" + VM)
    smart = d.box("Show smart tip", 1600, 325, 120, 40, BOX + VM)
    keep = d.box("Keep rule tips<br>(FR3.3 fallback)", 1600, 430, 120, 45, BOX + VM)
    d.edge(state, tips)
    d.edge(tips, tc, "+ profile, time slot")
    d.edge(tc, smart, "yes")
    d.edge(tc, gem, "no")
    d.edge(gem, guard)
    d.edge(guard, smart, "yes")
    d.edge(guard, keep, "no / offline / error")

    route = d.box("<b>M4 Route</b><br>user picks Fastest / Shadiest / Driest", 960, 560, 230, 55, BOX + UI)
    rec = d.box("Auto-recommend mode from state (FR4.3)<br><b>state → mode mapping: team decides</b>",
                1240, 555, 260, 65, BOX + TODO)
    haz = d.box("Penalise edges with active hazard<br>reports (nearestEdgeId)", 1240, 650, 260, 55, BOX + TODO)
    finder = d.box("RouteFinder<br>(Dijkstra + WeightedCost)", 1560, 565, 170, 55, BOX + REPO)
    d.edge(state, route)
    d.edge(route, finder, points=[(1215, 530), (1645, 530)])
    d.edge(state, rec, style=DASHED_ARROW, points=[(795, 640), (1220, 640), (1220, 588)])
    d.edge(rec, finder, style=DASHED_ARROW)
    d.edge(haz, finder, style=DASHED_ARROW)

    d.text("<b>Dashed red = not in the code yet.</b> RouteViewModel does not read the weather "
           "state or hazard reports today; these are the Week 8 integration items still open.",
           20, 300, 380, 80)
    legend(d, 20, 400)
    return d


# ---------------------------------------------------------------------------
# 3. Demo scenario sequence (Zi Hao, Week 10: "prepare demo scenarios")
# ---------------------------------------------------------------------------
def demo_sequence():
    d = Diagram("3 Demo scenario - rain at 3pm")
    d.text("<font style='font-size:20px'><b>Demo scenario: rain at 3 pm, FSKTM → Main Library</b></font>",
           20, 0, 900, 30)
    actors = [("User", UI), ("App UI", UI), ("AlertCheckWorker", BG), ("WeatherRepository", REPO),
              ("Tips (rules + AI)", VM), ("RouteFinder", REPO), ("Firestore", FB)]
    xs = []
    top = 50
    for i, (name, colour) in enumerate(actors):
        x = 180 + i * 190
        xs.append(x + 70)
        d.box(name, x, top, 140, 40, BOX + colour + "fontStyle=1;")

    y = [top + 80]

    def msg(a, b, label, todo=False):
        style = DASHED_ARROW if todo else ARROW
        d.line(xs[a], y[0], xs[b], y[0], label, style)
        y[0] += 50

    def note(label, after=55):
        d.box(label, 20, y[0] - 15, 120, 40, "shape=note;whiteSpace=wrap;html=1;fontSize=11;"
              "fillColor=#ffffcc;strokeColor=#999999;size=10;")
        y[0] += after - 40

    note("1. Early warning", 50)
    msg(2, 3, "every 15 min: get hourly forecast")
    msg(3, 2, "15:00 rain chance ≥ 70% → state = Rain")
    msg(2, 0, "push: \"Rain expected soon\" (if alert on, not quiet hours)")
    note("2. Open app", 50)
    msg(0, 1, "open Home")
    msg(1, 3, "show cached weather (≤ 2 s), then refresh (≤ 5 s)")
    msg(3, 1, "Rain banner + 'last updated' time")
    note("3. Tip", 50)
    msg(1, 4, "get tips for [Rain], time slot, profile")
    msg(4, 1, "rule tip at once: \"Carry an umbrella\"")
    msg(4, 6, "tips_cache lookup → else ask Gemini → guardrail")
    msg(4, 1, "smart tip replaces / joins rule tips")
    note("4. Route", 50)
    msg(0, 1, "Route tab: FSKTM → Main Library")
    msg(1, 6, "load active hazard markers")
    msg(1, 5, "mode = Driest (recommended from Rain)", todo=True)
    msg(1, 5, "find(from, to, DRIEST.cost())")
    msg(5, 1, "route with most covered walkways → drawn on map")
    note("5. Report", 50)
    msg(0, 1, "report flooded path (category + GPS)")
    msg(1, 6, "save hazard_report (+ nearestEdgeId)")
    msg(6, 5, "next routes avoid that edge", todo=True)

    for x in xs:  # lifelines, drawn last so they reach below the final message
        d.line(x, top + 40, x, y[0], style="endArrow=none;dashed=1;html=1;strokeColor=#999999;")
    d.text("Dashed red arrows = not wired yet (auto-recommend and hazard avoidance). "
           "Either finish them before code freeze or pick the mode by hand in the demo.",
           180, y[0] + 10, 900, 40, "fontColor=#b85450;")
    return d


# ---------------------------------------------------------------------------
# 4. Routing algorithm (Daya, Week 10: "routing algorithm and weights with a diagram")
# ---------------------------------------------------------------------------
def routing():
    d = Diagram("4 Routing algorithm")
    d.text("<font style='font-size:20px'><b>Weather-aware routing: from campus graph to map</b></font>",
           20, 0, 900, 30)
    g = d.box("<b>campus_graph.json</b><br>332 nodes, 452 edges<br>edge: distance_m, covered,<br>"
              "shade_score, flood_prone,<br>traffic_peak", 20, 60, 190, 100,
              BOX + DATA + "align=left;spacingLeft=6;")
    repo = d.box("GraphRepository<br>→ CampusGraph", 260, 80, 150, 60, BOX + REPO)
    pick = d.box("PlacePicker<br>start + destination", 460, 80, 150, 60, BOX + UI)
    mode = d.box("<b>RouteMode</b><br>Fastest · Shadiest · Driest", 660, 80, 170, 60, BOX + UI)
    d.edge(g, repo)
    d.edge(repo, pick)
    d.edge(pick, mode)

    w = d.box("<b>RouteWeights</b> (w_rain, w_heat, w_flood, w_traffic)<br>"
              "Fastest = all 0<br>Shadiest = w_heat only<br>Driest = w_rain only<br>"
              "<font color='#b85450'><b>Values in code are PLACEHOLDERS (3).<br>Team tunes and documents the final weights.</b></font>",
              620, 190, 250, 120, BOX + REPO + "align=left;spacingLeft=6;")
    d.edge(mode, w)

    cost = d.box("<b>WeightedCost</b> per edge<br>"
                 "cost = distance × (1 + w_rain·¬covered + w_heat·(1 − shade)<br>"
                 "&nbsp;&nbsp;&nbsp;&nbsp;+ w_flood·flood_prone + w_traffic·traffic_peak)<br><br>"
                 "Unknown covered / shade → treated as none (never promise shelter)<br>"
                 "Unknown flood / traffic → treated as fine",
                 220, 200, 360, 120, BOX + REPO + "align=left;spacingLeft=6;")
    d.edge(w, cost)
    haz = d.box("+ large penalty on edges with an<br>active hazard report", 220, 340, 360, 45, BOX + TODO)

    dj = d.box("<b>RouteFinder: Dijkstra</b><br>1. start node cost 0<br>"
               "2. take cheapest node from PriorityQueue<br>3. relax each edge (both directions)<br>"
               "4. stop when destination is cheapest<br>5. walk back to build the Route",
               220, 420, 360, 120, BOX + REPO + "align=left;spacingLeft=6;")
    d.edge(cost, dj, points=[(170, 260), (170, 480)])
    d.edge(haz, dj, style=DASHED_ARROW)

    out = d.box("Route<br>(edges, total distance)", 640, 445, 160, 60, BOX + REPO)
    draw = d.box("CampusMapRenderer<br>polyline on osmdroid map", 850, 445, 180, 60, BOX + UI)
    why = d.box("'Why this route' chip (Week 8 item)", 850, 540, 180, 45, BOX + TODO)
    d.edge(dj, out)
    d.edge(out, draw)
    d.edge(out, why, style=DASHED_ARROW)

    d.text("<b>Worked example (placeholder w_rain = 3):</b> 100 m of open path costs "
           "100 × (1 + 3) = 400, the same as 400 m of covered walkway, so Driest will walk "
           "up to 4× further to stay under a roof.", 640, 600, 400, 70)
    legend(d, 1080, 60)
    return d


def main():
    lines = ["# Week 10 diagrams: draw.io links", "",
             "Each link opens the diagram in draw.io, ready to edit. Generated by "
             "`build_diagrams.py`. When you save in draw.io, save over the matching "
             "`.drawio` file in this folder (File → Save as → Device), then commit it.", ""]
    for build in (architecture, integration, demo_sequence, routing):
        d = build()
        fname = d.name.split(" ", 1)[0] + "_" + build.__name__ + ".drawio"
        with open(os.path.join(HERE, fname), "w", encoding="utf-8") as f:
            f.write(d.xml())
        lines += [f"## {d.name}", f"- File: `docs/diagrams/{fname}`",
                  f"- [Open in draw.io]({d.link()})", ""]
        print(fname, len(d.link()))
    with open(os.path.join(HERE, "LINKS.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


if __name__ == "__main__":
    main()
