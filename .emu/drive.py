import re,subprocess,time,sys
from html import unescape
OUT='.emu/out'; PKG='com.ironascent.app'; n=0
def sh(c,check=False): return subprocess.run('adb '+c,shell=True,capture_output=True,text=True,timeout=90).stdout
def nodes():
    for _ in range(6):
        sh('shell uiautomator dump /sdcard/u.xml'); x=sh('shell cat /sdcard/u.xml')
        if '<node' in x: break
        time.sleep(2)
    r=[]
    for m in re.finditer(r'<node ([^>]*)>',x):
        a=dict(re.findall(r'([\w-]+)="([^"]*)"',m[1])); b=list(map(int,re.findall(r'\d+',a['bounds'])))
        r.append((unescape(a.get('text','')) or unescape(a.get('content-desc','')) or unescape(a.get('hint','')),a['class'].split('.')[-1],b,a))
    return r
def tap(b): sh(f'shell input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}'); time.sleep(1.5)
def find(t,cls=None):
    for x in sorted(nodes(),key=lambda x:(x[0]!=t,x[1]!='Button')):
        if t in x[0] and x[2][2]>x[2][0] and x[2][3]>x[2][1] and (not cls or x[1]==cls): return x
def click(t,cls=None,scroll=8):
    for i in range(scroll+1):
        x=find(t,cls)
        if x: tap(x[2]); print('tap',t,flush=True); return True
        sh('shell input swipe 540 1600 540 700 400'); time.sleep(1)
    print('NOT FOUND',t,[y[0] for y in nodes() if y[0]][:60],flush=True); return False
def shot(name):
    global n; n+=1; time.sleep(1); subprocess.run(f'adb exec-out screencap -p > {OUT}/{n:02d}-{name}.png',shell=True)
def top(): return 'com.ironascent.app' in sh('shell dumpsys activity activities | grep -m1 topResumedActivity')
sh('root'); time.sleep(4); sh('wait-for-device')
sh('shell settings put global hide_error_dialogs 1'); time.sleep(45); print(sh('install -r -g app.apk')); sh('logcat -c'); sh(f'shell am start -n {PKG}/.MainActivity'); time.sleep(20)
[tap(x[2]) for x in nodes() if x[0] in('Wait','Allow')]; time.sleep(3); shot('onboarding')
ed=[x for x in nodes() if x[1]=='EditText']; print('fields',[(x[0],x[2]) for x in ed])
def fill(x,v): tap(x[2]); sh(f'shell input text {v}'); time.sleep(.7)
fill(ed[0],'Ahmed'); shot('keyboard'); sh('shell input keyevent 111')
ed=[x for x in nodes() if x[1]=='EditText']
for x,v in zip(ed[1:4],('28','178','80')): fill(x,v)
sh('shell input keyevent 111'); time.sleep(1); shot('filled')
for i in range(3): click('التالي' if i<2 else 'اعتماد الخطة')
time.sleep(3); shot('workout'); sh('shell input swipe 540 1700 540 500 500'); time.sleep(1); shot('exercise'); 
sh('shell input swipe 540 500 540 2200 200'); sh('shell input swipe 540 500 540 2200 200')
click('حسابي',scroll=0); shot('profile'); print('in app',top()); sh('shell input keyevent 4'); time.sleep(2); print('after back 1 (expect True)',top()); shot('back')
click('الأكل',scroll=0); click('تفعيل كل'); time.sleep(1); al=sh('shell dumpsys alarm | grep -c "ironascent.*MealReminderReceiver\\|MealReminderReceiver"'); print('alarms mention',al); print(sh("shell dumpsys alarm | grep -A3 'RTC_WAKEUP.*ironascent' | head -30"))
print(sh(f'shell am broadcast -n {PKG}/.MealReminderReceiver --ei id 3')); time.sleep(2); sh('shell cmd statusbar expand-notifications'); time.sleep(2); shot('notification'); sh('shell cmd statusbar collapse'); time.sleep(1)
click('حسابي',scroll=0); click('حفظ نسخة مشفرة',scroll=14); shot('password')
e=[x for x in nodes() if x[1]=='EditText']; fill(e[-1],'correcthorse'); click('OK',scroll=0); time.sleep(6); shot('save-dialog'); click('SAVE',scroll=0) or click('Save',scroll=0); time.sleep(4); shot('saved'); print('files',sh('shell ls -la /sdcard/Download /sdcard/Documents'))
print('back in app',top()); sh('shell input keyevent 4'); time.sleep(1.5); sh('shell input keyevent 4'); time.sleep(2); print('after 2 backs (expect False)',top())
sh(f'shell am start -n {PKG}/.MainActivity'); time.sleep(5); shot('restart')
print('CRASHES:',sh('logcat -d -s AndroidRuntime:E')[-3000:]); print('JS:',sh('logcat -d | grep -i "chromium.*CONSOLE" | tail -20'))
