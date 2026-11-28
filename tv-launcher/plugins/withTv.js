// يحوّل التطبيق إلى واجهة تلفزيون (Home + Leanback) ويطلب الصلاحيات اللازمة
const { withAndroidManifest } = require('@expo/config-plugins');

module.exports = (config) =>
  withAndroidManifest(config, (c) => {
    const m = c.modResults.manifest;
    const feats = m['uses-feature'] ?? [];
    for (const [n, req] of [['android.software.leanback', 'false'], ['android.hardware.touchscreen', 'false']]) {
      if (!feats.some((f) => f.$['android:name'] === n)) feats.push({ $: { 'android:name': n, 'android:required': req } });
    }
    m['uses-feature'] = feats;
    const perms = m['uses-permission'] ?? [];
    for (const p of ['QUERY_ALL_PACKAGES', 'REQUEST_DELETE_PACKAGES', 'WRITE_SETTINGS', 'WRITE_SECURE_SETTINGS', 'INTERNET', 'ACCESS_WIFI_STATE', 'ACCESS_NETWORK_STATE']) {
      const name = 'android.permission.' + p;
      if (!perms.some((x) => x.$['android:name'] === name)) perms.push({ $: { 'android:name': name } });
    }
    m['uses-permission'] = perms;
    const app = m.application[0];
    const act = app.activity.find((a) => a.$['android:name'] === '.MainActivity');
    act.$['android:screenOrientation'] = 'landscape';
    act.$['android:launchMode'] = 'singleTask';
    act.$['android:exported'] = 'true';
    const filters = act['intent-filter'] ?? [];
    let main = filters.find((f) => (f.action ?? []).some((a) => a.$['android:name'] === 'android.intent.action.MAIN'));
    if (!main) { main = { action: [{ $: { 'android:name': 'android.intent.action.MAIN' } }], category: [] }; filters.push(main); }
    main.category = main.category ?? [];
    for (const cat of ['android.intent.category.LAUNCHER', 'android.intent.category.LEANBACK_LAUNCHER', 'android.intent.category.HOME', 'android.intent.category.DEFAULT']) {
      if (!main.category.some((x) => x.$['android:name'] === cat)) main.category.push({ $: { 'android:name': cat } });
    }
    act['intent-filter'] = filters;
    return c;
  });
