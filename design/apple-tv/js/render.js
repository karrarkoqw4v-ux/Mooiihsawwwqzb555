const D = window.DATA;
const G = window.IONICONS;
const ic = (n) => `<i class="ion">${String.fromCodePoint(G[n])}</i>`;
const $ = (h) => h;
const appTile = (a, focus, w) => `<div><div class="app ${focus ? 'focus' : ''}" style="background:linear-gradient(135deg,${a.c[0]},${a.c[1]});${w ? 'width:' + w + 'px;height:' + Math.round(w * .56) + 'px' : ''}">${ic(a.g)}</div><div class="applabel ${focus ? 'on' : ''}">${a.n}</div></div>`;
const topbar = (active) => `<div class="topbar">
  <div class="tabs glass">${['الرئيسية', 'الأجهزة', 'التطبيقات', 'البحث'].map((t, i) => `<div class="tab ${i === active ? 'on' : ''}">${t}</div>`).join('')}</div>
  <div class="status"><span>9:41</span><span style="font-size:34px">${ic('wifi')}</span><span style="font-size:34px">${ic('person-circle')}</span></div></div>`;
const src = (t) => `<div class="label-src">${t}</div>`;
const NOTE = 'تصميمي أنا · ليست لقطة من Apple';

const S = {};

S.home = () => `<div class="screen"><div class="bg a"></div>${topbar(0)}
  <div class="abs" style="right:var(--safe-x);top:230px;width:900px">
    <div class="badge" style="margin-bottom:22px">مميّز في المسلسلات</div>
    <div style="font:var(--t1)">رحلة إلى الأفق</div>
    <div class="sub" style="margin-top:10px">الحلقة الأولى · دراما · 2026</div>
    <div class="row" style="margin-top:36px;gap:18px"><div class="btn focus">${ic('play')} تشغيل</div><div class="btn">مزيد من المعلومات</div></div>
  </div>
  <div class="abs row" style="right:var(--safe-x);bottom:150px">${D.apps.slice(0, 5).map((a, i) => appTile(a, i === 1)).join('')}</div>
  ${src(NOTE + ' — الصف العلوي ومعاينة المحتوى (Top Shelf) كما في وصف HIG')}</div>`;

S.settings = () => `<div class="screen"><div class="bg b dim"></div>
  <div class="abs" style="right:var(--safe-x);top:var(--safe-y);font:var(--t2)">الإعدادات</div>
  <div class="abs list" style="right:var(--safe-x);top:170px;width:760px">${D.settings.map((s, i) => `<div class="item ${i === 2 ? 'focus' : ''}"><div class="k"><div class="ico" style="background:${s.c}">${ic(s.ic)}</div><bdi>${s.n}</bdi></div><div class="v"><span style="font-size:30px">${ic('chevron-back')}</span></div></div>`).join('')}</div>
  <div class="abs glass" style="left:var(--safe-x);top:170px;width:880px;height:800px;border-radius:44px;padding:56px">
    <div class="title">الفيديو والصوت</div><div class="sub" style="margin-top:10px">الصيغة، مطابقة المحتوى، الصوت المحيطي</div>
    <div class="list" style="margin-top:40px">${D.video.slice(0, 4).map((x) => `<div class="item"><div class="k">${x.k}</div></div>`).join('')}</div></div>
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

S.notifications = () => `<div class="screen"><div class="bg a"></div>${topbar(0)}
  <div class="abs glass" style="left:var(--safe-x);top:140px;width:760px;border-radius:40px;padding:26px 30px;display:flex;gap:24px;align-items:center;direction:rtl">
    <div class="app" style="width:110px;height:110px;border-radius:26px;background:linear-gradient(135deg,#ff375f,#ff9f0a);font-size:56px">${ic('tv')}</div>
    <div style="flex:1"><div class="note">المسلسلات · الآن</div><div class="callout" style="font:var(--callout)">حلقة جديدة متاحة</div><div class="note" style="margin-top:4px">«رحلة إلى الأفق» — الحلقة 2</div></div></div>
  <div class="abs list" style="right:var(--safe-x);top:420px;width:1000px">
    <div class="title" style="margin-bottom:18px">الإشعارات</div>
    ${D.notif.map((x, i) => `<div class="item ${i === 1 ? 'focus' : ''}"><div class="k"><div class="app" style="width:96px;height:54px;border-radius:12px;font-size:28px;background:${D.apps.find((a) => a.n === x.n).c[0]}">${ic(D.apps.find((a) => a.n === x.n).g)}</div>${x.n}</div><div class="toggle ${x.on ? 'on' : ''}"></div></div>`).join('')}</div>
  ${src(NOTE + ' — الإشعارات لكل تطبيق ومؤشر الشارة من دليل Apple، وشكل الإشعار المنبثق تقدير مني')}</div>`;

S.users = () => `<div class="screen"><div class="bg b"></div>
  <div class="abs" style="left:0;right:0;top:170px;text-align:center;font:var(--t2)">من يشاهد الآن؟</div>
  <div class="abs row" style="left:0;right:0;top:400px;justify-content:center;gap:60px">${D.profiles.map((p, i) => `<div style="text-align:center"><div style="width:230px;height:230px;border-radius:50%;background:linear-gradient(135deg,${p.c[0]},${p.c[1]});display:flex;align-items:center;justify-content:center;font:800 100px/1 Cairo;${i === 0 ? 'transform:scale(1.18);box-shadow:0 40px 70px rgba(0,0,0,.55)' : ''}">${p.n[0]}</div><div class="callout" style="font:var(--callout);margin-top:${i === 0 ? 34 : 22}px;color:${i === 0 ? '#fff' : 'var(--ink2)'}">${p.n}</div></div>`).join('')}</div>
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
  <div class="abs row" style="left:0;right:0;top:250px;justify-content:center;gap:50px">${D.apps.slice(0, 4).map((a, i) => `<div style="text-align:center;transform:scale(${i === 1 ? 1.12 : 1});transition:.3s"><div style="width:420px;height:620px;border-radius:34px;background:linear-gradient(160deg,${a.c[0]}aa,${a.c[1]}55),#111;box-shadow:0 40px 80px #000a;${i === 1 ? 'outline:4px solid #fff;' : ''};display:flex;align-items:center;justify-content:center;font:800 120px/1 Cairo">${ic(a.g)}</div><div class="callout" style="font:var(--callout);margin-top:26px">${a.n}</div></div>`).join('')}</div>
  <div class="abs note" style="left:0;right:0;bottom:90px;text-align:center">اسحب للأعلى لإغلاق التطبيق · اضغط رجوع للخروج</div>
  ${src(NOTE + ' — التبديل بنقر زر TV مرتين وإغلاق التطبيق بالسحب للأعلى (من دليل Apple)')}</div>`;

S.search = () => `<div class="screen"><div class="bg b dim"></div>${topbar(3)}
  <div class="abs" style="right:var(--safe-x);top:190px;width:760px">
    <div class="glass" style="height:96px;border-radius:48px;display:flex;align-items:center;padding:0 36px;font:var(--sub1);color:var(--ink2)">${ic('search')} &nbsp; رحلة</div>
    <div class="row" style="flex-wrap:wrap;gap:10px;margin-top:26px">${'ابتثجحخدذرزسشصضطظعغفقكلمنهوي'.split('').map((c, i) => `<div style="width:92px;height:84px;border-radius:20px;display:flex;align-items:center;justify-content:center;font:var(--callout);${i === 6 ? 'background:#fff;color:#000;transform:scale(1.12);box-shadow:0 20px 40px #0007' : 'background:rgba(255,255,255,.12)'}">${c}</div>`).join('')}</div></div>
  <div class="abs" style="left:var(--safe-x);top:190px;width:820px"><div class="sub" style="margin-bottom:24px">أفضل النتائج</div>
    <div class="row" style="gap:26px">${[0, 1, 4].map((i) => `<div style="width:250px;height:376px;border-radius:24px;background:linear-gradient(160deg,${D.apps[i].c[0]},${D.apps[i].c[1]});${i === 0 ? 'transform:scale(1.08);box-shadow:0 30px 60px #000a' : ''}"></div>`).join('')}</div></div>
  ${src(NOTE + ' — البحث في تطبيق TV وبحث Siri موثقان؛ التخطيط من تصميمي')}</div>`;

S.appinfo = () => `<div class="screen"><div class="bg a"></div><div class="bg dim"></div>
  <div class="abs glass" style="left:200px;right:200px;top:140px;height:800px;border-radius:60px;padding:60px;display:flex;gap:60px;direction:rtl">
    <div style="width:420px">${appTile(D.apps[3], false, 420).replace('class="app ', 'class="app ')}</div>
    <div style="flex:1"><div class="title">الألعاب</div><div class="sub" style="margin-top:8px">الإصدار 1.0 · المساحة 1.2 جيجابايت</div>
      <div class="list" style="margin-top:44px">${['فتح', 'نقل إلى مجلد جديد', 'عرض معلومات التطبيق', 'حذف'].map((x, i) => `<div class="item ${i === 0 ? 'focus' : ''}" style="${i === 3 ? 'color:var(--red)' : ''}">${x}</div>`).join('')}</div></div></div>
  ${src(NOTE + ' — «نقل إلى» ومجلد جديد موثقان؛ باقي الخيارات تقدير مني وليست مؤكدة')}</div>`;

const name = new URLSearchParams(location.search).get('s') || 'home';
document.getElementById('root').innerHTML = (S[name] || S.home)();
