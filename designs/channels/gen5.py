import json
IC=json.load(open('icons.json'))
CSS="""
@font-face{font-family:Cairo;font-weight:400;src:url(fonts/cairo-arabic-400-normal.woff2)}
@font-face{font-family:Cairo;font-weight:600;src:url(fonts/cairo-arabic-600-normal.woff2)}
@font-face{font-family:Cairo;font-weight:700;src:url(fonts/cairo-arabic-700-normal.woff2)}
@font-face{font-family:Cairo;font-weight:800;src:url(fonts/cairo-arabic-800-normal.woff2)}
*{box-sizing:border-box;margin:0;padding:0}
:root{--bg:#F7F3EC;--sf:#FFFFFF;--ln:#E9E1D5;--tx:#26201B;--t2:#7A6F65;--ac:#C9633F;--ac2:#B4532F;--tint:#F7E6DC}
body{font-family:Cairo;direction:rtl;background:#DDD5C9;padding:30px;display:flex;gap:30px;justify-content:center;width:1260px;color:var(--tx)}
.cap{text-align:center;font-weight:800;font-size:19px;color:#3b2c22;margin-bottom:10px}
.ph{width:380px;height:800px;border-radius:44px;background:var(--bg);position:relative;overflow:hidden;box-shadow:0 18px 50px #0004;border:9px solid #1b1612}
.status{height:34px;display:flex;justify-content:space-between;padding:10px 24px 0;font-size:13px;font-weight:700}
svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.9;stroke-linecap:round;stroke-linejoin:round;flex:none}
.row{display:flex;align-items:center;gap:10px}
.m{color:var(--t2);font-size:12.5px}.b{font-weight:800}
.bar{display:flex;align-items:center;gap:10px;padding:8px 16px 10px}
.ib{width:40px;height:40px;border-radius:12px;background:var(--sf);border:1px solid var(--ln);display:flex;align-items:center;justify-content:center}
.h1{font-size:22px;font-weight:800;line-height:1.2}
.card{background:var(--sf);border:1px solid var(--ln);border-radius:18px}
.lbl{font-size:12.5px;font-weight:800;color:var(--t2);margin:18px 18px 7px}
.seg{display:flex;background:#EDE6DA;border-radius:13px;padding:3px;margin:0 16px}.seg div{flex:1;text-align:center;padding:8px 0;font-weight:700;font-size:13.5px;color:var(--t2);border-radius:10px}.seg .on{background:var(--sf);color:var(--tx);box-shadow:0 1px 3px #0002}
.tile{width:42px;height:42px;border-radius:12px;background:var(--tint);color:var(--ac);display:flex;align-items:center;justify-content:center;flex:none}
.badge{display:inline-flex;align-items:center;gap:5px;font-size:12px;font-weight:700;padding:4px 10px;border-radius:99px;background:var(--tint);color:var(--ac2)}
.badge.g{background:#E4F1E8;color:#2B7A4B}
.inp{background:var(--sf);border:1px solid var(--ln);border-radius:14px;padding:13px 14px;font-size:15px}
.btn{display:flex;align-items:center;justify-content:center;gap:8px;border-radius:15px;padding:14px;font-weight:800;font-size:16px;color:#fff;background:var(--ac)}
.btn.o{background:var(--sf);color:var(--ac2);border:1px solid var(--ln)}
.sw{width:46px;height:27px;border-radius:14px;background:var(--ac);position:relative;flex:none}.sw i{position:absolute;top:3px;left:3px;width:21px;height:21px;border-radius:50%;background:#fff}.sw.off{background:#CFC7BB}.sw.off i{left:22px}
.pg{height:6px;border-radius:9px;background:#EDE6DA;overflow:hidden;margin-top:7px}.pg div{height:100%;background:var(--ac);border-radius:9px}
.sep{height:1px;background:var(--ln)}
.foot{position:absolute;left:0;right:0;bottom:0;padding:12px 16px 20px;background:var(--bg);border-top:1px solid var(--ln)}
.dash{border:1.5px dashed #D9CDBD;border-radius:16px;background:#FBF8F3}
"""
def i(n,s=22,c='currentColor'):return f'<svg viewBox="0 0 24 24" style="width:{s}px;height:{s}px;color:{c}">'+"".join(f'<path d="{p}"/>' for p in IC[n])+'</svg>'
def flip(n,s=22):return f'<span style="display:inline-flex;transform:scaleX(-1)">{i(n,s)}</span>'
def tile(n,c=None):return f'<div class="tile">{i(n,21)}</div>'
def phone(inner,cap):return f'<div><div class="cap">{cap}</div><div class="ph"><div class="status"><span>٤:٤٩</span><span>٤١٪</span></div>{inner}</div></div>'
def page(phs,out):open(out+'.html','w').write(f'<html><head><meta charset=utf-8><style>{CSS}</style></head><body>{"".join(phs)}</body></html>')
def seg(items,on):return '<div class="seg">'+"".join(f'<div class="{"on" if k==on else ""}">{t}</div>' for k,t in enumerate(items))+'</div>'
def att(n,name,meta,prog=None,rm=False):
    return f'<div class="row" style="padding:10px 12px;border:1px solid var(--ln);border-radius:14px;background:var(--sf);margin-top:8px"><div class="tile" style="width:38px;height:38px">{i(n,19)}</div><div style="flex:1;min-width:0"><div class="b" style="font-size:14px">{name}</div><div class="m" style="font-size:12px">{meta}</div>'+(f'<div class="pg"><div style="width:{prog}%"></div></div>' if prog else '')+f'</div>'+(f'<div style="color:var(--t2)">{i("x",18)}</div>' if rm else '')+'</div>'
BACK=flip('back')
# ===== التحاضير =====
def P1():return f'''<div class="bar"><div class="ib">{BACK}</div><div style="flex:1"><div class="h1">التحاضير</div><div class="m">الفيزياء · الرابع والخامس</div></div></div>{seg(["تحاضيري","منشورة","منتهية"],0)}
<div style="padding:14px 16px 0"><div class="card row" style="padding:13px;border-style:dashed"><div class="tile">{i("plus",21)}</div><div style="flex:1"><div class="b" style="font-size:15px">تحضير جديد</div><div class="m">نص، صورة، فيديو أو ملف</div></div>{flip("back",18)}</div>
<div class="card" style="margin-top:12px"><div class="row" style="padding:14px 14px 4px"><div style="flex:1"><div class="b" style="font-size:16px">الفصل الرابع · الحرارة</div><div class="m">الرابع متوسط · قبل ساعتين</div></div><span class="badge g">{i("check",13)}باقي يومين</span></div>
<div style="padding:4px 14px 12px;font-size:14px;line-height:1.75;color:#4a403a">من تمدد السوائل إلى طرق انتقال الحرارة</div><div style="padding:0 14px 12px">{att("video","شرح_الحرارة.mp4","فيديو · 18 م.ب")}{att("file","ملزمة_الفصل_الرابع.pdf","ملف · 2.4 م.ب")}</div>
<div class="sep"></div><div class="row" style="padding:10px 14px;color:var(--t2);font-size:13px;font-weight:700"><span class="row" style="gap:5px">{i("eye",17)}31</span><span style="flex:1"></span><span class="row" style="gap:5px;color:var(--ac2)">{i("edit",17)}تعديل</span><span class="row" style="gap:5px;color:#C0392B;margin-right:14px">{i("trash",17)}حذف</span></div></div>
<div class="card" style="margin-top:12px"><div class="row" style="padding:14px"><div style="flex:1"><div class="b" style="font-size:16px">الفصل الثالث · الضغط</div><div class="m">الخامس · أمس</div></div><span class="badge">باقي 5 ساعات</span></div></div></div>'''
def P2():return f'''<div class="bar"><div class="ib">{i("x",20)}</div><div class="h1" style="flex:1">تحضير جديد</div></div>
<div class="lbl" style="margin-top:6px">الصف</div>{seg(["الرابع","الخامس","الاثنان"],0)}
<div class="lbl">العنوان والشرح</div><div style="padding:0 16px"><div class="inp b">الفصل الرابع · الحرارة</div><div class="inp m" style="margin-top:8px;height:84px;font-size:14.5px">اكتب الشرح أو الملاحظات للطلاب</div></div>
<div class="lbl">المرفقات</div><div style="padding:0 16px"><div class="dash row" style="padding:12px;gap:8px;justify-content:space-around">{"".join(f'<div style="text-align:center;color:var(--ac2);font-weight:800;font-size:13px"><div style="width:46px;height:46px;border-radius:14px;background:var(--tint);display:flex;align-items:center;justify-content:center;margin:0 auto 4px">{i(n,22)}</div>{t}</div>' for n,t in [("image","صورة"),("video","فيديو"),("file","ملف")])}</div>
{att("image","سبورة_الدرس.jpg","تم الرفع · 0.4 م.ب",rm=True)}{att("video","شرح_الحرارة.mp4","جاري الرفع 64% · 18 م.ب",64,True)}</div>
<div class="lbl">مدة النشر</div>{seg(["24 ساعة","48 ساعة","أسبوع","مفتوح"],1)}
<div class="foot"><div class="btn" style="opacity:.55">نشر التحضير</div><div class="m" style="text-align:center;margin-top:6px;font-size:12px">يتفعّل الزر لما يخلص رفع المرفقات</div></div>'''
def P3():return f'''<div class="bar"><div class="ib">{BACK}</div><div style="flex:1"><div class="h1">التحاضير</div><div class="m">الرابع متوسط</div></div></div><div class="row" style="gap:8px;padding:0 16px 12px">{"".join(f'<span class="badge" style="padding:7px 15px;font-size:13px;{"background:var(--tx);color:#fff" if k==0 else "background:var(--sf);border:1px solid var(--ln);color:var(--t2)"}">{t}</span>' for k,t in enumerate(["الكل","الفيزياء","الرياضيات","العربي"]))}</div>
<div style="padding:0 16px"><div class="card"><div class="row" style="padding:14px 14px 8px"><div class="tile" style="border-radius:50%;font-weight:800">أ</div><div style="flex:1"><div class="b" style="font-size:15px">الأستاذ احمد حسن حبيب</div><div class="m">الفيزياء · قبل ساعتين</div></div><span class="badge g">باقي يومين</span></div>
<div style="padding:0 14px"><div class="b" style="font-size:16.5px">الفصل الرابع · الحرارة</div><div style="font-size:14px;line-height:1.75;margin-top:3px;color:#4a403a">من تمدد السوائل إلى طرق انتقال الحرارة</div></div>
<div style="margin:12px 14px 0;height:156px;border-radius:14px;background:linear-gradient(135deg,#3b3029,#6b5446);position:relative"><div style="position:absolute;inset:0;display:flex;align-items:center;justify-content:center"><div style="width:54px;height:54px;border-radius:50%;background:#fff;color:var(--ac2);display:flex;align-items:center;justify-content:center">{i("video",24)}</div></div><div style="position:absolute;bottom:8px;right:10px;color:#fff;font-size:12px;font-weight:700">شرح_الحرارة.mp4 · 18 م.ب</div></div><div style="padding:0 14px 14px">{att("file","ملزمة_الفصل_الرابع.pdf","اضغط للفتح · 2.4 م.ب")}</div></div></div>'''
page([phone(P1(),"المدرّس · تحاضيري"),phone(P2(),"المدرّس · تحضير جديد"),phone(P3(),"الطالب · التحاضير")],"opt_P5")
# ===== القناة =====
def C1():return f'''<div style="height:128px;background:linear-gradient(135deg,#D98763,#B4532F);position:relative;margin-top:-34px"><div class="ib" style="position:absolute;top:46px;right:16px;background:#fff3;border-color:#fff3;color:#fff">{BACK}</div><div class="ib" style="position:absolute;top:46px;left:16px;background:#fff3;border-color:#fff3;color:#fff">{i("gear",20)}</div></div>
<div style="padding:0 16px;margin-top:-34px;position:relative;z-index:2"><div style="width:72px;height:72px;border-radius:20px;background:#fff;border:3px solid var(--bg);display:flex;align-items:center;justify-content:center;font-weight:800;font-size:28px;color:var(--ac)">ض</div>
<div class="row" style="margin-top:8px"><div class="h1" style="flex:1">اللغة العربية · الثالث متوسط</div><span style="color:#3A8FE0">{i("badge",22)}</span></div><div class="m" style="margin-top:2px">c.m/wios · الأستاذ حسين احمد موجد</div>
<div class="row" style="margin:12px 0;gap:0"><div style="flex:1"><span class="b" style="font-size:17px">19</span> <span class="m">مشترك</span></div><div style="flex:1"><span class="b" style="font-size:17px">8</span> <span class="m">منشور</span></div><div style="flex:1"><span class="b" style="font-size:17px">142</span> <span class="m">مشاهدة</span></div></div>
<div class="card row" style="padding:11px 13px;background:var(--tint);border-color:#F0D5C5;margin-bottom:12px"><span style="color:var(--ac2)">{i("mega",19)}</span><div style="font-size:13.5px;font-weight:600">الامتحان يوم الأحد، راجعوا الدروس 1-4</div></div></div>{seg(["المنشورات","الوسائط","الروابط"],0)}
<div style="padding:12px 16px 0"><div class="card"><div class="row" style="padding:13px 14px 6px"><div class="tile" style="border-radius:50%;width:38px;height:38px;font-weight:800">ض</div><div style="flex:1"><div class="b" style="font-size:14.5px">حسين احمد موجد</div><div class="m" style="font-size:12px">قبل ساعتين</div></div></div><div style="padding:0 14px 10px;font-size:14px;line-height:1.75;color:#4a403a">شرح الدرس الأول: المبتدأ والخبر، راجعوا الصفحات 20 إلى 25 وحلّوا الأسئلة.</div><div class="sep"></div><div class="row" style="padding:9px 14px;color:var(--t2);font-size:13px;font-weight:700;gap:20px"><span class="row" style="gap:5px">{i("like",17)}12</span><span class="row" style="gap:5px">{i("chat",17)}3</span><span style="flex:1"></span><span class="row" style="gap:5px">{i("share",17)}مشاركة</span></div></div></div>
<div style="position:absolute;left:16px;bottom:22px;height:54px;padding:0 20px;border-radius:16px;background:var(--ac);color:#fff;display:flex;align-items:center;gap:8px;font-weight:800;box-shadow:0 6px 18px #b4532f55">{i("plus",20)}منشور جديد</div>'''
def C2():return f'''<div class="bar"><div class="ib">{i("x",20)}</div><div style="flex:1"><div class="h1">منشور جديد</div><div class="m">يصل إلى 19 مشترك</div></div></div>
<div style="padding:8px 16px"><div class="inp m" style="height:150px;font-size:15px">اكتب منشورك، أو وصف الفيديو والملف</div></div>
<div class="lbl" style="margin-top:6px">إضافة</div><div style="padding:0 16px"><div class="dash row" style="padding:12px;gap:8px;justify-content:space-around">{"".join(f'<div style="text-align:center;color:var(--ac2);font-weight:800;font-size:13px"><div style="width:46px;height:46px;border-radius:14px;background:var(--tint);display:flex;align-items:center;justify-content:center;margin:0 auto 4px">{i(n,22)}</div>{t}</div>' for n,t in [("image","صورة"),("video","فيديو"),("file","ملف"),("poll","استفتاء")])}</div>{att("video","lesson2.mp4","جاري الرفع 82% · 18 م.ب",82,True)}</div>
<div class="lbl">خيارات</div><div style="padding:0 16px"><div class="card"><div class="row" style="padding:13px 14px"><span style="color:var(--ac2)">{i("mega",20)}</span><div class="b" style="flex:1;font-size:14.5px">تثبيت أعلى القناة</div><div class="sw off"><i></i></div></div><div class="sep"></div><div class="row" style="padding:13px 14px"><span style="color:var(--ac2)">{i("chat",20)}</span><div class="b" style="flex:1;font-size:14.5px">السماح بالتعليقات</div><div class="sw"><i></i></div></div></div></div>
<div class="foot"><div class="btn">نشر</div></div>'''
def C3():
    r=lambda n,t,s,end='':f'<div class="row" style="padding:12px 14px"><div class="tile" style="width:38px;height:38px">{i(n,19)}</div><div style="flex:1;min-width:0"><div class="b" style="font-size:14.5px">{t}</div><div class="m" style="font-size:12px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">{s}</div></div>{end or flip("back",17)}</div>'
    grp=lambda *rows:'<div style="padding:0 16px"><div class="card">'+'<div class="sep" style="margin-right:62px"></div>'.join(rows)+'</div></div>'
    return f'''<div class="bar"><div class="ib">{BACK}</div><div class="h1" style="flex:1">إعدادات القناة</div></div>
<div style="padding:4px 16px"><div class="card row" style="padding:12px 14px"><div style="width:62px;height:62px;border-radius:18px;background:var(--tint);color:var(--ac);font-weight:800;font-size:26px;display:flex;align-items:center;justify-content:center;position:relative">ض<div style="position:absolute;bottom:-5px;left:-5px;width:26px;height:26px;border-radius:50%;background:var(--ac);color:#fff;display:flex;align-items:center;justify-content:center;border:2px solid #fff">{i("edit",13)}</div></div><div style="flex:1"><div class="b">اللغة العربية · الثالث متوسط</div><div class="m">اضغط لتغيير الصورة</div></div></div></div>
<div class="lbl">المعلومات</div>{grp(r("edit","الاسم والوصف","اللغة العربية · الثالث متوسط"),r("image","خلفية القناة","اختيار القياس وتحريك الصورة"),r("mega","رسالة مثبّتة","الامتحان يوم الأحد"),r("link","رابط القناة","c.m/wios"),r("cap","الصف المستهدف","الثالث متوسط"))}
<div class="lbl">التفاعل والخصوصية</div>{grp(r("chat","تعليقات الطلاب","الطالب يكدر يعلّق ويسأل",'<div class="sw"><i></i></div>'),r("smile","التفاعلات","","<div class='sw'><i></i></div>"),r("users","إخفاء عدد المشتركين","",'<div class="sw off"><i></i></div>'),r("eye","إخفاء عدد المشاهدات","",'<div class="sw off"><i></i></div>'))}
<div class="lbl">الإدارة</div>{grp(r("user","المشتركون","19 مشترك · عرض وإزالة"))}
<div class="foot"><div class="row" style="gap:10px"><div class="btn" style="flex:1">حفظ</div><div class="btn o" style="color:#C0392B;width:56px;flex:none;padding:14px 0">{i("trash",21)}</div></div></div>'''
page([phone(C1(),"صفحة القناة"),phone(C2(),"منشور جديد"),phone(C3(),"إعدادات القناة")],"opt_C5")
