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
  <div class="abs list" style="right:var(--safe-x);top:140px;width:760px;gap:6px">${D.settings.slice(0, 9).map((s, i) => `<div class="item ${i === 2 ? 'focus' : ''}" style="height:78px"><div class="k"><div class="ico" style="background:${s.c}">${ic(s.ic)}</div>${s.n}</div><div class="v"><span style="font-size:30px">${ic('chevron-back')}</span></div></div>`).join('')}</div>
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
  return `<div class="item ${focus ? 'focus' : ''}" style="height:${r.d ? 92 : 74}px"><div class="k">${lead}<div><div>${r.k}</div>${r.d ? `<div class="note" style="font-size:21px;line-height:26px;color:${focus ? 'rgba(0,0,0,.5)' : 'var(--ink2)'}">${r.d}</div>` : ''}</div></div><div class="v">${right}</div></div>`;
};
const pageScreen = (P) => {
  let ri = -1;
  return `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y)"><div class="note">${P.crumb} ‹</div><div class="row" style="align-items:center;gap:22px;margin-top:4px"><div class="ico" style="width:78px;height:78px;border-radius:22px;font-size:42px;background:${P.c}">${ic(P.icon)}</div><div class="title">${P.title}</div></div></div>
  <div class="abs list" style="right:260px;left:260px;top:178px;gap:6px">${P.rows.map((r) => { if (!r.h) ri++; return row(r, !r.h && ri === P.f); }).join('')}</div>
  ${src(NOTE + ' — ' + P.src)}</div>`;
};
Object.keys(window.PAGES).forEach((k) => { S[k] = () => pageScreen(window.PAGES[k]); });


// ===== لوحات المفاتيح الكاملة =====
const KB = {
  // ترتيب أبجدي، أعمدة متراصة (حرف فوق حرف) مثل لوحة الشبكة في tvOS
  ar: { rows: [[...'ابتثجحخدذر'], [...'زسشصضطظعغف'], [...'قكلمنهويءة'], ['ى', 'ئ', 'ؤ', 'أ', 'إ', 'آ', 'لا', '،', '؟', '!']], num: '١٢٣٤٥٦٧٨٩٠', sw: 'EN', space: 'مسافة', done: 'تم', W: 112, extra: 'ـَ' },
  en: { rows: [[...'ABCDEFGHI'], [...'JKLMNOPQR'], [...'STUVWXYZ-'], [...'@._/:#&+?']], num: '1234567890', sw: 'ع', space: 'space', done: 'Done', W: 124 },
  sym: { rows: [[...'!@#$%^&*()'], [...'-_=+[]{}\\|'], [...';:\'",.<>/?'], [...'~`€£¥§©®™°']], num: '1234567890', sw: 'ABC', space: 'space', done: 'Done', W: 112 },
};
const kbCard = (lang, o = {}) => {
  const L = KB[lang]; const rtl = lang === 'ar'; const W = L.W;
  const dir = rtl ? 'rtl' : 'ltr';
  const rows = L.rows.map((r, ri) => `<div class="row" style="gap:12px;direction:${dir};justify-content:center">${r.map((c, i) => KEY(lang === 'en' && o.caps === 0 ? c.toLowerCase() : c, o.focus && o.focus[0] === ri && o.focus[1] === i, W, o.press && o.press[0] === ri && o.press[1] === i ? 'pressed' : '')).join('')}</div>`).join('');
  return `<div style="display:flex;flex-direction:column;gap:12px;align-items:center">
    <div class="row" style="gap:12px;direction:${dir};justify-content:center">${[...L.num].map((c) => KEY(c, 0, W, 'fn')).join('')}</div>${rows}
    <div class="row" style="gap:12px;direction:${dir}">${KEY('123', 0, 120, 'fn')}${KEY(L.sw, 0, 120, 'fn')}${L.extra ? KEY('<span style="font-size:54px;line-height:54px">' + L.extra + '</span>', 0, 120, 'fn') : KEY(ic('arrow-up'), 0, 120, 'fn')}${KEY(ic('mic'), 0, 120, 'fn')}${KEY(L.space, 0, 330)}${KEY(ic('backspace'), 0, 120, 'fn')}<div class="btn focus" style="height:88px;padding:0 54px;flex:none">${L.done}</div></div></div>`;
};
const kbScreen = (title, sub, lang, o, note) => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="left:0;right:0;top:70px;text-align:center"><div class="title">${title}</div><div class="sub" style="margin-top:6px">${sub}</div></div>
  <div class="abs glass" style="left:380px;right:380px;top:230px;height:100px;border-radius:50px;display:flex;align-items:center;justify-content:center;font:var(--t3);direction:${lang === 'ar' ? 'rtl' : 'ltr'}">${o.text || '<span style="opacity:.4">…</span>'}<span style="width:3px;height:56px;background:#fff;margin:0 8px"></span></div>
  <div class="abs" style="left:0;right:0;top:365px">${kbCard(lang, o)}</div>
  ${src(NOTE + ' — ' + note)}</div>`;
S.kbArabic = () => kbScreen('اسم الشبكة', 'اكتب بالعربية · الصفحة 1: الحروف', 'ar', { text: 'منزل', focus: [1, 2], press: [0, 4] }, 'لوحة عربية بترتيب أبجدي (ا ب ت ث…)، أعمدة متراصة حرفاً فوق حرف. مفتاح «ـَ» يفتح صفحة الحركات.');
S.kbArabicDia = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="left:0;right:0;top:70px;text-align:center"><div class="title">اسم الشبكة</div><div class="sub" style="margin-top:6px">الصفحة 2: الحركات والعلامات</div></div>
  <div class="abs glass" style="left:380px;right:380px;top:230px;height:100px;border-radius:50px;display:flex;align-items:center;justify-content:center;font:var(--t3);direction:rtl">مَنْزِل<span style="width:3px;height:56px;background:#fff;margin:0 8px"></span></div>
  <div class="abs" style="left:0;right:0;top:380px;display:flex;flex-direction:column;gap:16px;align-items:center">
    <div class="row" style="gap:16px;justify-content:center">${[['َ', 'فتحة'], ['ُ', 'ضمة'], ['ِ', 'كسرة'], ['ْ', 'سكون'], ['ّ', 'شدّة'], ['ً', 'تنوين فتح'], ['ٌ', 'تنوين ضم'], ['ٍ', 'تنوين كسر']].map((d, i) => `<div class="key ${i === 2 ? 'focus' : ''}" style="width:150px;height:150px;flex-direction:column;gap:2px"><span style="font:700 78px/90px Cairo">ب${d[0]}</span><span style="font:600 20px/24px Cairo;opacity:.7">${d[1]}</span></div>`).join('')}</div>
    <div class="row" style="gap:12px;justify-content:center">${['ـ', 'ٰ', 'ٓ', '٪', '«', '»', '؛', '،', '؟', '!'].map((c) => KEY(c, 0, 112, 'fn')).join('')}</div>
    <div class="row" style="gap:12px">${KEY('أبج', 0, 160, 'fn')}${KEY(ic('mic'), 0, 120, 'fn')}${KEY('مسافة', 0, 330)}${KEY(ic('backspace'), 0, 120, 'fn')}<div class="btn focus" style="height:88px;padding:0 54px;flex:none">تم</div></div></div>
  ${src(NOTE + ' — صفحة الحركات منفصلة عن صفحة الحروف حسب طلبك (مفتاح أبج للرجوع)')}</div>`;
S.kbEnglish = () => kbScreen('Network name', 'Type in English · Page 1: Letters', 'en', { text: 'Home-5G', focus: [1, 3], press: [0, 4] }, 'لوحة إنجليزية بترتيب أبجدي A–Z وأعمدة متراصة، ومفتاح Shift/123 للصفحات الأخرى.');
S.kbEnglishLow = () => kbScreen('Search', 'Lowercase', 'en', { text: 'home', caps: 0, focus: [0, 7] }, 'الحروف الصغيرة بنفس الترتيب الأبجدي.');
S.kbSymbols = () => kbScreen('Password', 'رموز وأرقام · الصفحة 3', 'sym', { text: '••••••••', focus: [0, 2] }, 'لوحة الرموز: ترقيم وأقواس وعملات.');

// ===== مواصفات القياسات =====
const guide = (x, y, w, h, c, t) => `<div class="abs" style="left:${x}px;top:${y}px;width:${w}px;height:${h}px;border:2px dashed ${c};border-radius:6px"><span style="position:absolute;top:-30px;left:0;font:700 20px/24px Cairo;color:${c};background:#000a;padding:0 8px;border-radius:6px;white-space:nowrap">${t}</span></div>`;
S.specsHome = () => `${S.home()}<style>.label-src{display:none}</style>
  ${guide(80, 60, 1760, 960, '#ff453a', 'المنطقة الآمنة: 60 أعلى/أسفل · 80 جانبياً (HIG)')}
  ${guide(1540, 590, 300, 168, '#30d158', 'أيقونة 300×168 · زوايا 24 (من تصميمي)')}
  ${guide(1190, 578, 342, 192, '#ffd60a', 'الأيقونة المركّزة: ×1.14 → 342×192 (من تصميمي)')}
  ${guide(1840 - 900, 190, 900, 340, '#64d2ff', 'كتلة المعاينة: عرض 900 · عنوان 76/96 (HIG Title 1)')}
  <div class="abs" style="left:540px;top:760px;font:700 22px/26px Cairo;color:#fff;background:#000b;padding:6px 14px;border-radius:8px">المسافة بين الأيقونات: 30 · الصف الثاني: أيقونات 250×140</div>`;
S.specsText = () => `<div class="screen"><div class="bg b dim"></div><div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">أنماط النص (HIG لـtvOS، 1920×1080)</div>
  <div class="abs list" style="right:var(--safe-x);left:var(--safe-x);top:170px;gap:6px">${[['Title 1', '76', '96', 'Medium', 'var(--t1)'], ['Title 2', '57', '66', 'Medium', 'var(--t2)'], ['Title 3', '48', '56', 'Medium', 'var(--t3)'], ['Headline', '38', '46', 'Medium', 'var(--headline)'], ['Subtitle 1', '38', '46', 'Regular', 'var(--sub1)'], ['Callout', '31', '38', 'Medium', 'var(--callout)'], ['Body', '29', '36', 'Medium', 'var(--body)'], ['Caption 1', '25', '32', 'Medium', 'var(--cap1)'], ['Caption 2', '23', '30', 'Medium', 'var(--cap2)']].map((x) => `<div class="item" style="height:${Math.max(70, +x[2] + 10)}px"><div class="k"><div style="font:${x[4]};min-width:420px">رحلة إلى الأفق</div></div><div class="v" dir="ltr"><span>${x[0]}</span><span>${x[1]} / ${x[2]} pt</span><span>${x[3]}</span></div></div>`).join('')}</div>
  <div class="abs note" style="right:var(--safe-x);bottom:84px;color:var(--ink2)">الأرقام من جدول HIG. الخط هنا Cairo للعربية بدل SF Pro (خط Apple مرخّص ولا أنسخه).</div></div>`;
S.specsComp = () => `<div class="screen"><div class="bg b dim"></div><div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">أبعاد المكوّنات (من تصميمي ما لم يُذكر HIG)</div>
  <div class="abs" style="right:var(--safe-x);left:var(--safe-x);top:170px;display:grid;grid-template-columns:1fr 1fr;gap:26px">${[
  ['شريط التبويبات', '68 ارتفاع · 46 من الأعلى', 'HIG'], ['زر', 'ارتفاع 82 · حواف دائرية كاملة · أفقياً 56', 'مني'], ['صف الإعدادات', 'ارتفاع 80–96 · حواف 24 · مسافة 8–10', 'مني'], ['مفتاح لوحة المفاتيح', '104–118 × 88 · حواف 20 · مسافة 12', 'مني'],
  ['مفتاح التبديل', '86 × 50', 'مني'], ['أيقونة قسم', '56 × 56 · حواف 15', 'مني'], ['لافتة الإشعار', 'عرض 720 · حواف 34 · أيقونة 112', 'مني'], ['بوستر 2:3 (Top Shelf)', '404×608 (مركّز 380×570، غير مركّز 333×570)', 'HIG'],
  ['مربع 1:1 (Top Shelf)', '608×608 (مركّز 570، غير مركّز 500)', 'HIG'], ['صورة Top Shelf ثابتة', '2320×720', 'HIG'], ['الهامش الآمن', '60 رأسياً · 80 أفقياً', 'HIG'], ['التركيز', 'تكبير ×1.04–1.18 + ظل + توهج', 'HIG (نوع) · مني (القيم)']].map((x) => `<div class="item" style="height:100px"><div class="k"><div><div>${x[0]}</div><div class="note" style="font-size:22px">${x[1]}</div></div></div><div class="badge" style="${x[2].startsWith('HIG') ? 'background:rgba(48,209,88,.3)' : ''}">${x[2]}</div></div>`).join('')}</div></div>`;

// ===== حالات التركيز + التحميل =====
const spinner = (sz) => `<div style="width:${sz}px;height:${sz}px;border-radius:50%;background:conic-gradient(from 0deg,rgba(255,255,255,0),#fff 70%,#fff 96%,rgba(255,255,255,0));-webkit-mask:radial-gradient(circle,transparent ${sz * .34}px,#000 ${sz * .36}px);mask:radial-gradient(circle,transparent ${sz * .34}px,#000 ${sz * .36}px);filter:drop-shadow(0 4px 10px #0008)"></div>`;
S.focusStates = () => { const a = D.apps[1]; const t = (extra, label, cls, o = '') => `<div style="width:300px;text-align:center"><div class="app ${cls}" style="--glow:${a.c[0]}99;background:linear-gradient(135deg,${a.c[0]},${a.c[1]});${extra}">${ic(a.g)}${o}</div><div class="applabel on" style="margin-top:${cls === 'focus' ? 34 : 18}px;opacity:1">${label}</div></div>`;
  return `<div class="screen"><div class="bg a dim"></div><div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">حالات العنصر الخمس (HIG)</div>
  <div class="abs row" style="right:var(--safe-x);top:230px;gap:36px">${t('', 'غير مركّز', '')}${t('', 'مركّز (أبيض + تكبير)', 'focus', '<div style="position:absolute;inset:0;border-radius:24px;box-shadow:inset 0 0 0 5px #fff;z-index:4"></div>')}${t('transform:scale(1.0);filter:brightness(1.25);box-shadow:0 22px 40px #0008', 'مظلّل (لحظة الضغط)', '')}${t('', 'محدد', '', '<div style="position:absolute;top:10px;left:10px;width:46px;height:46px;border-radius:50%;background:#30d158;z-index:4;display:flex;align-items:center;justify-content:center;font-size:30px">' + ic('checkmark') + '</div>')}${t('opacity:.35;filter:saturate(.2);box-shadow:none', 'غير متاح', '')}</div>
  <div class="abs row" style="right:var(--safe-x);top:560px;gap:30px;direction:rtl"><div class="btn">غير مركّز</div><div class="btn focus">مركّز</div><div class="btn" style="background:#fff;color:#000;transform:scale(.98);filter:brightness(.9)">مظلّل</div><div class="btn" style="opacity:.4">غير متاح</div></div>
  <div class="abs list" style="right:var(--safe-x);top:720px;width:900px"><div class="item"><div class="k">صف عادي</div></div><div class="item focus"><div class="k">صف مركّز</div></div></div>
  ${src(NOTE + ' — الحالات الخمس وصفها HIG (غير مركّز، مركّز، مظلّل، محدد، غير متاح). الأبيض والتكبير والظل من تصميمي')}</div>`; };
S.appLoading = () => { const a = D.apps[3]; return `<div class="screen"><div class="bg a"></div><div class="abs row" style="right:var(--safe-x);top:420px;gap:30px">${D.apps.slice(0, 5).map((x, i) => i === 3 ? `<div style="width:300px;text-align:center"><div class="app focus" style="--glow:${x.c[0]}99;background:linear-gradient(135deg,${x.c[0]},${x.c[1]})">${ic(x.g)}<div style="position:absolute;inset:0;background:rgba(0,0,0,.38);display:flex;align-items:center;justify-content:center;z-index:5">${spinner(110)}</div></div><div class="applabel on" style="margin-top:34px">جارٍ الفتح…</div></div>` : appTile(x, false)).join('')}</div>
  ${src(NOTE + ' — مؤشر الانتظار: دائرة بيضاء دوّارة فوق الأيقونة المضغوطة أثناء فتح التطبيق')}</div>`; };
S.loading = () => `<div class="screen"><div class="bg a"></div><div class="abs" style="left:0;right:0;top:400px;display:flex;flex-direction:column;align-items:center;gap:36px">${spinner(130)}<div class="sub">جارٍ التحميل…</div></div>${src(NOTE + ' — شاشة تحميل النظام: دائرة بيضاء دوّارة')}</div>`;
S.settingsMain2 = () => `<div class="screen"><div class="bg b dim"></div><div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">الإعدادات (تابع)</div>
  <div class="abs list" style="right:var(--safe-x);top:150px;width:900px;gap:8px">${[['البلوتوث', 'bluetooth', '#0a84ff'], ['أجهزة التحكم', 'radio-button-on', '#8e8e93'], ['الماوس عن بعد', 'navigate', '#ff9f0a'], ['لوحة المفاتيح', 'keypad', '#8e8e93'], ['البث والمشاركة', 'albums', '#0a84ff'], ['الإشعارات', 'notifications', '#ff453a'], ['الرقابة الأبوية', 'lock-closed', '#ff453a'], ['أجهزة الألعاب', 'game-controller', '#bf5af2'], ['الطاقة', 'power', '#ff9f0a']].map((x, i) => `<div class="item ${i === 0 ? 'focus' : ''}" style="height:86px"><div class="k"><div class="ico" style="background:${x[2]}">${ic(x[1])}</div>${x[0]}</div><div class="v"><span style="font-size:30px">${ic('chevron-back')}</span></div></div>`).join('')}</div>
  ${src(NOTE + ' — الصفحة الثانية من قائمة الإعدادات (الرئيسية فيها: عام، الملفات، الفيديو، شاشة التوقف، الشبكة، التطبيقات، التسهيلات...)')}</div>`;


// ===== تحميل داخل الإعدادات + حوارات + خريطة الإعدادات =====
const settingsLoading = (P, msg, sp) => `${pageScreen(P).replace(/<div class="label-src">.*?<\/div><\/div>$/s, '')}<div class="abs glass" style="left:560px;right:560px;top:420px;height:240px;border-radius:50px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:24px;z-index:30">${spinner(sp || 90)}<div class="sub">${msg}</div></div>${src(NOTE + ' — حالة تحميل داخل الإعدادات: دائرة بيضاء دوّارة داخل لوحة زجاجية')}</div>`;
S.loadNetwork = () => settingsLoading(window.PAGES.settingsNetwork, 'جارٍ البحث عن الشبكات…');
S.loadUpdate = () => settingsLoading(window.PAGES.settingsUpdate, 'جارٍ التحقق من التحديثات…');
S.loadStorage = () => settingsLoading(window.PAGES.settingsStorage, 'جارٍ حساب المساحة…');
const dialog = (title, body, btns, icn, col) => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs glass" style="left:520px;right:520px;top:240px;border-radius:60px;padding:56px;text-align:center">
    <div class="ico" style="width:110px;height:110px;border-radius:30px;font-size:60px;margin:0 auto 26px;background:${col}">${ic(icn)}</div>
    <div class="title" style="font-size:46px;line-height:54px">${title}</div><div class="sub" style="margin-top:14px;font-size:30px;line-height:40px">${body}</div>
    <div class="row" style="justify-content:center;gap:22px;margin-top:44px">${btns.map((b, i) => `<div class="btn ${i === 0 ? 'focus' : ''}" style="${b[1] ? 'color:var(--red)' : ''}">${b[0]}</div>`).join('')}</div></div>
  ${src(NOTE + ' — حوار منبثق: عنوان وأيقونة ونص وأزرار؛ الزر الأول مركّز')}</div>`;
S.dlgReset = () => dialog('إعادة ضبط الإعدادات؟', 'ستعود كل الإعدادات إلى قيمها الافتراضية. لن تُحذف التطبيقات.', [['إلغاء'], ['إعادة الضبط', 1]], 'refresh', '#ff453a');
S.dlgAdb = () => dialog('السماح بتصحيح USB؟', 'سيتمكن هذا الجهاز (الجوال) من تثبيت التطبيقات وتعديل الإعدادات.', [['السماح دائماً'], ['السماح مرة'], ['رفض', 1]], 'terminal', '#30d158');
S.dlgInstall = () => dialog('تثبيت التطبيق؟', 'سيُثبَّت «Twitter» على هذا التلفزيون.', [['تثبيت'], ['إلغاء']], 'download', '#0a84ff');
S.dlgRestart = () => dialog('إعادة تشغيل التلفزيون؟', 'سيُعاد تشغيل النظام وقد يستغرق دقيقة.', [['إعادة التشغيل'], ['إلغاء']], 'power', '#ff9f0a');
S.settingsMap = () => `<div class="screen"><div class="bg b dim"></div><div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">خريطة الإعدادات الكاملة</div>
  <div class="abs" style="right:var(--safe-x);left:var(--safe-x);top:150px;display:grid;grid-template-columns:repeat(4,1fr);gap:18px">${[
  ['عام', ['المظهر', 'اللغة والمنطقة', 'التاريخ والوقت', 'الطاقة', 'لوحة المفاتيح', 'تحديث النظام']],
  ['الملفات والحسابات', ['الملف الحالي', 'تفاصيل الحساب', 'إضافة ملف', 'اختيار الملف عند التشغيل']],
  ['الشبكة', ['Wi-Fi', 'تفاصيل الشبكة', 'DNS خاص', 'البلوتوث']],
  ['الفيديو والشاشة', ['الدقة', 'معدل التحديث', 'HDR', 'مطابقة المحتوى', 'الكثافة']],
  ['الصوت', ['المخرج', 'Dolby Atmos', 'المؤثرات', 'مستوى التنبيه']],
  ['التطبيقات', ['المثبّتة', 'الأذونات', 'الافتراضية', 'تعطيل المزعجة']],
  ['التحكم', ['الريموت', 'الماوس عن بعد', 'أجهزة الألعاب', 'المداخل']],
  ['الخصوصية', ['حجب الإعلانات', 'الموقع', 'التحقق', 'الرقابة الأبوية']],
  ['الإشعارات', ['السماح', 'عدم الإزعاج', 'لكل تطبيق', 'الصوت']],
  ['المظهر', ['الخلفيات', 'شاشة التوقف', 'تأثير الزجاج', 'الحركة']],
  ['البث والمشاركة', ['عرض الجوال', 'QR', 'تثبيت من الجوال']],
  ['النظام', ['التخزين', 'حول التلفزيون', 'خيارات المطوّر (5 صفحات)', 'إعادة الضبط']]].map((g) => `<div class="glass" style="border-radius:28px;padding:20px 24px"><div style="font:var(--callout);margin-bottom:8px">${g[0]}</div>${g[1].map((x) => `<div class="note" style="font-size:22px;line-height:32px">• ${x}</div>`).join('')}</div>`).join('')}</div>
  ${src(NOTE + ' — الشجرة الكاملة لأقسام الإعدادات (12 قسماً رئيسياً)')}</div>`;

const name = new URLSearchParams(location.search).get('s') || 'home';
document.getElementById('root').innerHTML = (S[name] || S.home)();
