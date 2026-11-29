const D = window.DATA;
const G = window.IONICONS;
const ic = (n) => `<i class="ion">${String.fromCodePoint(G[n])}</i>`;
const $ = (h) => h;
const appTileOld = (a, focus, w) => `<div><div class="app ${focus ? 'focus' : ''}" style="--glow:${a.c[0]}99;background:linear-gradient(135deg,${a.c[0]},${a.c[1]});${w ? 'width:' + w + 'px;height:' + Math.round(w * .56) + 'px' : ''}">${ic(a.g)}</div><div class="applabel ${focus ? 'on' : ''}">${a.n}</div></div>`;
// أيقونة تطبيق: الاسم يظهر تحت الأيقونة المركّزة فقط (سلوك tvOS)، مع لمعة ضوئية وظل أعمق عند التركيز
const appTile = (a, focus, w) => `<div style="width:${w || 300}px;text-align:center"><div class="app ${focus ? 'focus' : ''}" style="background:linear-gradient(135deg,${a.c[0]},${a.c[1]});${w ? 'width:' + w + 'px;height:' + Math.round(w * .56) + 'px;font-size:' + Math.round(w * .18) + 'px' : ''}">${ic(a.g)}</div><div class="applabel on" style="opacity:${focus ? 1 : 0};margin-top:${focus ? 30 : 18}px">${a.n}</div></div>`;
const topbar = (active) => `<div class="topbar">
  <div class="tabs glass">${['الرئيسية', 'الأجهزة', 'التطبيقات', 'البحث'].map((t, i) => `<div class="tab ${i === active ? 'on' : ''}">${t}</div>`).join('')}</div>
  <div class="status"><span>9:41</span><span style="font-size:34px">${ic('wifi')}</span><span style="font-size:34px">${ic('person-circle')}</span></div></div>`;
const src = (t) => `<div class="label-src">${t}</div>`;
const NOTE = 'تصميمي أنا · ليست لقطة من Apple';

const S = {};

S.home = () => `<div class="screen"><div class="bg a"></div>
  <div class="abs status" style="left:var(--safe-x);top:var(--safe-y)"><span>9:41</span><span style="font-size:34px">${ic('wifi')}</span><span style="font-size:36px">${ic('person-circle')}</span></div>
  <div class="abs" style="right:var(--safe-x);top:190px;width:900px">
    <div class="badge" style="margin-bottom:22px">مميّز في المسلسلات</div>
    <div style="font:var(--t1)">رحلة إلى الأفق</div>
    <div class="sub" style="margin-top:10px">الحلقة الأولى · دراما · 2026</div>
    <div class="row" style="margin-top:36px;gap:18px"><div class="btn focus">${ic('play')} تشغيل</div><div class="btn">مزيد من المعلومات</div></div>
  </div>
  <div class="abs row" style="right:var(--safe-x);top:590px;gap:30px">${D.apps.slice(0, 5).map((a, i) => appTile(a, i === 1)).join('')}</div>
  <div class="abs row" style="right:var(--safe-x);top:826px;gap:30px;opacity:.9">${D.apps.slice(2, 8).concat(D.apps.slice(0, 1)).slice(0, 6).map((a) => appTile(a, false, 250)).join('')}</div>
  ${src(NOTE + ' — الصف العلوي ومعاينة المحتوى (Top Shelf) كما في وصف HIG؛ ما يظهر أعلى اليسار غير مؤكد')}</div>`;

S.settings = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">الإعدادات</div>
  <div class="abs list" style="right:var(--safe-x);top:150px;width:760px;gap:8px">${D.settings.slice(0, 9).map((s, i) => `<div class="item ${i === 2 ? 'focus' : ''}" style="height:86px"><div class="k"><div class="ico" style="background:${s.c}">${ic(s.ic)}</div>${s.n}</div><div class="v"><span style="font-size:30px">${ic('chevron-back')}</span></div></div>`).join('')}</div>
  <div class="abs glass" style="left:var(--safe-x);top:150px;width:880px;height:800px;border-radius:44px;padding:50px 56px">
    <div class="row" style="align-items:center;gap:26px"><div class="ico" style="width:96px;height:96px;border-radius:26px;font-size:52px;background:#5e5ce6">${ic('tv')}</div><div><div class="title">الفيديو والصوت</div><div class="note">الصيغة، مطابقة المحتوى، الصوت المحيط</div></div></div>
    <div class="list" style="margin-top:36px;gap:8px">${D.video.slice(0, 5).map((x) => `<div class="item" style="height:82px;font-size:27px"><div class="k">${x.k}</div><div class="v" style="font-size:24px">${x.t ? '<div class="toggle on" style="transform:scale(.8)"></div>' : x.v.split(' · ')[0]}</div></div>`).join('')}</div></div>
  ${src(NOTE + ' — عناوين الأقسام من دليل Apple، والتخطيط من تصميمي')}</div>`;

S.settingsInner = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y)"><div class="note">الإعدادات</div><div class="title">الفيديو والصوت</div></div>
  <div class="abs list" style="right:260px;left:260px;top:230px">${D.video.map((x, i) => `<div class="item ${i === 1 ? 'focus' : ''}"><div class="k">${x.k}</div><div class="v">${x.t ? '<div class="toggle on"></div>' : x.v}<span style="font-size:30px">${ic('chevron-back')}</span></div></div>`).join('')}</div>
  ${src(NOTE + ' — الخيارات مأخوذة من دليل Apple (Format, Match Content, HDMI Output, Audio Format, Audio Output, Sound Effects)')}</div>`;

S.control = () => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs glass" style="left:200px;right:200px;top:110px;height:860px;border-radius:64px;padding:48px 60px">
    <div class="row" style="justify-content:center;gap:22px;margin-bottom:40px">${['person', 'settings', 'home', 'musical-notes'].map((x, i) => `<div style="width:92px;height:92px;border-radius:46px;display:flex;align-items:center;justify-content:center;font-size:42px;${i === 1 ? 'background:#fff;color:#000;transform:scale(1.1);box-shadow:0 18px 40px rgba(0,0,0,.4)' : 'background:rgba(255,255,255,.14)'}">${ic(x)}</div>`).join('')}</div>
    <div class="sub" style="text-align:center;margin-bottom:40px">الإعدادات العامة</div>
    <div class="row" style="flex-wrap:wrap;gap:26px;justify-content:center">${[['power', 'الطاقة'], ['volume-high', 'الصوت'], ['wifi', 'Wi-Fi'], ['game-controller', 'أجهزة الألعاب'], ['moon', 'عدم الإزعاج'], ['timer', 'مؤقت النوم'], ['accessibility', 'تسهيلات'], ['lock-closed', 'الرقابة الأبوية'], ['search', 'بحث']].map((x, i) => `<div style="width:380px;height:150px;border-radius:34px;display:flex;align-items:center;gap:22px;padding:0 34px;font:var(--callout);${i === 4 ? 'background:#fff;color:#000;transform:scale(1.05);box-shadow:0 24px 50px rgba(0,0,0,.4)' : 'background:rgba(255,255,255,.12)'}"><span style="font-size:46px">${ic(x[0])}</span>${x[1]}</div>`).join('')}</div></div>
  ${src(NOTE + ' — محتوى تبويب «عام» من دليل Apple، يُفتح بضغط مطوّل على زر TV')}</div>`;

const banner = (icn, grad, app, time, title, body, extra) => `<div class="abs glass" style="left:var(--safe-x);top:44px;width:720px;border-radius:34px;padding:22px 26px;display:flex;gap:22px;align-items:center;direction:rtl;background:rgba(40,40,52,.55);z-index:20">
    <div class="app" style="width:112px;height:112px;border-radius:26px;background:linear-gradient(135deg,${grad});font-size:56px;flex:none;transform:none">${ic(icn)}</div>
    <div style="flex:1;min-width:0"><div class="row" style="justify-content:space-between;gap:10px"><div class="note" style="font-weight:700">${app}</div><div class="note">${time}</div></div>
      <div style="font:var(--callout);margin-top:2px">${title}</div><div class="note" style="margin-top:2px;line-height:30px">${body}</div>${extra || ''}</div></div>`;
S.notifications = () => `<div class="screen"><div class="bg a"></div>
  <div class="abs row" style="right:var(--safe-x);top:300px;gap:30px">${D.apps.slice(0, 5).map((a, i) => appTile(a, i === 0)).join('')}</div>
  <div class="abs" style="right:var(--safe-x);top:140px;font:var(--t2)">رحلة إلى الأفق</div>
  ${banner('tv', '#ff375f,#ff9f0a', 'المسلسلات', 'الآن', 'حلقة جديدة متاحة', '«رحلة إلى الأفق» — الحلقة 2 جاهزة للمشاهدة.')}
  <div class="abs" style="left:calc(var(--safe-x) + 720px - 70px);top:20px;width:0;height:0"></div>
  ${src(NOTE + ' — لافتة منبثقة أعلى الشاشة بزجاج داكن؛ موضعها وشكلها تقدير مني (الإشعارات لكل تطبيق وشارة الأيقونة موثقة)')}</div>`;
S.notifDownload = () => `<div class="screen"><div class="bg b"></div>
  <div class="abs row" style="right:var(--safe-x);top:300px;gap:30px">${D.apps.slice(0, 5).map((a, i) => appTile(a, i === 4)).join('')}</div>
  ${banner('storefront', '#0a84ff,#64d2ff', 'المتجر', 'الآن', 'اكتمل التنزيل', 'تم تثبيت «الألعاب».', `<div class="row" style="gap:14px;margin-top:14px"><div class="btn focus" style="height:58px;padding:0 34px;font-size:24px">فتح</div><div class="btn" style="height:58px;padding:0 34px;font-size:24px">لاحقاً</div></div>`)}
  ${src(NOTE + ' — إشعار تثبيت بأزرار (فتح / لاحقاً): إضافة مطلوبة من المستخدم وليست موثقة في tvOS')}</div>`;

S.users = () => `<div class="screen"><div class="bg b"></div>
  <div class="abs" style="left:0;right:0;top:170px;text-align:center;font:var(--t2)">من يشاهد الآن؟</div>
  <div class="abs row" style="left:0;right:0;top:400px;justify-content:center;gap:60px">${D.profiles.map((p, i) => `<div style="text-align:center"><div style="width:230px;height:230px;border-radius:50%;background:linear-gradient(135deg,${p.c[0]},${p.c[1]});display:flex;align-items:center;justify-content:center;font-size:110px;${i === 0 ? 'transform:scale(1.18);box-shadow:0 40px 70px rgba(0,0,0,.55)' : ''}">${ic(p.g)}</div><div class="callout" style="font:var(--callout);margin-top:${i === 0 ? 34 : 22}px;color:${i === 0 ? '#fff' : 'var(--ink2)'}">${p.n}</div></div>`).join('')}</div>
  <div class="abs" style="left:0;right:0;bottom:120px;text-align:center"><span class="btn">إضافة ملف</span></div>
  ${src(NOTE + ' — خيار «اختيار الملف عند التشغيل» موثّق، لكن شكل الشاشة الفعلي لم أتمكن من رؤيته')}</div>`;

S.player = () => `<div class="screen"><div class="bg" style="background:linear-gradient(180deg,#0e1b36,#2a1a4a 55%,#3b1e2e)"></div>
  <div class="abs" style="left:0;right:0;top:0;height:360px;background:linear-gradient(#000a,transparent)"></div>
  <div class="abs" style="left:0;right:0;bottom:0;height:520px;background:linear-gradient(transparent,#000c)"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--headline)">رحلة إلى الأفق <span class="note">· الحلقة 1</span></div>
  <div class="abs row" style="left:var(--safe-x);top:var(--safe-y);gap:18px">${[ic('chatbox-ellipses') + ' الترجمة', ic('volume-high') + ' الصوت'].map((t, i) => `<div class="btn ${i === 0 ? 'focus' : ''}" style="height:70px;padding:0 36px">${t}</div>`).join('')}</div>
  <div class="abs" style="left:1040px;bottom:250px;width:300px;height:170px;border-radius:20px;background:linear-gradient(135deg,#34406b,#6b3f5e);border:3px solid #fff;box-shadow:0 20px 50px #0008"></div>
  <div class="abs" style="left:var(--safe-x);right:var(--safe-x);bottom:150px">
    <div style="height:10px;border-radius:5px;background:rgba(255,255,255,.3);position:relative"><div style="position:absolute;right:0;top:0;bottom:0;width:36%;background:#fff;border-radius:5px"></div><div style="position:absolute;right:36%;top:-12px;width:34px;height:34px;border-radius:50%;background:#fff;box-shadow:0 8px 24px #0008"></div></div>
    <div class="row" style="justify-content:space-between;margin-top:22px;font:var(--cap1);color:var(--ink2)"><span dir="ltr">0:18:20</span><span dir="ltr">-0:32:40</span></div></div>
  ${src(NOTE + ' — أدوات التحكم أثناء التشغيل: الوقت المنقضي والمتبقي، الترجمة، خيارات الصوت، معاينة التمرير (من دليل Apple)')}</div>`;

S.power = () => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs glass" style="left:560px;right:560px;top:260px;height:560px;border-radius:60px;padding:56px;text-align:center">
    <div class="title">ماذا تريد أن تفعل؟</div>
    <div class="list" style="margin-top:44px">${[['moon', 'سكون'], ['power', 'إيقاف التشغيل'], ['refresh', 'إعادة التشغيل']].map((x, i) => `<div class="item ${i === 0 ? 'focus' : ''}" style="justify-content:center"><div class="k"><span style="font-size:42px">${ic(x[0])}</span>${x[1]}</div></div>`).join('')}</div></div>
  ${src(NOTE + ' — «سكون» و«إيقاف التشغيل» موثقان في دليل Apple؛ «إعادة التشغيل» من معرفتي العامة وغير مؤكد من المصادر المتاحة لي')}</div>`;

S.switcher = () => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs row" style="left:0;right:0;top:180px;justify-content:center;gap:50px">${D.apps.slice(0, 4).map((a, i) => `<div style="text-align:center;transform:scale(${i === 1 ? 1.12 : 1});transition:.3s"><div style="width:420px;height:620px;border-radius:34px;background:linear-gradient(160deg,${a.c[0]}aa,${a.c[1]}55),#111;box-shadow:0 40px 80px #000a;${i === 1 ? 'outline:4px solid #fff;' : ''};display:flex;align-items:center;justify-content:center;font:800 120px/1 Cairo">${ic(a.g)}</div><div class="callout" style="font:var(--callout);margin-top:26px">${a.n}</div></div>`).join('')}</div>
  <div class="abs note" style="left:0;right:0;bottom:70px;text-align:center">اسحب للأعلى لإغلاق التطبيق · اضغط رجوع للخروج</div>
  ${src(NOTE + ' — التبديل بنقر زر TV مرتين وإغلاق التطبيق بالسحب للأعلى (من دليل Apple)')}</div>`;

const KEY = (c, f, w, cls) => `<div class="key ${f ? 'focus' : ''} ${cls || ''}" style="width:${w || 56}px;height:88px">${c}</div>`;
S.search = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:60px;width:900px">
    <div class="glass" style="height:96px;border-radius:48px;display:flex;align-items:center;gap:20px;padding:0 38px;font:var(--sub1)"><span style="font-size:40px;color:var(--ink2)">${ic('search')}</span><span>رحلة</span><span style="width:3px;height:50px;background:#fff"></span></div>
    <div class="sugg" style="margin-top:22px;justify-content:flex-start"><div class="s focus">رحلة إلى الأفق</div><div class="s">رحلات</div><div class="s">رحلة الأحلام</div></div>
    <div style="display:flex;flex-direction:column;gap:12px;margin-top:30px;align-items:center">
      <div class="row" style="gap:10px">${'١٢٣٤٥٦٧٨٩٠'.split('').map((c) => KEY(c, 0, 76, 'fn')).join('')}</div>
      ${['ضصثقفغعهخحج', 'شسيبلاتنمكط', 'ئءؤرىةوزظدذ'].map((r, ri) => `<div class="row" style="gap:10px">${r.split('').map((c, i) => KEY(c, ri === 1 && i === 3, 76, ri === 0 && i === 4 ? 'pressed' : '')).join('')}</div>`).join('')}
      <div class="row" style="gap:10px">${KEY('123', 0, 96, 'fn')}${KEY(ic('globe'), 0, 96, 'fn')}${KEY(ic('mic'), 0, 96, 'fn')}${KEY('مسافة', 0, 270)}${KEY(ic('backspace'), 0, 96, 'fn')}${KEY('بحث', 0, 130, 'fn')}</div></div></div>
  <div class="abs" style="left:var(--safe-x);top:60px;width:780px"><div class="sub" style="margin-bottom:22px">أفضل النتائج</div>
    <div class="row" style="gap:26px;flex-wrap:wrap">${[0, 1, 4].map((i, k) => `<div style="width:230px"><div style="height:340px;border-radius:24px;background:linear-gradient(160deg,${D.apps[i].c[0]},${D.apps[i].c[1]});${k === 0 ? 'transform:scale(1.06);box-shadow:0 30px 60px #000a' : ''};display:flex;align-items:center;justify-content:center;font-size:76px">${ic(D.apps[i].g)}</div><div class="applabel on" style="margin-top:${k === 0 ? 30 : 16}px;opacity:${k === 0 ? 1 : .6}">${D.apps[i].n}</div></div>`).join('')}</div>
    <div class="sub" style="margin:44px 0 18px">الإعدادات المطابقة</div><div class="row" style="gap:16px"><div class="item" style="width:760px;height:76px"><div class="k"><div class="ico" style="background:#30d158;width:46px;height:46px">${ic('wifi')}</div>الشبكة</div></div></div></div>
  ${src(NOTE + ' — لوحة مفاتيح كاملة (أرقام + 3 صفوف حروف + صف وظيفي) بدل الصف الواحد؛ شكلها تقدير مني')}</div>`;

// إدخال نص (كلمة مرور): شبكة مفاتيح بملء الشاشة
S.keyboardText = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="left:0;right:0;top:110px;text-align:center"><div class="title">كلمة مرور الشبكة</div><div class="sub" style="margin-top:6px">أدخل كلمة مرور «Home-5G»</div></div>
  <div class="abs glass" style="left:380px;right:380px;top:300px;height:104px;border-radius:52px;display:flex;align-items:center;justify-content:center;gap:16px;font:var(--t3)">${'●●●●●●●'.split('').map((d) => `<span style="font-size:30px">${d}</span>`).join('')}</div>
  <div class="abs" style="left:240px;right:240px;top:450px;display:flex;flex-direction:column;gap:14px;align-items:center">
    ${['ضصثقفغعهخحج', 'شسيبلاتنمكط', 'ئءؤرىةوزظدذ'].map((r, ri) => `<div class="row" style="gap:12px;direction:rtl">${r.split('').map((c, i) => KEY(c, ri === 1 && i === 3, 100, ri === 0 && i === 5 ? 'pressed' : '')).join('')}</div>`).join('')}
    <div class="row" style="gap:12px;direction:rtl">${KEY('123', 0, 120, 'fn')}${KEY(ic('globe'), 0, 120, 'fn')}${KEY(ic('mic'), 0, 120, 'fn')}${KEY('مسافة', 0, 360)}${KEY(ic('backspace'), 0, 120, 'fn')}<div class="btn focus" style="height:88px;padding:0 60px;flex:none">تم</div></div></div>
  ${src(NOTE + ' — شبكة لإدخال النص (كلمات المرور)؛ ترتيب الحروف العربي هو القياسي، والشكل تقدير مني')}</div>`;

S.appinfo = () => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs" style="right:var(--safe-x);left:var(--safe-x);top:100px;display:flex;gap:70px;direction:rtl">
    <div style="width:440px;flex:none;padding-top:20px">${appTile(D.apps[3], false, 440).replace('opacity:0', 'opacity:0')}</div>
    <div style="flex:1"><div style="font:var(--t1)">الألعاب</div>
      <div class="sub" style="margin-top:8px">ألعاب · للجميع · ★ 4.8</div>
      <div class="row" style="gap:18px;margin-top:40px"><div class="btn focus">${ic('play')} فتح</div><div class="btn">${ic('folder-open')} نقل إلى مجلد</div><div class="btn" style="color:var(--red)">${ic('trash')} حذف</div></div>
      <div class="note" style="margin-top:44px;font:var(--body);color:var(--ink2);max-width:980px;line-height:46px">مكتبتك من الألعاب في مكان واحد. العب بجهاز التحكم أو بيد الألعاب، وتابع تقدّمك على كل أجهزتك.</div></div></div>
  <div class="abs row" style="right:var(--safe-x);left:var(--safe-x);top:560px;gap:26px">${[0, 1, 2, 3].map((i) => `<div style="width:410px;height:230px;border-radius:22px;background:linear-gradient(150deg,${D.apps[(i + 2) % 7].c[0]}99,${D.apps[(i + 4) % 7].c[1]}55),#0b1222;border:1.5px solid rgba(255,255,255,.14)"></div>`).join('')}</div>
  <div class="abs row" style="right:var(--safe-x);left:var(--safe-x);bottom:110px;gap:0;justify-content:space-between;border-top:2px solid rgba(255,255,255,.18);padding-top:34px;direction:rtl">${[['الحجم', '1.2 جيجابايت'], ['الإصدار', '1.0'], ['الفئة', 'ألعاب'], ['المطوّر', 'استوديو الأفق'], ['اللغات', 'العربية، الإنجليزية']].map((x) => `<div style="text-align:right"><div class="note">${x[0]}</div><div style="font:var(--callout);margin-top:4px">${x[1]}</div></div>`).join('')}</div>
  ${src(NOTE + ' — صفحة تفاصيل تطبيق بأسلوب المتجر؛ «نقل إلى مجلد» موثق، والبيانات والتخطيط من عندي')}</div>`;


// ===== باني صفحات الإعدادات من البيانات (PAGES) =====
const segEl = (o, on) => `<div class="seg">${o.map((x, i) => `<span class="${i === on ? 'on' : ''}">${x}</span>`).join('')}</div>`;
const wifi = (n) => `<span style="font-size:36px;opacity:${n >= 1 ? 1 : .3}">${ic(n >= 3 ? 'wifi' : n === 2 ? 'wifi' : 'wifi')}</span>`;
const val = (x) => (/^[\x20-\x7E×]/.test(x) ? `<span dir="ltr">${x}</span>` : x);
const row = (r, focus) => {
  if (r.h) return `<div class="sech">${r.h}</div>`;
  const right = r.seg ? segEl(r.seg, r.on) : r.t != null ? `<div class="toggle ${r.t ? 'on' : ''}"></div>` : r.bar != null ? `<div class="bar"><i style="width:${r.bar}%"></i></div>${r.v ? '<span>' + val(r.v) + '</span>' : ''}` : r.w ? (r.ck ? `<span style="color:var(--green);font-size:34px">${ic('checkmark-circle')}</span>` : '') + (r.lock ? `<span style="font-size:30px">${ic('lock-closed')}</span>` : '') + wifi(r.w) : (r.v ? `<span>${val(r.v)}</span>` : '') + (r.chev ? `<span style="font-size:30px">${ic('chevron-back')}</span>` : '');
  const lead = r.app != null ? `<div class="app" style="width:84px;height:48px;border-radius:12px;font-size:28px;background:linear-gradient(135deg,${D.apps[r.app].c[0]},${D.apps[r.app].c[1]});transform:none;box-shadow:none">${ic(D.apps[r.app].g)}</div>` : '';
  return `<div class="item ${focus ? 'focus' : ''}" style="height:${r.d ? 96 : 80}px"><div class="k">${lead}<div><div>${r.k}</div>${r.d ? `<div class="note" style="font-size:21px;line-height:26px;color:${focus ? 'rgba(0,0,0,.5)' : 'var(--ink2)'}">${r.d}</div>` : ''}</div></div><div class="v">${right}</div></div>`;
};
const pageScreen = (P) => {
  let ri = -1;
  return `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y)"><div class="note">${P.crumb} ‹</div><div class="row" style="align-items:center;gap:22px;margin-top:4px"><div class="ico" style="width:78px;height:78px;border-radius:22px;font-size:42px;background:${P.c}">${ic(P.icon)}</div><div class="title">${P.title}</div></div></div>
  <div class="abs list" style="right:260px;left:260px;top:190px;gap:8px">${P.rows.map((r) => { if (!r.h) ri++; return row(r, !r.h && ri === P.f); }).join('')}</div>
  ${src(NOTE + ' — ' + P.src)}</div>`;
};
Object.keys(window.PAGES).forEach((k) => { S[k] = () => pageScreen(window.PAGES[k]); });

const name = new URLSearchParams(location.search).get('s') || 'home';
document.getElementById('root').innerHTML = (S[name] || S.home)();
