# User guide

The garage opens with example data so that you can see every page working. Your first fill-up or ride clears the examples of that log, and
**Clear all samples** removes them all.

## The main screen

<p>
  <img src="img/home.jpg" width="230" alt="Hemi's main screen with the range dial">
  <img src="img/home-garage.jpg" width="230" alt="The next ride, the 3D bike and the dream ladder on the main screen">
  <img src="img/home-shortcuts.jpg" width="230" alt="Shortcuts and the switch for the face on the dash">
</p>

- **The dial** shows the kilometres left: "from the bike" when the dash gave a range, "estimated" when it comes from your fuel log. It turns yellow on
  low fuel.
- **Turn on** connects Android Auto to the bike.
- **The bar at the foot** is the same in the whole app. The orange button opens the ride.
- **Garage** has your next ride with a **Navigate** button, the 3D bike and the dream ladder.
- **Shortcuts** has the Android Auto screen, bike data, settings, permissions and weather.

### The face on the bike's TFT

<img src="img/waiting-face.jpg" width="360" alt="The face on the dash: Hemi, the next ride and the range">

While Android Auto starts, the TFT shows a sunrise over the ridges with your next ride and the range instead of a black screen. **Hemi face on the dash**
turns it off.

## Cockpit

<img src="img/cockpit.jpg" width="230" alt="Cockpit">

Your next ride with its distance on a milestone, how far the fuel goes, and what needs a look: papers that expire soon, a recorded ride to add, the
ladder. If you have not chosen a next ride, it is the nearest one in season.

## Ride

<p>
  <img src="img/ride.jpg" width="230" alt="A ride being recorded">
  <img src="img/group.jpg" width="230" alt="A group ride with two other riders">
  <img src="img/crash.jpg" width="230" alt="The crash alert counting down">
</p>

**Start ride** records distance, time, height, top speed and your track, with the screen off too. With **Record with the dash** on, it starts when you
turn the projection on and ends with it. The finished ride waits in the Cockpit: **Add it** fills in the ride form for you. A ride that the phone cuts
short (an empty battery, a restart) is kept up to that moment.

The map shows your track, your next ride's road, and the next pump on it if you looked up its fuel stops.

### Crash alert

It works while a ride is being recorded. All of these must happen together: the bike was moving at 25 km/h or more, a hard knock, a stop within
seconds, the phone at another angle than before (or a very hard knock), and ten seconds with no movement.

Then the phone rings, over the lock screen, for 60 seconds. **I'm OK** ends it. With no answer, it texts your name and a map link to your contacts, and
tries again if there is no signal. If you are fine after all, **I'm OK, tell them** sends that too.

**It is a helper, not a promise.** It has been tested with made-up readings, never in a real fall. It can miss a crash or ring without one, it needs a
mobile signal, and each text costs what your plan says. It does not call an ambulance; the number in India is 112.

### Group rides

**Start a group** gives a code of 12 letters and numbers. Friends with Hemi tap **Join with a code**. Everyone then sees the others on the map, how far
ahead or behind they are, and whose crash alert went off. Your place is shared only while you are in the group: tap **Leave** when you are done.

It needs mobile data. The positions go through two free public relays (EMQX and HiveMQ), encrypted with a key made from the code. Nobody guarantees that
those relays are always up.

## Fuel

<img src="img/fuel.jpg" width="230" alt="Fuel log">

Log the date, odometer, price, and either the litres or the amount paid; the other is worked out. Tick **full tank** only when you fill to the brim.

- **Mileage** uses the full-to-full method: the litres added since the last full tank, divided into the distance between the two. A part fill is
  carried into the next full tank, so mileage appears from the second full tank on.
- **Range** uses the last three full tanks. If the bike reported a range in the last 24 hours, and after your last fill-up, that figure is used instead.
- **From a photo** reads the amount, litres and price from the pump's display or the bill. It happens on the phone. If the three numbers agree with each
  other, Hemi says so; if not, it asks you to check them. Add the odometer yourself.
- **Export CSV** saves the log for a spreadsheet.

## Rides

<img src="img/rides.jpg" width="230" alt="Ride log">

Log distance, time, terrain, highest point, conditions and pillion. When the dash disconnects and returns within 30 minutes, both parts count as one
ride.

## Skills

<img src="img/skills.jpg" width="230" alt="Skill tree">

There are 59 skills in six tracks: Off-road (12), Highway (12), Mountains (8), Wrenching (8), Survival (6) and Big bikes (13). Each one says what it
is, how to practise it, and a tip. Mark it **Learning**, **Practised** or **Mastered**, and count practice sessions.

### XP and levels

| Source | XP |
|---|---|
| A mastered skill | 60 beginner, 120 intermediate, 200 advanced, 300 expert |
| The same skill earlier on | 25% at Learning, 60% at Practised |
| Practice sessions | 5 each, up to 10 per skill |
| Rides | 1 per 10 km, times the terrain: off-road 3, mountain pass 2, twisties 1.5, mixed 1.2, highway 1, city 0.6 |
| A ride that reaches 4,000 m or more | 50 |
| A badge | 100 |

Levels: Rookie 0, Weekend rider 600, Tourer 1,800, Pathfinder 4,000, Trailblazer 8,000, High-pass legend 14,000.

## Dream ladder

<img src="img/ladder.jpg" width="230" alt="Dream ladder">

| Rung | Odometer | Level | Skills needed |
|---|---|---|---|
| Himalayan 450 | 0 km | Rookie | none |
| Middleweight, 650–900 cc | 8,000 km | Tourer | 8 |
| Harley-Davidson Sportster S | 12,000 km | Pathfinder | 8 |
| Multistrada V4 or R 1300 GS Adventure | 20,000 km | Pathfinder | 11 |
| Ducati Streetfighter V4 S | 30,000 km | Trailblazer | 10 |
| BMW S 1000 RR | 40,000 km | High-pass legend | 9 |

The percentage is 60% skills, 20% kilometres and 20% level. The thresholds are this app's own suggestions, not a licence or a training standard.

## 3D bike

<img src="img/bike.jpg" width="230" alt="The Himalayan in 3D">

Drag to spin, pinch to zoom, double-tap to reset. Tap a part to see what it does, pull the bike apart, or take it for a ride. The camera button saves
a picture.

## Routes

<p>
  <img src="img/routes.jpg" width="230" alt="Routes around Bengaluru">
  <img src="img/route-map.jpg" width="230" alt="The animated road map to Coorg">
</p>

There are 13 routes around Bengaluru and 9 across India. Each has a photo, the best months, a road map with the stops, and a link to Google Maps in
bike mode. **Set as next ride** puts a route on the main screen, the TFT face and the widgets.

**Starting point** (in **Garage and data**) is where every route starts. With **Follow my location** on, that is wherever you are: Hemi looks when you open
it, and if you have moved more than a kilometre it gets every distance and riding time again in one go. With no internet it keeps the last ones. Turn it off
to start from one place you search for or fix on the map; Hemi then measures every road from there, which takes a minute or two.

**Add a route** takes a place name. Hemi finds the place, a photo of it and the road; you can swap the photo for another or your own.

### Fuel stops

<img src="img/fuel-stops.jpg" width="230" alt="Fuel stops on the road to Coorg">

**Find the pumps** shows every pump on the road, the longest stretch without one, and whether your tank covers it with the reserve untouched. If not, it
says how much spare petrol to carry. It also lists the fewest places to fill up.

The pumps come from OpenStreetMap. It does not know every pump, and one may be closed or dry: ask locally before a long gap.

### Offline map

**Save this map** keeps the road's map on the phone, up to 50 MB, for places with no signal. On very long routes the finest detail is kept for the last
part. **Maps on this phone**, in Garage and data, lists them and removes them.

Check road conditions and permits with a current source before you leave.

## Planner

<img src="img/planner.jpg" width="230" alt="Planner">

- **Trip fuel:** litres, cost and fill-ups for a distance. The rough-road margin lowers the mileage used.
- **Range check:** whether a gap between pumps is within reach, and how much extra fuel to carry. It keeps the reserve (3.4 L of 17 L, both can be
  changed) and assumes 29 km/l until you have two full tanks logged.
- **Checklists:** the checks before a ride, riding gear, tools and more.

## Garage

<img src="img/garage.jpg" width="230" alt="The bike's page">

The bike's name, photo, odometer, tank and papers with their expiry dates, and **Your data**.

**Automatic backup** copies your logs every week to a folder on the phone (the last eight are kept) or to one file in Google Drive or another app. Without
it, the logs are on the phone only, and uninstalling the app erases them.

**Your data** exports one JSON file and restores from it.

## Widgets

<p>
  <img src="img/widget-medium.jpg" width="330" alt="Dashboard widget">
  <img src="img/widget-large.jpg" width="330" alt="Ride board widget">
</p>

Long-press the home screen, tap **Widgets** and look for Hemi. They are smoked glass: your wallpaper shows through, dark enough for the numbers to stay readable.

| Widget | Size | Shows |
|---|---|---|
| Range | 2 × 2 | Range and fuel left, **+ Fuel** |
| Dashboard | 4 × 2 | Range, mileage and its trend, this month, **+ Fuel**, **Ride**, **Go** |
| Ride board | 4 × 4 | Next ride with its photo and weather, the ladder, the skill of the day, quick actions |

**+ Fuel** logs a fill-up from the home screen. **Ride** starts recording the ride; tap it again to see it. What you log on a widget
enters the garage the next time you open it.
