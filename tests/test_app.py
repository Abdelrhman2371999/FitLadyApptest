"""Browser tests for the app page (assets/www/index.html).

Run:  pip install playwright && playwright install chromium
      python tests/test_app.py [screenshot_folder]
"""

import json
import sys
from datetime import datetime
from pathlib import Path
from urllib.parse import unquote, urlparse

from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parent.parent
PAGE = ROOT / "app/src/main/assets/www/index.html"
SHOTS = Path(sys.argv[1]) if len(sys.argv) > 1 else None

# Replaces the Android side and records every call
BRIDGE = """
window.calls = [];
window.AndroidBridge = new Proxy({}, {get: (_, name) => (...args) => {
  calls.push([name, ...args]);
  return name === 'consumeQuickSets' ? 0 : name === 'isOnline' ? true : undefined;
}});
"""


def profile(**changes):
    data = dict(name="Test", gender="male", goal="gain", age=28, height=178, currentWeight=80,
                startingWeight=78, highestWeight=80, lowestWeight=78, experience="beginner",
                equipment="gym", sessionDuration=60, trainingDays=[0, 1, 2, 4, 5], trainingSystem="iron",
                workoutTime="18:00", workoutReminder=True)
    data.update(changes)
    return data


class App:
    """One fresh app. Dialogs are recorded and answered from `answers`, or accepted."""

    def __init__(self, browser, user=None, now="2027-01-02T20:00:00", storage=None):
        self.context = browser.new_context(viewport={"width": 390, "height": 844},
                                           timezone_id="Africa/Cairo", locale="ar-EG")
        self.page = self.context.new_page()
        self.errors, self.missing, self.dialogs, self.answers = [], [], [], []
        self.page.on("pageerror", lambda e: self.errors.append(str(e)))
        self.page.on("request", self._check_file)
        self.page.on("dialog", self._answer)
        self.page.clock.install(time=datetime.fromisoformat(now + "+02:00"))
        self.page.add_init_script(BRIDGE)
        start = dict(storage or {})
        if user:
            start["ironProfile"] = json.dumps(user)
        self.page.goto(PAGE.as_uri())
        if start:
            self.js("s => {localStorage.clear(); for (const k in s) localStorage.setItem(k, s[k])}", start)
            self.page.reload()

    def _check_file(self, request):
        url = urlparse(request.url)
        if url.scheme == "file" and not Path(unquote(url.path)).exists():
            self.missing.append(url.path.split("/www/")[-1])

    def _answer(self, dialog):
        self.dialogs.append(dialog.message)
        answer = self.answers.pop(0) if self.answers else True
        if answer is False:
            dialog.dismiss()
        else:
            dialog.accept(answer if isinstance(answer, str) else "")

    def js(self, code, arg=None):
        return self.page.evaluate(code, arg)

    def text(self, selector):
        return self.page.inner_text(selector)

    def shot(self, name):
        if SHOTS:
            SHOTS.mkdir(parents=True, exist_ok=True)
            self.page.screenshot(path=SHOTS / f"{name}.png")

    def close(self):
        assert not self.errors, self.errors
        self.context.close()


def test_every_exercise_has_a_picture(browser):
    users = [profile(trainingSystem=s, trainingDays=d) for s in ("iron", "ppl", "arnold")
             for d in ([0, 1, 2, 4, 5], [0, 1, 2, 4, 5, 6])]
    users.append(profile(gender="female", trainingDays=[0, 3, 5]))
    for user in users:
        app = App(browser, user)
        for day in range(7):
            app.js("d => {renderDay(d); document.querySelectorAll('#day img').forEach(i => i.loading = 'eager')}", day)
            app.page.wait_for_function("[...document.querySelectorAll('#day img')].every(i => i.complete)")
            counts = app.js("""() => [document.querySelectorAll('#day .exercise').length,
                [...document.querySelectorAll('#day .ex-img')].filter(i => i.naturalWidth).length,
                document.querySelectorAll('#day video').length]""")
            assert counts[0] == counts[1] and counts[2] == 0, (user["trainingSystem"], day, counts, app.missing)
        assert not app.missing, app.missing
        app.close()


def test_start_has_no_dialog(browser):
    app = App(browser, profile())
    assert app.dialogs == []
    app.shot("workout")
    app.page.query_selector(".exercise").scroll_into_view_if_needed()
    app.shot("exercise")
    app.close()


def test_checks_start_again_every_week(browser):
    app = App(browser, profile(), now="2027-01-02T20:00:00")  # Saturday
    total = app.js("getDays()[0].ex.length")
    for box in app.page.query_selector_all("#day .check"):
        box.check()
    assert app.text("#dayProgress .barlbl") == f"{total}/{total}"
    assert app.js("getCompletionLog()") == {"2027-01-02": True}
    saved = app.js("({...localStorage})")
    app.close()

    later = App(browser, now="2027-01-08T20:00:00", storage=saved)  # Friday of the same week
    assert later.js("dayCheckedCount(0).done") == total
    later.close()
    later = App(browser, now="2027-01-09T20:00:00", storage=saved)  # next Saturday
    assert later.js("dayCheckedCount(0).done") == 0
    assert later.js("getCompletionLog()") == {"2027-01-02": True}
    later.close()

    old = App(browser, profile(), storage={f"check-0-{i}": "true" for i in range(total)})  # from version 3.0
    assert old.js("dayCheckedCount(0).done") == 0
    old.close()


def test_date_after_midnight(browser):
    app = App(browser, profile(), now="2027-01-03T00:30:00")
    assert app.js("dateKey()") == "2027-01-03"
    assert app.page.input_value("#wdate") == "2027-01-03"
    app.close()


def test_rest_timer(browser):
    app = App(browser, profile())
    app.js("renderDay(1)")
    button = app.page.query_selector(".timerbtn")
    assert "90" in button.inner_text()  # bench press rests 90 to 150 seconds
    button.click()
    app.js("addRestTime('1-0')")
    app.page.clock.fast_forward(119_000)
    assert button.inner_text().endswith("00:01")
    app.page.clock.fast_forward(2_000)
    assert "✅" in button.inner_text()
    app.close()


def test_session_keeps_the_screen_on(browser):
    app = App(browser, profile())
    app.page.click("#sessionTimerBtn")
    app.page.clock.fast_forward(600_000)
    app.page.click("#sessionTimerBtn")
    assert app.js("getWorkoutLog()[0].durationSec") == 600
    assert app.js("calls.filter(c => c[0] === 'keepScreenOn').map(c => c[1])") == [False, True, False]
    app.close()


def test_sets_and_next_load(browser):
    app = App(browser, profile())
    app.page.fill("#sw-0-0", "40"); app.page.fill("#sr-0-0", "12"); app.page.fill("#srir-0-0", "2")
    app.page.click("#day .setlog button >> nth=0")
    assert "41 كجم" in app.text("#suggest-0-0")
    app.page.fill("#sw-0-1", "0"); app.page.fill("#sr-0-1", "15"); app.page.fill("#srir-0-1", "1")
    app.page.click("#day .setlog button >> nth=1")  # body weight
    assert len(app.js("getSetLogs()")) == 2 and not app.dialogs
    app.js("renderDay(0)")
    assert app.page.input_value("#sw-0-0") == "40"
    app.close()


def test_replace_exercise_and_undo(browser):
    app = App(browser, profile())
    original = app.text(".exercise-name-en")
    app.answers = ["""Farmer's <img src=x onerror=alert(1)> "Walk\""""]
    app.js("replaceExercise(0, 0, '')")
    assert "Farmer's <img" in app.text(".exercise-name-en") and len(app.dialogs) == 1
    first = app.page.query_selector("#day .exercise")
    assert first.query_selector("img") is None  # no wrong picture
    app.page.click("text=↩️ التمرين الأصلي")
    assert app.text(".exercise-name-en") == original
    app.close()


def test_weights(browser):
    app = App(browser, profile())
    app.js("showScreen('weight')")
    for date, value in (("2026-12-20", "79"), ("2026-12-27", "90"), ("2027-01-02", "81")):
        app.page.fill("#wdate", date); app.page.fill("#wvalue", value)
        app.page.fill("#wnote", "<b id=bad>note</b>")
        app.js("addWeight()")
    assert app.page.query_selector("#bad") is None
    assert app.js("getProfile().highestWeight") == 90
    app.js("deleteWeight(1)")  # a typing mistake must not stay as the highest weight
    assert app.js("[getProfile().highestWeight, getProfile().currentWeight]") == [81, 81]
    app.shot("progress")
    app.close()


def test_safe_targets(browser):
    app = App(browser, profile())
    get = "p => computeRecommendation({...getProfile(), ...p})"
    assert app.js(get, {"goal": "gain"})["calories"] > app.js(get, {"goal": "lose"})["calories"]
    for person in ({"goal": "lose", "currentWeight": 50}, {"goal": "lose", "age": 15}, {"goal": "gain", "age": 15}):
        result = app.js(get, person)
        assert result["caution"] and abs(result["calories"] - result["tdee"]) <= 5, result
    small = app.js(get, {"goal": "lose", "gender": "female", "height": 150, "currentWeight": 45, "age": 60})
    assert small["calories"] >= 10 * 45 + 6.25 * 150 - 5 * 60 - 161 - 5
    app.close()


def test_assistant(browser):
    app = App(browser, profile())
    ask = "q => {aiQuestion.value = q; askAI(); return aiAnswer.textContent}"
    assert "الصدر في خطتك" in app.js(ask, "ما أفضل طريقة لتطوير تمرين الصدر؟")
    for question in ("عندي ألم في الصدر", "حاسس بضيق تنفس", "ضهري بيوجعني"):
        assert "طبيب" in app.js(ask, question), question
    app.js("showScreen('ai')")
    app.js(ask, "ما أفضل طريقة لتطوير تمرين الصدر؟")
    app.shot("ai")
    app.close()


def test_backup(browser):
    photo = "data:image/jpeg;base64," + "A" * 400_000
    app = App(browser, profile(), storage={"progressPhotos": json.dumps([{"date": "2027-01-01", "data": photo}])})
    app.answers = ["correct horse"]
    app.js("exportBackup()")
    name, text = app.js("calls.find(c => c[0] === 'saveBackup').slice(1)")
    assert name == "iron-ascent-2027-01-02.backup" and "Test" not in text and len(text) < 2_000_000
    before = app.js("({...localStorage})")
    app.close()

    file = {"name": name, "mimeType": "application/octet-stream", "buffer": text.encode()}
    other = App(browser, profile(name="Other"))
    other.answers = ["wrong password"]
    other.page.set_input_files("#backupFile", file)
    other.page.wait_for_function("document.title")
    while len(other.dialogs) < 2:
        other.page.wait_for_timeout(100)
    assert other.js("getProfile().name") == "Other"
    other.answers = ["correct horse", True]
    with other.page.expect_navigation():
        other.page.set_input_files("#backupFile", file)
    other.page.wait_for_function("typeof getProfile === 'function' && getProfile().name === 'Test'")
    after = other.js("({...localStorage})")
    assert after["progressPhotos"] == before["progressPhotos"]
    other.close()


def test_backup_from_version_3_0(browser):
    app = App(browser, profile())
    data = app.js("""async () => {
      const e = new TextEncoder(), s = crypto.getRandomValues(new Uint8Array(16)), i = crypto.getRandomValues(new Uint8Array(12));
      const k = await backupKey('secret1', s, 120000, 'encrypt');
      const d = await crypto.subtle.encrypt({name: 'AES-GCM', iv: i}, k, e.encode('{"a":"1"}'));
      const text = 'IRONASCENT-BACKUP:' + btoa(JSON.stringify({v: 1, s: [...s], i: [...i], d: [...new Uint8Array(d)]}));
      return decryptBackup(text, 'secret1');
    }""")
    assert data == {"a": "1"}
    app.close()


def test_android_calls(browser):
    app = App(browser, profile(), storage={"mealReminders": json.dumps({"3": {"time": "09:00", "enabled": True}})})
    calls = app.js("calls")
    assert ["scheduleWorkoutReminder", "18:00"] in [c[:2] for c in calls]
    assert next(c for c in calls if c[0] == "scheduleWorkoutReminder")[3] == "0,1,2,4,5"
    assert ["scheduleMealReminder", 3, "09:00"] in [c[:3] for c in calls]  # also after a restored backup
    week = json.loads(next(c for c in calls if c[0] == "updateWidget")[1])
    assert len(week) == 7 and "Rest Day" in week[3]
    app.close()


def test_back_button(browser):
    app = App(browser, profile())
    assert app.js("onAndroidBack()") is False
    app.page.click(".ex-img >> nth=0")
    assert app.js("onAndroidBack()") is True and not app.page.is_visible("#lightbox")
    app.js("showScreen('profile')")
    app.shot("profile")
    assert app.js("onAndroidBack()") is True and app.page.is_visible("#screen-workout")
    app.close()


def test_search_asks_once(browser):
    app = App(browser, profile())
    app.answers = [False]
    app.page.click("text=بحث فيديو >> nth=0")
    assert not app.js("calls.some(c => c[0] === 'openWebSearch')")
    app.page.click("text=بحث فيديو >> nth=0")
    app.page.click("text=بحث فيديو >> nth=0")
    assert len(app.dialogs) == 2 and app.js("calls.filter(c => c[0] === 'openWebSearch').length") == 2
    app.close()


def test_onboarding(browser):
    app = App(browser)
    app.shot("onboarding")
    app.page.fill("#onName", "Sara"); app.page.select_option("#onGender", "female")
    app.page.fill("#onAge", "3"); app.page.fill("#onHeight", "165"); app.page.fill("#onWeight", "60")
    app.page.click("#onNext")
    assert len(app.dialogs) == 1  # age 3 is refused
    app.page.fill("#onAge", "30")
    for _ in range(3):
        app.page.click("#onNext")
    assert app.js("getProfile().name") == "Sara" and app.page.is_visible("#screen-workout")
    app.js("showScreen('nutrition')")
    app.shot("nutrition")
    app.close()


def test_no_sideways_scroll(browser):
    app = App(browser, profile())
    for width in (320, 390):
        app.page.set_viewport_size({"width": width, "height": 800})
        for screen in ("workout", "nutrition", "weight", "ai", "profile"):
            app.js("s => showScreen(s)", screen)
            assert app.js("document.documentElement.scrollWidth") <= width, (screen, width)
    app.close()


if __name__ == "__main__":
    failed = 0
    with sync_playwright() as playwright:
        chrome = playwright.chromium.launch()
        for name, test in list(globals().items()):
            if not name.startswith("test_"):
                continue
            try:
                test(chrome)
                print("PASS", name)
            except Exception as error:  # report every test, then fail
                failed += 1
                print("FAIL", name, "-", type(error).__name__, str(error)[:600])
        chrome.close()
    sys.exit(1 if failed else 0)
