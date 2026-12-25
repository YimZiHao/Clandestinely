# M4 route weights

How the routing numbers were chosen. The formula is the one from PROJECT_PLAN section 5:

```
cost = distance × (1 + w_rain·!covered + w_heat·(1 − shade) + w_flood·flood_prone + w_traffic·traffic_peak)
       + a large penalty on paths with an active hazard report
```

## Modes

In December 2026 the team (Zi Hao's call) merged the old **Shadiest** and **Driest** modes into one
**Sheltered** mode. On our campus the roofed walkways are usually the shaded ones too, so the two modes
often picked the same route (for example, FSKTM to Main Library), and one button is simpler to use.

| Mode | w_rain | w_heat | w_flood | w_traffic | In plain words |
|---|---|---|---|---|---|
| Fastest | 0 | 0 | 0 | 0 | Shortest walk |
| Sheltered | **2** | **1** | 0 | 0 | An open-air path in full sun counts as four times its length; a roofed, fully shaded one counts as just its length |

Hazard penalty: **10,000 m** per path with an active report.

## How we picked w_rain and w_heat

We tried different weights on all 253 pairs of the 23 places then in `data/campus_graph.json` and
compared each route with the Fastest one (run with `RouteFinder` and `WeightedCost`, 2026-12-24).

- **Open-air cut**: how much less of the walk has no roof.
- **Sunny cut**: how much less sun, counting each path's length × how unshaded it is.

### Each weight on its own (when there were two modes)

| w_rain alone | Extra walk, average | Worst trip | Open-air cut |
|---|---|---|---|
| 1 | 1.5% | 28.6% | 11.8% |
| **2** | **4.0%** | **30.1%** | **13.6%** |
| 3 | 5.2% | 49.4% | 14.0% |
| 5 | 5.7% | 49.4% | 14.2% |
| 12 | 8.8% | 68.3% | 14.5% |

| w_heat alone | Extra walk, average | Worst trip | Sunny cut |
|---|---|---|---|
| 0.5 | 0.5% | 9.3% | 9.4% |
| **1** | **1.8%** | **16.8%** | **12.3%** |
| 2 | 2.5% | 28.6% | 12.8% |
| 5 | 5.4% | 29.8% | 14.0% |
| 12 | 6.7% | 49.4% | 14.1% |

In both cases the bold value is where a bigger weight stops buying much more cover but makes walks
noticeably longer.

### Both together (the Sheltered mode)

| w_rain | w_heat | Extra walk, average | 90% of trips under | Worst trip | Open-air cut | Sunny cut |
|---|---|---|---|---|---|---|
| 1 | 0.5 | 2.4% | 7.5% | 28.6% | 12.4% | 12.4% |
| 1 | 1 | 3.1% | 8.3% | 28.6% | 12.6% | 12.9% |
| 1.5 | 1 | 4.5% | 11.4% | 30.1% | 13.7% | 13.4% |
| **2** | **1** | **4.7%** | **11.4%** | **30.1%** | **13.8%** | **13.4%** |
| 2 | 1.5 | 5.0% | 11.6% | 49.4% | 13.8% | 13.6% |
| 2 | 2 | 5.7% | 13.7% | 49.4% | 14.1% | 13.7% |
| 3 | 2 | 5.8% | 13.7% | 49.4% | 14.1% | 13.7% |

We kept the two values we had already picked: **w_rain = 2, w_heat = 1**.

- They get about 98% of the most cover any combination gives (13.8% of 14.1% open-air cut, 13.4% of
  13.7% sunny cut) for under 5% extra walking on average.
- Raising either number makes the worst trip jump from 30% to 49% longer for almost no extra cover.
- Rain counts twice as much as sun on purpose: getting soaked is worse than getting warm, and in the heat
  a longer walk is itself bad, so the detour for shade should stay small.
- The worst trips are short ones (e.g. Clinic to Faculty of Science goes from 281 m to 366 m), so the
  extra walk is under 100 m.

Re-checked on 2026-12-25 after adding six more residential colleges (29 places, 406 pairs): rain = 2,
heat = 1 still gives about 98% of the most cover any combination gives (17.1% of 17.3% open-air cut, 15.8%
of 16.1% sunny cut) for 5.0% extra walking on average, and raising either number still pushes the worst
trip from 37% to 49% longer.

Example: FSKTM to Main Library. Fastest is 1,295 m, about 16 min (88 m roofed, 25% shade). Sheltered is
1,418 m, about 18 min (695 m roofed, 55% shade): 2 minutes more for about eight times the roof.

## Why the other weights are 0

- **w_flood**: no path in the graph has `flood_prone` set yet, so the weight would do nothing. Floods are
  handled by hazard reports instead (a flooded path gets the hazard penalty).
- **w_traffic**: 76 paths are marked as beside busy roads, but we don't know the time of day for "peak",
  and the survey didn't rank traffic as a routing problem. Left at 0 so the mode stays about rain and heat.

## Hazard penalty

The longest walk between any two places is about 3.6 km (KK8 to APIUM). A 10 km penalty is longer than
any possible detour, so a route always goes around a reported hazard if any other way exists, and still
gives a route (with a warning) if not. A report counts for the closest path within 30 m of its pin
(Firestore schema rule).

## Which mode the weather suggests

| Weather state | Suggested mode | Why |
|---|---|---|
| Thunderstorm, Rain | Sheltered | Stay under roofs |
| Heat, UV | Sheltered | Stay in the shade |
| Haze (either level) | Fastest | Less time breathing outside air |
| Normal | Fastest | Nothing to avoid |

The suggestion only applies until the user taps a mode themselves. When several states apply, the reason
shown is the most serious one: thunderstorm, rain, heat, then UV.

## Limits of the data

- Only about 1 in 5 paths has roof information (93 roofed, 10 open, 349 unknown). Unknown counts as
  open, so Sheltered never promises shelter nobody has checked, but it also means it can only use the
  roofs we have mapped. More roof data would make it better.
- Shade scores are estimates (0.2 to 0.9) from the map, not measured on site.
- 18 of the 29 place pins are not verified on site yet (see `known_issues` in the map file).
