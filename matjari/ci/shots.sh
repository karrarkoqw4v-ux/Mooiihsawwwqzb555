#!/usr/bin/env bash
# يلتقط لقطات حقيقية من التطبيق على المحاكي (بيانات تجريبية محلية عبر extras، بدون أي كلمة سر)
set -e
OUT=${1:-shots}; mkdir -p "$OUT"
adb install -r matjari/app/build/outputs/apk/debug/app-debug.apk
adb shell settings put global window_animation_scale 0; adb shell settings put global transition_animation_scale 0; adb shell settings put global animator_duration_scale 0
shot() { # name screen theme admin arg scroll
  adb shell am start -S -n com.matjari.app/.MainActivity --es demo_screen "$2" --ei demo_theme "$3" --ez demo_admin "${4:-false}" --es demo_arg "${5:--}" >/dev/null
  sleep 9
  for _ in $(seq 1 ${6:-0}); do adb shell input swipe 540 1900 540 500 500; sleep 1; done
  adb exec-out screencap -p > "$OUT/$1.png"
}
for s in welcome login signup email setup; do shot $s $s 0; done
shot broadcast home 0 false ad; shot home_0 home 0; shot home_1 home 1; shot home_2 home 2
shot browse browse 0; shot product product 0; shot cart cart 0; shot checkout checkout 0; shot orders orders 0
shot wallet_0 wallet 0 false; shot wallet_flip wallet 0 false flip; shot wallet_2 wallet 2
shot wallet_scroll wallet 0 false - 1
shot addfunds addfunds 0; shot transfer transfer 0; shot gifts gifts 0; shot earn earn 0
shot chat_admin chat 0 false local_nnnnyl; shot userinfo userinfo 0 false local_nnnnyl; shot chats chats 0
shot receipt receipt 0 false l1; shot adm_broadcasts adm_broadcasts 0 true; shot profile profile 0; shot settings settings 0; shot settings2 settings 0 false - 1; shot settings3 settings 0 false - 2
# لوحة المسؤول
shot admin admin 0 true; shot admin2 admin 0 true - 1
shot adm_money adm_money 0 true; shot adm_users adm_users 0 true; shot adm_user adm_user 0 true local_rayan
shot adm_orders adm_orders 0 true; shot adm_products adm_products 0 true; shot adm_internal adm_internal 0 true; shot adm_external adm_external 0 true
shot adm_earn adm_earn 0 true; shot adm_stats adm_stats 0 true; shot adm_tools adm_tools 0 true; shot adm_gifts adm_gifts 0 true
shot adm_coupons adm_coupons 0 true; shot adm_reports adm_reports 0 true; shot adm_activity adm_activity 0 true; shot addfunds addfunds 0 false; shot admin_home admin 0 true
shot updates updates 0 false; shot gifts gifts 0 false; shot adm_cats adm_cats 0 true
shot admin_chats chats 0 true; shot admin_chat chat 0 true local_rayan; shot admin_home home 1 true; shot admin_theme2 admin 2 true
lshot() { adb shell am start -S -n com.matjari.app/.MainActivity --es demo_screen "$2" --ei demo_theme "$3" --es demo_look "$4" --ez demo_admin "${6:-false}" --es demo_arg "${5:--}" >/dev/null; sleep 8; adb exec-out screencap -p > "$OUT/$1.png"; }
for f in 0 1 2 3 4 5; do lshot ad$f admin $((f+1)) "$f,$f,$f,0,0,$f,$f" - true; lshot pr$f profile $((f+3)) "$f,$(( (f+2)%9 )),$f,0,0,$f,0"; lshot or$f orders $((f+7)) "$f,$f,$f,0,0,$f,0"; done
lshot nav6a home 0 "6,0,0,0,0,0,0"; lshot nav6b browse 0 "6,0,0,0,0,0,0"; lshot nav6c chats 0 "6,0,0,0,0,0,0" - true
lshot set6 settings 0 "6,0,0,0,0,0,0"
G="7,9,6,0,0,0,6"; lshot gl_home home 15 "$G"; lshot gl_wallet wallet 15 "$G"; lshot gl_product product 15 "$G"; lshot gl_cart cart 15 "$G"; lshot gl_checkout checkout 15 "$G"; lshot gl_chat chat 15 "$G" local_nnnnyl; lshot gl_chats chats 15 "$G"; lshot gl_settings settings 15 "$G"; lshot gl_browse browse 15 "$G"; lshot gl_orders orders 15 "$G"; lshot gl_profile profile 15 "$G"; lshot gl_welcome welcome 15 "$G"; lshot gl_login login 15 "$G"; lshot gl_light home 16 "$G"; lshot gl_lightw wallet 16 "$G"
adb logcat -d -s AndroidRuntime:E > "$OUT/crash.txt" || true
ls "$OUT"
