import sys
CSS="""
@font-face{font-family:Cairo;font-weight:400;src:url(fonts/cairo-arabic-400-normal.woff2)}
@font-face{font-family:Cairo;font-weight:600;src:url(fonts/cairo-arabic-600-normal.woff2)}
@font-face{font-family:Cairo;font-weight:700;src:url(fonts/cairo-arabic-700-normal.woff2)}
@font-face{font-family:Cairo;font-weight:800;src:url(fonts/cairo-arabic-800-normal.woff2)}
*{box-sizing:border-box;margin:0;padding:0}
body{font-family:Cairo;direction:rtl;background:#e9e2d8;padding:30px;display:flex;gap:30px;justify-content:center;width:1260px}
.cap{text-align:center;font-weight:800;font-size:20px;color:#3b2c22;margin-bottom:10px}
.ph{width:380px;height:800px;border-radius:44px;background:#F5EFE4;position:relative;overflow:hidden;box-shadow:0 18px 50px #0004;border:9px solid #1b1612;color:#2B2420}
.ph.d{background:#1D1A17;color:#F6EFE6}
:root{--acc:#C9633F;--a1:#E07F58;--a2:#C4573A}
.g{background:linear-gradient(135deg,var(--a1),var(--a2))}
.glass{background:#FFFCF7e0;border-radius:24px;box-shadow:0 4px 16px #5a3a2a14}
.d .glass{background:#FFF5EB17}
.m{opacity:.62;font-size:13px}.b{font-weight:800}
.av{border-radius:50%;background:#fff;display:flex;align-items:center;justify-content:center;font-weight:800;color:#C9633F;border:4px solid #fff}
.d .av{border-color:#1D1A17}
.pill{display:inline-flex;align-items:center;gap:6px;padding:9px 16px;border-radius:16px;background:#fff9;font-weight:800;font-size:14px}
.d .pill{background:#FFF5EB1f}
.btn{display:flex;align-items:center;justify-content:center;gap:8px;border-radius:18px;padding:13px;font-weight:800;color:#fff}
.sheet{position:absolute;left:0;right:0;bottom:0;background:#FFFAF3;border-radius:30px 30px 0 0;padding:16px 18px 24px;box-shadow:0 -10px 40px #0005}
.d .sheet{background:#2A2420}
.dim{position:absolute;inset:0;background:#0007}
.inp{border-radius:18px;background:#0000000a;border:1px solid #0000001a;padding:14px;font-size:15px}
.d .inp{background:#FFFFFF12;border-color:#FFFFFF1f}
.tile{flex:1;border-radius:18px;padding:12px 4px;text-align:center;font-weight:800;font-size:13px;background:#fff;box-shadow:0 2px 8px #0001}
.d .tile{background:#FFFFFF14}
.ic{width:44px;height:44px;border-radius:15px;display:flex;align-items:center;justify-content:center;margin:0 auto 5px;font-size:22px}
.row{display:flex;align-items:center;gap:10px}
.sw{width:48px;height:28px;border-radius:14px;background:#C9633F;position:relative}.sw i{position:absolute;top:3px;left:3px;width:22px;height:22px;border-radius:50%;background:#fff}.sw.off{background:#b9c2d0}.sw.off i{left:23px}
.status{height:34px;display:flex;justify-content:space-between;padding:10px 24px 0;font-size:13px;font-weight:700}
"""
def phone(inner,dark=False,cap=""):
    return f'<div><div class="cap">{cap}</div><div class="ph {"d" if dark else ""}"><div class="status"><span>٤:٤٩</span><span>▂▄▆ ٤١٪</span></div>{inner}</div></div>'
def page(phs,out,title):
    open(out+'.html','w').write(f'<html><head><meta charset=utf-8><style>{CSS}</style></head><body>{"".join(phs)}</body></html>')
LOGO='<div class="av" style="width:{s}px;height:{s}px;font-size:{f}px;{x}">ض</div>'
def logo(s,f=30,x=''):return LOGO.format(s=s,f=f,x=x)
BODY="شرح الدرس الأول: المبتدأ والخبر — راجعوا الصفحات ٢٠ إلى ٢٥ وحلّوا الأسئلة، وغداً نناقشها بالحصة."
# ================= A: فيسبوك/انستغرام =================
def A_main():
    return f'''<div class="g" style="height:190px;position:relative;margin-top:-34px"><div style="position:absolute;top:44px;right:14px" class="pill">›</div><div style="position:absolute;bottom:10px;left:12px" class="pill">📷 غلاف</div></div>
<div style="padding:0 18px;margin-top:-46px;position:relative">{logo(92,34,"border-color:#F5EFE4")}
<div class="row" style="margin-top:8px"><div class="b" style="font-size:22px;flex:1">اللغة العربية - الثالث متوسط</div><span style="color:#3a9be8;font-size:22px">✔</span></div>
<div class="m">c.m/wios · الثالث متوسط · حسين احمد موجد</div><div style="margin-top:6px;font-size:14px">التحاضير والواجبات والاختبارات</div>
<div class="row" style="margin:12px 0;gap:0;justify-content:space-around;text-align:center"><div><div class="b" style="font-size:19px">19</div><div class="m">مشترك</div></div><div><div class="b" style="font-size:19px">8</div><div class="m">منشور</div></div><div><div class="b" style="font-size:19px">5</div><div class="m">وسائط</div></div></div>
<div class="row"><div class="btn g" style="flex:1">+ منشور جديد</div><div class="btn" style="background:#fff;color:#2B2420;flex:1;box-shadow:0 2px 8px #0001">⚙ تعديل القناة</div></div>
<div class="row" style="margin:14px 0 8px;border-bottom:1px solid #0001"><div class="b" style="padding:8px 14px;color:#C9633F;border-bottom:3px solid #C9633F">المنشورات</div><div class="m b" style="padding:8px 14px">الوسائط</div><div class="m b" style="padding:8px 14px">الروابط</div></div>
<div class="glass" style="padding:14px"><div class="row"><div class="av" style="width:40px;height:40px;font-size:16px;border-width:2px">ض</div><div style="flex:1"><div class="b" style="font-size:15px">حسين احمد موجد</div><div class="m" style="font-size:12px">قبل ساعتين</div></div><span class="m">⋯</span></div><div style="margin:8px 0;font-size:14.5px">{BODY}</div><div style="height:120px;border-radius:16px" class="g"></div><div class="row m" style="margin-top:8px;justify-content:space-around;font-weight:700"><span>👍 تفاعل</span><span>💬 تعليق</span><span>↗ مشاركة</span></div></div></div>'''
def A_post():
    return A_main()+f'''<div class="dim"></div><div class="sheet"><div style="width:44px;height:5px;border-radius:9px;background:#0003;margin:0 auto 12px"></div><div class="b" style="font-size:20px;margin-bottom:10px">منشور جديد</div><div class="inp" style="height:120px;color:#0008">اكتب منشورك هنا…</div>
<div class="row" style="margin:12px 0"><div class="tile"><div class="ic" style="background:#E6F0FF">🖼</div>صورة</div><div class="tile"><div class="ic" style="background:#FFE7E0">🎬</div>فيديو</div><div class="tile"><div class="ic" style="background:#E5F7EC">📎</div>ملف</div></div>
<div class="btn g" style="font-size:17px">نشر</div></div>'''
def A_edit():
    return f'''<div style="padding:8px 18px"><div class="row" style="margin:8px 0 14px"><div class="pill">›</div><div class="b" style="font-size:22px">تعديل القناة</div></div>
<div class="g" style="height:110px;border-radius:24px;position:relative"><div class="pill" style="position:absolute;bottom:10px;left:10px">📷 تغيير الغلاف</div><div style="position:absolute;bottom:-36px;right:18px">{logo(76,28)}</div></div>
<div style="height:42px"></div><div class="glass" style="padding:14px"><div class="inp">اللغة العربية - الثالث متوسط</div><div class="inp" style="margin-top:8px">التحاضير والواجبات والاختبارات</div><div class="inp" style="margin-top:8px">📌 رسالة مثبّتة (اختياري)</div></div>
<div class="b" style="margin:12px 4px 6px">الصف اللي تظهر له القناة</div><div class="row">{"".join(f'<div class="pill" style="{"background:#C9633F;color:#fff" if i==3 else "background:#fff"};flex:1;justify-content:center;padding:9px 0">{t}</div>' for i,t in enumerate(["الكل","١","٢","٣","٤"]))}</div>
<div class="glass" style="padding:6px 14px;margin-top:12px">{"".join(f'<div class="row" style="padding:10px 0;border-bottom:1px solid #0000000d"><div style="flex:1"><div class="b" style="font-size:15px">{t}</div><div class="m" style="font-size:12px">{s}</div></div><div class="sw {o}"><i></i></div></div>' for t,s,o in [("تعليقات الطلاب","يقدر الطالب يعلّق ويسأل",""),("التفاعلات","👍 ❤️ 🔥",""),("عدد المشتركين","ظاهر",""),("عدد المشاهدات","مخفي عن الطلاب","off")])}</div>
<div class="btn g" style="margin-top:14px">حفظ</div><div class="b" style="text-align:center;color:#d03a2e;margin-top:10px">حذف القناة</div></div>'''
# ================= B: تيليغرام =================
def B_main():
    bub=lambda t,tm:f'<div style="max-width:84%;background:#fff;border-radius:20px 20px 20px 6px;padding:10px 14px;margin:8px 12px;box-shadow:0 2px 8px #0001;font-size:14.5px">{t}<div class="m" style="font-size:11px;text-align:left;margin-top:4px">👁 17 · {tm}</div></div>'
    return f'''<div class="glass" style="border-radius:0 0 26px 26px;padding:10px 14px 12px;margin-top:-4px"><div class="row"><div class="pill" style="padding:8px 12px">›</div>{logo(46,18,"border-width:2px")}<div style="flex:1"><div class="b" style="font-size:16px">اللغة العربية - الثالث <span style="color:#3a9be8">✔</span></div><div class="m" style="font-size:12px">19 مشترك · c.m/wios</div></div><div class="pill" style="padding:8px 12px">⚙</div></div></div>
<div style="background:#C9633F18;margin:10px 12px;border-radius:14px;padding:9px 12px;font-size:13.5px" class="row">📌 <span>الامتحان يوم الأحد، راجعوا الدروس 1-4</span></div>
<div class="m" style="text-align:center;margin:6px 0;font-size:12px">اليوم</div>{bub(BODY,"٩:١٥")}
<div style="max-width:84%;background:#fff;border-radius:20px 20px 20px 6px;margin:8px 12px;box-shadow:0 2px 8px #0001;overflow:hidden"><div class="g" style="height:150px;display:flex;align-items:center;justify-content:center;color:#fff;font-size:44px">▶</div><div style="padding:10px 14px;font-size:14.5px">شرح الدرس الثاني بالفيديو<div class="m" style="font-size:11px;margin-top:4px">🎬 lesson2.mp4 · 18 م.ب</div></div></div>
{bub("ملف الأسئلة الوزارية 📎 PDF","٩:٤٠")}
<div style="position:absolute;bottom:0;left:0;right:0;padding:10px 12px 22px" class="glass"><div class="row"><div class="g" style="width:48px;height:48px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-size:20px">➤</div><div class="inp" style="flex:1;color:#0007;border-radius:24px">اكتب منشوراً…</div><div style="width:46px;height:46px;border-radius:50%;background:#fff;display:flex;align-items:center;justify-content:center;font-size:24px;color:#C9633F;box-shadow:0 2px 8px #0002">＋</div></div></div>'''
def B_post():
    return B_main()+'''<div class="dim" style="bottom:90px"></div><div class="glass" style="position:absolute;right:14px;bottom:96px;width:210px;padding:8px;background:#FFFCF7;border-radius:22px;box-shadow:0 10px 30px #0004">'''+"".join(f'<div class="row" style="padding:11px 10px"><div class="ic" style="margin:0;width:38px;height:38px;font-size:18px;background:{c}">{e}</div><div class="b">{t}</div></div>' for e,t,c in [("🖼","صورة","#E6F0FF"),("🎬","فيديو","#FFE7E0"),("📎","ملف","#E5F7EC"),("📊","استفتاء","#F1E8FF")])+'</div>'
def B_edit():
    row=lambda e,t,s,c:f'<div class="row" style="padding:12px 0;border-bottom:1px solid #0000000d"><div class="ic" style="margin:0;width:40px;height:40px;font-size:18px;background:{c}">{e}</div><div style="flex:1"><div class="b" style="font-size:15px">{t}</div><div class="m" style="font-size:12px">{s}</div></div><span class="m">›</span></div>'
    return f'''<div style="text-align:center;padding:10px 18px"><div class="row" style="margin-bottom:6px"><div class="pill">›</div><div style="flex:1" class="b">معلومات القناة</div><div class="pill g" style="color:#fff;background:linear-gradient(135deg,#E07F58,#C4573A)">حفظ</div></div>{logo(100,38,"margin:8px auto;box-shadow:0 6px 20px #0003")}<div style="color:#C9633F;font-weight:800">تغيير الصورة</div><div class="b" style="font-size:21px;margin-top:6px">اللغة العربية - الثالث متوسط</div><div class="m">c.m/wios</div></div>
<div style="padding:0 18px"><div class="glass" style="padding:4px 14px">{row("✏️","الاسم والوصف","اللغة العربية…","#FFF1D6")}{row("🖼","خلفية القناة","اختيار الصورة والقياس","#E6F0FF")}{row("📌","رسالة مثبّتة","بأعلى القناة","#FFE7E0")}{row("🎓","الصف المستهدف","الثالث متوسط","#E5F7EC")}{row("🔗","رابط القناة","c.m/wios","#F1E8FF")}</div>
<div class="glass" style="padding:4px 14px;margin-top:12px">{row("💬","التعليقات","مفعّلة","#E6F0FF")}{row("🙂","التفاعلات","مفعّلة","#FFF1D6")}{row("👥","المشتركين (19)","عرض وإزالة","#E5F7EC")}{row("👁","إخفاء الأعداد","المشتركين والمشاهدات","#F1E8FF")}</div><div class="b" style="text-align:center;color:#d03a2e;margin-top:14px">حذف القناة</div></div>'''
# ================= C: بطاقات داكنة عصرية =================
def C_main():
    return f'''<div style="padding:8px 14px"><div class="row" style="margin-bottom:10px"><div class="pill">›</div><div style="flex:1"></div><div class="pill">⚙ تعديل</div><div class="pill">↗</div></div>
<div class="g" style="border-radius:30px;padding:18px;color:#fff;position:relative;overflow:hidden"><div style="position:absolute;width:160px;height:160px;border-radius:50%;background:#fff2;left:-40px;bottom:-60px"></div><div class="row">{logo(70,26,"border-color:#fff4")}<div style="flex:1"><div class="b" style="font-size:20px;line-height:1.3">اللغة العربية - الثالث متوسط</div><div style="opacity:.85;font-size:13px">c.m/wios · حسين احمد موجد ✔</div></div></div>
<div class="row" style="margin-top:14px;gap:8px">{"".join(f'<div style="flex:1;background:#fff3;border-radius:16px;padding:8px;text-align:center"><div class="b" style="font-size:18px">{n}</div><div style="font-size:12px;opacity:.9">{l}</div></div>' for n,l in [("19","مشترك"),("8","منشور"),("5","وسائط"),("142","مشاهدة")])}</div></div>
<div class="glass" style="margin-top:12px;padding:12px 14px;border-right:5px solid #E07F58;border-radius:18px"><div class="m" style="font-size:12px">📌 مثبّت</div><div style="font-size:14.5px;margin-top:2px">الامتحان يوم الأحد، راجعوا الدروس 1-4</div></div>
<div class="row" style="margin:14px 0 8px"><div class="pill g" style="color:#fff;background:linear-gradient(135deg,#E07F58,#C4573A)">الكل</div><div class="pill">📷 صور</div><div class="pill">🎬 فيديو</div><div class="pill">📎 ملفات</div></div>
<div class="glass" style="padding:14px"><div class="row"><div class="av" style="width:38px;height:38px;font-size:15px;border-width:2px">ض</div><div style="flex:1"><div class="b" style="font-size:14.5px">حسين احمد موجد</div><div class="m" style="font-size:12px">قبل ساعتين · 👁 17</div></div></div><div style="margin:8px 0;font-size:14.5px">{BODY}</div><div class="row" style="gap:6px"><div class="pill">👍 12</div><div class="pill">❤️ 5</div><div class="pill">💬 3</div></div></div></div>
<div class="g" style="position:absolute;left:18px;bottom:22px;height:58px;padding:0 22px;border-radius:30px;display:flex;align-items:center;gap:8px;color:#fff;font-weight:800;box-shadow:0 8px 24px #c4573a88">＋ منشور جديد</div>'''
def C_post():
    return C_main()+f'''<div class="dim"></div><div class="sheet" style="padding-bottom:22px"><div style="width:44px;height:5px;border-radius:9px;background:#fff4;margin:0 auto 12px"></div><div class="row" style="margin-bottom:10px">{logo(40,16,"border-width:2px")}<div><div class="b">منشور جديد</div><div class="m" style="font-size:12px">يوصل لـ 19 مشترك</div></div></div><div class="inp" style="height:96px;color:#fff8">اكتب منشورك أو وصف الفيديو…</div>
<div class="row" style="margin:12px 0;background:#FFFFFF12;border-radius:16px;padding:10px">🎬 <div style="flex:1;font-size:14px" class="b">lesson2.mp4</div><div class="m">18 م.ب · ✕</div></div>
<div class="row" style="gap:8px">{"".join(f'<div class="pill" style="flex:1;justify-content:center;padding:12px 0">{t}</div>' for t in ["🖼 صورة","🎬 فيديو","📎 ملف","📊 استفتاء"])}</div><div class="btn g" style="margin-top:12px;font-size:17px">نشر الآن</div></div>'''
def C_edit():
    sec=lambda t,body:f'<div class="b" style="margin:12px 4px 6px;opacity:.7;font-size:13px">{t}</div><div class="glass" style="padding:4px 14px">{body}</div>'
    r=lambda t,s,on=None:f'<div class="row" style="padding:11px 0;border-bottom:1px solid #FFFFFF10"><div style="flex:1"><div class="b" style="font-size:15px">{t}</div><div class="m" style="font-size:12px">{s}</div></div>'+('' if on is None else f'<div class="sw {"" if on else "off"}"><i></i></div>')+'</div>'
    return f'''<div style="padding:8px 14px"><div class="row" style="margin-bottom:6px"><div class="pill">›</div><div class="b" style="font-size:22px">إعدادات القناة</div></div>
<div class="row glass" style="padding:14px;margin-top:6px">{logo(64,24,"border-width:2px")}<div style="flex:1"><div class="b">اللغة العربية - الثالث متوسط</div><div class="m" style="font-size:12px">اضغط لتغيير الصورة والقياس</div></div><div class="g" style="width:60px;height:44px;border-radius:12px"></div></div>
{sec("المعلومات",r("الاسم","اللغة العربية - الثالث متوسط")+r("الوصف","التحاضير والواجبات")+r("رسالة مثبّتة","الامتحان يوم الأحد")+r("رابط القناة","c.m/wios"))}
{sec("الظهور",r("الصف المستهدف","الثالث متوسط")+r("إخفاء عدد المشتركين","",False)+r("إخفاء عدد المشاهدات","",True))}
{sec("التفاعل",r("تعليقات الطلاب","",True)+r("التفاعلات","👍 ❤️ 🔥",True))}
<div class="btn g" style="margin-top:14px">حفظ التعديلات</div></div>'''
for key,name,fs,dark in [("A","الشكل الأول — صفحة مثل فيسبوك/انستغرام",(A_main,A_post,A_edit),False),("B","الشكل الثاني — قناة مثل تيليغرام",(B_main,B_post,B_edit),False),("C","الشكل الثالث — بطاقات عصرية (داكن)",(C_main,C_post,C_edit),True)]:
    caps=["صفحة القناة","منشور جديد","إعدادات القناة"]
    page([phone(f(),dark,f"{name.split('—')[0]}· {c}") for f,c in zip(fs,caps)],f"opt_{key}",name)
