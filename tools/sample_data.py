#!/usr/bin/env python3
"""Writes a realistic-looking kimchi.json with about seven weeks of history.

Used by the screenshot workflow, and handy for trying the app with data:
  adb shell run-as app.kimchi.debug sh -c 'cat > files/kimchi.json' < sample.json
"""
import datetime as dt
import json
import random
import sys
import time
import uuid

random.seed(7)
today = dt.date.today()
start = today - dt.timedelta(days=48)

goals = [
    ("Drink water before coffee", "", [1, 2, 3, 4, 5, 6, 7]),
    ("Ten minutes outside", "Even just the balcony counts.", [1, 2, 3, 4, 5, 6, 7]),
    ("Stretch", "", [1, 3, 5]),
    ("Read before bed", "Phone in the other room.", [1, 2, 3, 4, 7]),
    ("Tidy one surface", "", [6, 7]),
]
goal_objs = []
for i, (title, note, days) in enumerate(goals):
    goal_objs.append({
        "id": str(uuid.uuid4()), "title": title, "note": note, "days": days,
        "created": start.isoformat(), "archived": False, "position": i,
    })

tags_pool = ["Calm", "Tired", "Anxious", "Rested", "Focused", "Content", "Stressed",
             "Grateful", "Connected", "Scattered", "Sore", "Hopeful"]
good = {"Calm", "Rested", "Focused", "Content", "Grateful", "Connected", "Hopeful"}

done, checkins, entries, rest = {}, [], [], []
notes = ["Slow morning, better afternoon.", "Long day at work.", "Walked to the river after dinner.",
         "Slept badly.", "", "", "", "Called mum.", "Felt more like myself today."]
bodies = [
    "Work was a lot today. I noticed I kept checking messages even when nothing needed me. "
    "Tomorrow I want to try leaving the phone in the bag until lunch.",
    "Went for a long walk and didn't listen to anything. It was nice to just hear the street. "
    "I think I've been filling every quiet gap with noise.",
    "Not much to say. Tired but okay. Made soup.",
    "Thinking about the conversation with J. I said what I meant, which I don't always do. "
    "It didn't go perfectly but I'm glad I said it.",
    "Rest day. Did laundry, watched a film, went to bed early. That was enough.",
    "I keep putting off booking the appointment. Writing it here so it's real: I'll call on Monday.",
]
from_prompts = [
    "What took more energy than you expected today?",
    "What drained you this week, and what restored you?",
    "",
    "What have you been putting off saying, to someone or to yourself?",
    "What would rest actually look like for you this week?",
    "What is one decision you have been sitting on?",
]

d = start
while d <= today:
    key = d.isoformat()
    is_rest = random.random() < 0.07
    if is_rest:
        rest.append(key)
    else:
        ids = [g["id"] for g in goal_objs if d.isoweekday() in g["days"] and random.random() < 0.68]
        if ids:
            done[key] = ids
    if random.random() < 0.82:
        base = 3 + (0.6 if d.isoweekday() in (6, 7) else 0) + random.uniform(-1.6, 1.4)
        mood = max(1, min(5, round(base)))
        tags = random.sample([t for t in tags_pool if (t in good) == (mood >= 3) or random.random() < 0.25], k=random.randint(1, 3))
        t = dt.datetime.combine(d, dt.time(random.randint(8, 22), random.randint(0, 59)))
        checkins.append({
            "id": str(uuid.uuid4()), "date": key, "time": int(time.mktime(t.timetuple()) * 1000),
            "mood": mood, "energy": max(1, min(5, mood + random.randint(-1, 1))),
            "tags": tags, "note": random.choice(notes),
        })
    if random.random() < 0.22 or d == today - dt.timedelta(days=1):
        i = random.randrange(len(bodies))
        t = int(time.mktime(dt.datetime.combine(d, dt.time(21, 30)).timetuple()) * 1000)
        entries.append({"id": str(uuid.uuid4()), "date": key, "created": t, "updated": t,
                        "prompt": from_prompts[i], "body": bodies[i]})
    d += dt.timedelta(days=1)

# Leave today partly done so the screen shows both states.
tk = today.isoformat()
done[tk] = [goal_objs[0]["id"]]
if tk in rest:
    rest.remove(tk)

data = {
    "version": 1, "goals": goal_objs, "done": done, "checkIns": checkins, "entries": entries,
    "restDays": rest,
    "settings": {"reminderOn": True, "reminderHour": 20, "reminderMinute": 30,
                 "weekStartsMonday": True, "customTags": ["Social"]},
}
json.dump(data, sys.stdout, indent=1)
