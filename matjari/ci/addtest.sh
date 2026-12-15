#!/usr/bin/env bash
# اختبار تفاعلي: إضافة منتج داخل لوحة المسؤول (وضع محلي) ومراقبة أي انهيار
OUT=${1:-shots}; mkdir -p "$OUT"
tap_text() { adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml "$OUT/u.xml" >/dev/null 2>&1
  python3 - "$1" "$OUT/u.xml" > "$OUT/xy.txt" <<'PY'
import sys,re
t,f=sys.argv[1],sys.argv[2]; x=open(f,encoding='utf8').read()
edit=t.startswith("edit:"); t=t[5:] if edit else t
for n in re.findall(r'<node[^>]*>',x):
    g=lambda k:(re.search(k+r'="([^"]*)"',n) or [None,""])[1]
    b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
    if not b: continue
    txt=g('text')+" "+g('content-desc')
    if t in txt and (g('class').endswith("EditText") or not edit):
        a=list(map(int,b.groups())); print((a[0]+a[2])//2,(a[1]+a[3])//2); break
PY
  read -r X Y < "$OUT/xy.txt"; if [ -n "$X" ]; then adb shell input tap $X $Y; echo "tap '$1' $X $Y"; else echo "NOT FOUND: $1"; fi; sleep 2; }
adb logcat -c
adb shell am start -S -n com.matjari.app/.MainActivity --es demo_screen adm_cats --ei demo_theme 0 --ez demo_admin true --es demo_arg - >/dev/null; sleep 8
adb exec-out screencap -p > "$OUT/t1_cats.png"
tap_text "رشق"; adb exec-out screencap -p > "$OUT/t2_cat.png"
adb shell input tap 1000 215; sleep 2; adb exec-out screencap -p > "$OUT/t3_form.png"
tap_text "edit:اسم المنصة"; adb shell input text "TikTok"; sleep 1
tap_text "إضافة خدمة"; sleep 1; adb exec-out screencap -p > "$OUT/t4_service.png"
adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml "$OUT/u_form.xml" >/dev/null 2>&1
tap_text "edit:مثل: متابعين"; adb shell input text "followers"; sleep 1; tap_text "edit:5,000"; adb shell input text "5000"; sleep 1
adb exec-out screencap -p > "$OUT/t5_typed.png"
adb shell input swipe 540 2000 540 400 400; adb shell input swipe 540 2000 540 400 400; sleep 1
tap_text "حفظ"; sleep 3; adb exec-out screencap -p > "$OUT/t6_saved.png"
adb logcat -d -s AndroidRuntime:E > "$OUT/crash_add.txt" || true
echo "crash lines: $(grep -c FATAL "$OUT/crash_add.txt")"
